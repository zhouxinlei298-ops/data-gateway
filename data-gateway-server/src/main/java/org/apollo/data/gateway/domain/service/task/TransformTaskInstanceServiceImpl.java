package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.task.TransformTaskInstanceService;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceQueryDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.regex.Pattern;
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

    private final TransformTaskLogRepository transformTaskLogRepository;
    private final MongoTemplate mongoTemplate;

    @Override
    public Page<TransformTaskInstanceVO> page(Page<?> page, TransformTaskInstanceQueryDTO instanceQueryDto) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        Criteria criteria = Criteria.where("tenantId").is(tenantId);

        // 时间范围
        if (instanceQueryDto.getMonthRange() != null && instanceQueryDto.getMonthRange().length == 2) {
            LocalDate startDate = instanceQueryDto.getMonthRange()[0];
            LocalDate endDate = instanceQueryDto.getMonthRange()[1];
            long daysDiff = ChronoUnit.DAYS.between(startDate, endDate);
            ArgumentAssert.isFalse(daysDiff < 0, "日期范围查询有误，开始时间不能大于结束时间");
            ArgumentAssert.isTrue(daysDiff <= 7, "日期范围有误，日期范围差值不能超过7天");
            criteria.and("createdAt")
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
            // ME-6：用户输入按字面量转义后再模糊匹配，避免正则元字符引发查询异常与误匹配
            criteria.and("sourceDecryptData").regex(Pattern.quote(instanceQueryDto.getSourceDecryptData()), "i");
        }
        if (StringUtils.isNotEmpty(instanceQueryDto.getRequestUrl())) {
            criteria.and("requestUrl").regex(Pattern.quote(instanceQueryDto.getRequestUrl()), "i");
        }

        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .with(PageRequest.of((int) page.getCurrent() - 1, (int) page.getSize()));

        // 字段投影：排除大字段
        query.fields()
                .exclude("sourceData", "targetData", "targetDecryptData", "sourceDecryptData", "requestHeaders", "originalHeaders", "targetHeaders");

        List<TransformTaskInstanceDocument> list = mongoTemplate.find(query, TransformTaskInstanceDocument.class);
        long total = mongoTemplate.count(Query.of(query).limit(-1).skip(-1), TransformTaskInstanceDocument.class);

        List<TransformTaskInstanceVO> voList = list.stream().map(this::convertToVO).collect(Collectors.toList());
        Page<TransformTaskInstanceVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        result.setRecords(voList);
        return result;
    }

    @Override
    public TransformTaskInstanceVO getById(Long id) {
        // CR-1 越权防护：按 ID 查询必须限定当前租户，跨租户 ID 与不存在统一返回「任务实例不存在」防探测
        String tenantId = RequestLocalContextHolder.getTenantId();
        Query query = new Query(Criteria.where("id").is(id).and("tenantId").is(tenantId));
        TransformTaskInstanceDocument doc = mongoTemplate.findOne(query, TransformTaskInstanceDocument.class);
        ArgumentAssert.notNull(doc, "任务实例不存在");
        return convertToVO(doc);
    }

    @Override
    public boolean deleteById(Long id) {
        // CR-1 越权防护：删除前确认实例归属当前租户，避免跨租户删除及其日志被越权级联清除
        String tenantId = RequestLocalContextHolder.getTenantId();
        Query ownedQuery = new Query(Criteria.where("id").is(id).and("tenantId").is(tenantId));
        if (mongoTemplate.count(ownedQuery, TransformTaskInstanceDocument.class) == 0) {
            return false;
        }

        // 级联删除关联日志
        Query logQuery = new Query(Criteria.where("instanceId").is(id).and("tenantId").is(tenantId));
        mongoTemplate.remove(logQuery, TransformTaskLogDocument.class);

        return mongoTemplate.remove(ownedQuery, TransformTaskInstanceDocument.class).getDeletedCount() > 0;
    }

    private TransformTaskInstanceVO convertToVO(TransformTaskInstanceDocument doc) {
        TransformTaskInstanceVO vo = new TransformTaskInstanceVO();
        vo.setId(doc.getId());
        vo.setTenantId(doc.getTenantId());
        vo.setTaskId(doc.getTaskId());
        vo.setTaskName(doc.getTaskName());
        vo.setSourceAppName(doc.getSourceAppName());
        vo.setTargetAppName(doc.getTargetAppName());
        vo.setRpcType(doc.getRpcType());
        vo.setRequestUrl(doc.getRequestUrl());
        vo.setRequestFormat(doc.getRequestFormat());
        vo.setRequestMethod(doc.getRequestMethod());
        vo.setRequestHeaders(doc.getRequestHeaders());
        vo.setOriginalHeaders(doc.getOriginalHeaders());
        vo.setTargetHeaders(doc.getTargetHeaders());
        vo.setSourceData(doc.getSourceData());
        vo.setSourceDecryptData(doc.getSourceDecryptData());
        vo.setTargetData(doc.getTargetData());
        vo.setTargetDecryptData(doc.getTargetDecryptData());
        vo.setRetryCount(doc.getRetryCount());
        vo.setMaxRetries(doc.getMaxRetries());
        vo.setStatus(doc.getStatus());
        vo.setCreatedAt(doc.getCreatedAt());
        vo.setUpdatedAt(doc.getUpdatedAt());
        return vo;
    }
}
