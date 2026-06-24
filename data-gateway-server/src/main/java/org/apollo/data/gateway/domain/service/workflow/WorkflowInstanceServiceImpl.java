package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.workflow.WorkflowInstanceService;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowInstanceQueryDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowInstanceDetailVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowInstanceVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeInstanceVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeRecordVO;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 工作流实例查询服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowInstanceServiceImpl implements WorkflowInstanceService {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<WorkflowInstanceVO> page(Page<WorkflowInstanceDocument> page, WorkflowInstanceQueryDTO queryDTO) {
        Criteria criteria = buildInstanceCriteria(queryDTO);
        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .with(PageRequest.of((int) page.getCurrent() - 1, (int) page.getSize()));
        List<WorkflowInstanceDocument> documents = mongoTemplate.find(query, WorkflowInstanceDocument.class);
        long total = mongoTemplate.count(Query.of(query).limit(-1).skip(-1), WorkflowInstanceDocument.class);
        Page<WorkflowInstanceVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        result.setRecords(documents.stream().map(this::convertInstanceVO).collect(Collectors.toList()));
        return result;
    }

    @Override
    public WorkflowInstanceDetailVO detail(String workflowInstanceId) {
        ArgumentAssert.notEmpty(workflowInstanceId, "workflowInstanceId不能为空");
        String tenantId = RequestLocalContextHolder.getTenantId();
        WorkflowInstanceDocument instance = mongoTemplate.findOne(
                new Query(Criteria.where("tenantId").is(tenantId).and("workflowInstanceId").is(workflowInstanceId)),
                WorkflowInstanceDocument.class);
        ArgumentAssert.notNull(instance, "工作流实例不存在");
        List<WorkflowNodeInstanceVO> nodeInstances = nodeList(workflowInstanceId);
        return new WorkflowInstanceDetailVO()
                .setInstance(convertInstanceVO(instance))
                .setNodeInstances(nodeInstances);
    }

    /**
     * 工作流任务节点实例列表查询
     *
     * @param workflowInstanceId 工作流实例id
     * @return List<WorkflowNodeInstanceVO>
     */
    public List<WorkflowNodeInstanceVO> nodeList(String workflowInstanceId) {
        Criteria criteria = Criteria.where("tenantId").is(RequestLocalContextHolder.getTenantId());
        criteria.and("workflowInstanceId").is(workflowInstanceId);
        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.ASC, "sort"));
        List<WorkflowNodeInstanceDocument> nodeDocuments = mongoTemplate.find(query, WorkflowNodeInstanceDocument.class);
        Map<String, List<WorkflowNodeRecordVO>> recordMap = nodeRecordMap(workflowInstanceId);
        return nodeDocuments.stream()
                .map(document -> convertNodeVO(document, recordMap.getOrDefault(document.getNodeKey(), List.of())))
                .collect(Collectors.toList());
    }

    private Map<String, List<WorkflowNodeRecordVO>> nodeRecordMap(String workflowInstanceId) {
        Criteria criteria = Criteria.where("tenantId").is(RequestLocalContextHolder.getTenantId())
                .and("workflowInstanceId").is(workflowInstanceId);
        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.ASC, "nodeKey")
                        .and(Sort.by(Sort.Direction.ASC, "createdAt")));
        return mongoTemplate.find(query, WorkflowNodeRecordDocument.class)
                .stream()
                .map(this::convertNodeRecordVO)
                .collect(Collectors.groupingBy(WorkflowNodeRecordVO::getNodeKey));
    }

    private Criteria buildInstanceCriteria(WorkflowInstanceQueryDTO queryDTO) {
        Criteria criteria = Criteria.where("tenantId").is(RequestLocalContextHolder.getTenantId());
        if (queryDTO == null) {
            return criteria;
        }
        if (StringUtils.isNotBlank(queryDTO.getWorkflowInstanceId())) {
            criteria.and("workflowInstanceId").is(queryDTO.getWorkflowInstanceId());
        }
        if (StringUtils.isNotBlank(queryDTO.getWorkflowKey())) {
            criteria.and("workflowKey").is(queryDTO.getWorkflowKey());
        }
        if (StringUtils.isNotBlank(queryDTO.getBusinessKeyCode())) {
            criteria.and("businessKeyCode").is(queryDTO.getBusinessKeyCode());
        }
        if (StringUtils.isNotBlank(queryDTO.getBusinessKeyValue())) {
            criteria.and("businessKeyValue").is(queryDTO.getBusinessKeyValue());
        }
        if (StringUtils.isNotBlank(queryDTO.getStatus())) {
            criteria.and("status").is(queryDTO.getStatus());
        }
        if (StringUtils.isNotBlank(queryDTO.getBusinessObjectName())) {
            criteria.and("businessObjectName").regex(queryDTO.getBusinessObjectName(), "i");
        }
        if (queryDTO.getDateRange() != null && queryDTO.getDateRange().length == 2) {
            LocalDate startDate = queryDTO.getDateRange()[0];
            LocalDate endDate = queryDTO.getDateRange()[1];
            long daysDiff = ChronoUnit.DAYS.between(startDate, endDate);
            ArgumentAssert.isFalse(daysDiff < 0, "日期范围查询有误，开始时间不能大于结束时间");
            ArgumentAssert.isTrue(daysDiff <= 31, "日期范围有误，日期范围差值不能超过31天");
            criteria.and("createdAt")
                    .gte(startDate.atStartOfDay())
                    .lte(endDate.atTime(23, 59, 59));
        }
        return criteria;
    }

    private WorkflowInstanceVO convertInstanceVO(WorkflowInstanceDocument document) {
        return new WorkflowInstanceVO()
                .setId(document.getId())
                .setTenantId(document.getTenantId())
                .setWorkflowInstanceId(document.getWorkflowInstanceId())
                .setWorkflowKey(document.getWorkflowKey())
                .setWorkflowVersion(document.getWorkflowVersion())
                .setBizType(document.getBizType())
                .setBusinessKeyCode(document.getBusinessKeyCode())
                .setBusinessKeyName(document.getBusinessKeyName())
                .setBusinessKeyValue(document.getBusinessKeyValue())
                .setBusinessObjectName(document.getBusinessObjectName())
                .setContextData(document.getContextData())
                .setStatus(document.getStatus())
                .setCurrentNodeKey(document.getCurrentNodeKey())
                .setStartedAt(document.getStartedAt())
                .setFinishedAt(document.getFinishedAt())
                .setCreatedAt(document.getCreatedAt())
                .setUpdatedAt(document.getUpdatedAt());
    }

    private WorkflowNodeInstanceVO convertNodeVO(WorkflowNodeInstanceDocument document,
                                                 List<WorkflowNodeRecordVO> nodeRecords) {
        return new WorkflowNodeInstanceVO()
                .setId(document.getId())
                .setTenantId(document.getTenantId())
                .setWorkflowInstanceId(document.getWorkflowInstanceId())
                .setNodeKey(document.getNodeKey())
                .setNodeName(document.getNodeName())
                .setNodeType(document.getNodeType())
                .setSourceModelCode(document.getSourceModelCode())
                .setSourceModelName(document.getSourceModelName())
                .setTaskId(document.getTaskId())
                .setCurrentTaskInstanceId(document.getCurrentTaskInstanceId())
                .setStatus(document.getStatus())
                .setFailStrategy(document.getFailStrategy())
                .setRetryPolicy(document.getRetryPolicy())
                .setTriggerMode(document.getTriggerMode())
                .setRecordKeyCode(document.getRecordKeyCode())
                .setRecordKeyName(document.getRecordKeyName())
                .setRecordKeyExpr(document.getRecordKeyExpr())
                .setRecordKeyValue(document.getRecordKeyValue())
                .setRepeatPolicy(document.getRepeatPolicy())
                .setCompletionPolicy(document.getCompletionPolicy())
                .setExpectedCountExpr(document.getExpectedCountExpr())
                .setCompletionSignalExpr(document.getCompletionSignalExpr())
                .setDependsOnNodeKeys(document.getDependsOnNodeKeys())
                .setNodeRecords(nodeRecords)
                .setErrorCode(document.getErrorCode())
                .setErrorMessage(document.getErrorMessage())
                .setRetryCount(document.getRetryCount())
                .setStartedAt(document.getStartedAt())
                .setFinishedAt(document.getFinishedAt())
                .setCreatedAt(document.getCreatedAt())
                .setUpdatedAt(document.getUpdatedAt());
    }

    private WorkflowNodeRecordVO convertNodeRecordVO(WorkflowNodeRecordDocument document) {
        return new WorkflowNodeRecordVO()
                .setId(document.getId())
                .setWorkflowInstanceId(document.getWorkflowInstanceId())
                .setNodeKey(document.getNodeKey())
                .setNodeName(document.getNodeName())
                .setNodeType(document.getNodeType())
                .setTriggerMode(document.getTriggerMode())
                .setRecordKeyCode(document.getRecordKeyCode())
                .setRecordKeyName(document.getRecordKeyName())
                .setRecordKeyValue(document.getRecordKeyValue())
                .setRecordVersion(document.getRecordVersion())
                .setTaskInstanceIds(document.getTaskInstanceIds())
                .setCurrentTaskInstanceId(document.getCurrentTaskInstanceId())
                .setStatus(document.getStatus())
                .setErrorCode(document.getErrorCode())
                .setErrorMessage(document.getErrorMessage())
                .setStartedAt(document.getStartedAt())
                .setFinishedAt(document.getFinishedAt())
                .setCreatedAt(document.getCreatedAt())
                .setUpdatedAt(document.getUpdatedAt());
    }
}
