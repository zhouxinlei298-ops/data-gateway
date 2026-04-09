package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.util.ArrayUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.task.TransformTaskInstanceService;
import org.apollo.data.gateway.domain.model.dto.task.*;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 数据转换任务实例 服务实现类（MongoDB）
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransformTaskInstanceServiceImpl implements TransformTaskInstanceService {

    private final TransformTaskInstanceRepository transformTaskInstanceRepository;
    private final TransformTaskLogRepository transformTaskLogRepository;
    private final MongoTemplate mongoTemplate;

    @Override
    public Page<TransformTaskInstanceVO> page(Page<?> page, TransformTaskInstanceQueryDTO instanceQueryDto) {
        String tenantId = RequestLocalContextHolder.getTenant();
        Criteria criteria = Criteria.where("tenantId").is(tenantId);

        // 时间范围
        if (instanceQueryDto.getMonthRange() != null && instanceQueryDto.getMonthRange().length == 2) {
            LocalDate startDate = instanceQueryDto.getMonthRange()[0];
            LocalDate endDate = instanceQueryDto.getMonthRange()[1];
            long daysDiff = ChronoUnit.DAYS.between(startDate, endDate);
            ArgumentAssert.isFalse(daysDiff < 0, "日期范围查询有误，开始时间不能大于结束时间");
            ArgumentAssert.isTrue(daysDiff <= 7, "日期范围有误，日期范围差值不能超过7天");
            criteria.and("createdTime")
                    .gte(startDate.atStartOfDay())
                    .lte(endDate.atTime(23, 59, 59));
        }

        // 精确匹配
        if (ObjectUtils.isNotEmpty(instanceQueryDto.getId())) {
            criteria.and("id").is(instanceQueryDto.getId());
        }
        if (StringUtils.isNotEmpty(instanceQueryDto.getTaskId())) {
            criteria.and("taskId").is(instanceQueryDto.getTaskId());
        }
        if (ObjectUtils.isNotEmpty(instanceQueryDto.getStatus())) {
            criteria.and("status").is(instanceQueryDto.getStatus());
        }

        // 模糊匹配
        if (StringUtils.isNotEmpty(instanceQueryDto.getSourceDecryptData())) {
            criteria.and("sourceDecryptData").regex(instanceQueryDto.getSourceDecryptData(), "i");
        }
        if (StringUtils.isNotEmpty(instanceQueryDto.getRequestUrl())) {
            criteria.and("requestUrl").regex(instanceQueryDto.getRequestUrl(), "i");
        }

        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "createdTime"))
                .with(PageRequest.of((int) page.getCurrent() - 1, (int) page.getSize()));

        // 字段投影：排除大字段
        query.fields()
                .exclude("sourceData", "targetData", "targetDecryptData", "sourceDecryptData", "requestHeaders");

        List<TransformTaskInstanceDocument> list = mongoTemplate.find(query, TransformTaskInstanceDocument.class);
        long total = mongoTemplate.count(Query.of(query).limit(-1).skip(-1), TransformTaskInstanceDocument.class);

        List<TransformTaskInstanceVO> voList = list.stream().map(this::convertToVO).collect(Collectors.toList());
        Page<TransformTaskInstanceVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        result.setRecords(voList);
        return result;
    }

    @Override
    public List<TransformTaskInstanceVO> list(TransformTaskInstanceDTO transformTaskInstanceDto) {
        String tenantId = RequestLocalContextHolder.getTenant();
        Criteria criteria = Criteria.where("tenantId").is(tenantId);

        if (transformTaskInstanceDto.getMonthRange() != null && transformTaskInstanceDto.getMonthRange().length == 2) {
            LocalDate startDate = transformTaskInstanceDto.getMonthRange()[0];
            LocalDate endDate = transformTaskInstanceDto.getMonthRange()[1];
            criteria.and("createdTime")
                    .gte(startDate.atStartOfDay())
                    .lte(endDate.atTime(23, 59, 59));
        }
        if (StringUtils.isNotEmpty(transformTaskInstanceDto.getTaskId())) {
            criteria.and("taskId").is(transformTaskInstanceDto.getTaskId());
        }
        if (ObjectUtils.isNotEmpty(transformTaskInstanceDto.getStatus())) {
            criteria.and("status").is(transformTaskInstanceDto.getStatus());
        }

        Query query = new Query(criteria).with(Sort.by(Sort.Direction.DESC, "createdTime"));
        List<TransformTaskInstanceDocument> list = mongoTemplate.find(query, TransformTaskInstanceDocument.class);
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public TransformTaskInstanceVO getById(Long id) {
        TransformTaskInstanceDocument doc = mongoTemplate.findById(id, TransformTaskInstanceDocument.class);
        ArgumentAssert.notNull(doc, "任务实例不存在");
        return convertToVO(doc);
    }

    @Override
    public boolean save(TransformTaskInstanceSaveDTO transformTaskInstanceSaveDto) {
        TransformTaskInstanceDocument doc = new TransformTaskInstanceDocument();
        doc.setTenantId(RequestLocalContextHolder.getTenant());
        doc.setTaskId(transformTaskInstanceSaveDto.getTaskId());
        doc.setTaskName(transformTaskInstanceSaveDto.getTaskName());
        doc.setRpcType(transformTaskInstanceSaveDto.getRpcType());
        doc.setRequestUrl(transformTaskInstanceSaveDto.getRequestUrl());
        doc.setRequestFormat(transformTaskInstanceSaveDto.getRequestFormat());
        doc.setRequestMethod(transformTaskInstanceSaveDto.getRequestMethod());
        doc.setRequestHeaders(transformTaskInstanceSaveDto.getRequestHeaders());
        doc.setSourceData(transformTaskInstanceSaveDto.getSourceData());
        doc.setSourceDecryptData(transformTaskInstanceSaveDto.getSourceDecryptData());
        doc.setTargetData(transformTaskInstanceSaveDto.getTargetData());
        doc.setTargetDecryptData(transformTaskInstanceSaveDto.getTargetDecryptData());
        doc.setRetryCount(transformTaskInstanceSaveDto.getRetryCount());
        doc.setMaxRetries(transformTaskInstanceSaveDto.getMaxRetries());
        doc.setStatus(transformTaskInstanceSaveDto.getStatus());
        transformTaskInstanceRepository.save(doc);
        return true;
    }

    @Override
    public boolean updateById(TransformTaskInstanceUpdateDTO transformTaskInstanceUpdateDto) {
        ArgumentAssert.notNull(transformTaskInstanceUpdateDto.getId(), "id不能为空");
        TransformTaskInstanceDocument doc = mongoTemplate.findById(transformTaskInstanceUpdateDto.getId(), TransformTaskInstanceDocument.class);
        ArgumentAssert.notNull(doc, "任务实例不存在");

        if (transformTaskInstanceUpdateDto.getTaskId() != null) doc.setTaskId(transformTaskInstanceUpdateDto.getTaskId());
        if (transformTaskInstanceUpdateDto.getStatus() != null) doc.setStatus(transformTaskInstanceUpdateDto.getStatus());
        if (transformTaskInstanceUpdateDto.getSourceData() != null) doc.setSourceData(transformTaskInstanceUpdateDto.getSourceData());
        if (transformTaskInstanceUpdateDto.getTargetData() != null) doc.setTargetData(transformTaskInstanceUpdateDto.getTargetData());
        if (transformTaskInstanceUpdateDto.getRetryCount() != null) doc.setRetryCount(transformTaskInstanceUpdateDto.getRetryCount());

        transformTaskInstanceRepository.save(doc);
        return true;
    }

    @Override
    public boolean deleteById(Long id) {
        // 级联删除关联日志
        Query logQuery = new Query(Criteria.where("instanceId").is(id));
        mongoTemplate.remove(logQuery, TransformTaskLogDocument.class);

        Query query = new Query(Criteria.where("id").is(id));
        return mongoTemplate.remove(query, TransformTaskInstanceDocument.class).getDeletedCount() > 0;
    }

    @Override
    public boolean clearTaskInstance(ClearTaskInstanceDTO clearTaskInstanceDto) {
        // MongoDB 使用 TTL 自动过期，此方法保留为空
        // 如果需要立即清理，可以按时间范围删除
        log.info("clearTaskInstance called with clearType={}, clearLog={}",
                clearTaskInstanceDto.getClearType(), clearTaskInstanceDto.getClearLog());
        return true;
    }

    private TransformTaskInstanceVO convertToVO(TransformTaskInstanceDocument doc) {
        TransformTaskInstanceVO vo = new TransformTaskInstanceVO();
        vo.setId(doc.getId());
        vo.setTenantId(doc.getTenantId());
        vo.setTaskId(doc.getTaskId());
        vo.setTaskName(doc.getTaskName());
        vo.setRpcType(doc.getRpcType());
        vo.setRequestUrl(doc.getRequestUrl());
        vo.setRequestFormat(doc.getRequestFormat());
        vo.setRequestMethod(doc.getRequestMethod());
        vo.setRequestHeaders(doc.getRequestHeaders());
        vo.setSourceData(doc.getSourceData());
        vo.setSourceDecryptData(doc.getSourceDecryptData());
        vo.setTargetData(doc.getTargetData());
        vo.setTargetDecryptData(doc.getTargetDecryptData());
        vo.setRetryCount(doc.getRetryCount());
        vo.setMaxRetries(doc.getMaxRetries());
        vo.setStatus(doc.getStatus());
        vo.setCreatedAt(doc.getCreatedTime());
        vo.setUpdatedAt(doc.getUpdatedTime());
        return vo;
    }
}
