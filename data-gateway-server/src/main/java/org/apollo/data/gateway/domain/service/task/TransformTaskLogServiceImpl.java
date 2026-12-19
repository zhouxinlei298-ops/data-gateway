package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.task.TransformTaskLogService;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskLogVO;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 任务调用日志 服务实现类（MongoDB）
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransformTaskLogServiceImpl implements TransformTaskLogService {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<TransformTaskLogVO> page(Page<?> page, TransformTaskLogDTO transformTaskLogDto) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        Criteria criteria = Criteria.where("tenantId").is(tenantId);

        ArgumentAssert.notNull(transformTaskLogDto.getInstanceId(), "任务实例ID不能为空");
        criteria.and("instanceId").is(transformTaskLogDto.getInstanceId());
        if (transformTaskLogDto.getTaskId() != null) {
            criteria.and("taskId").is(transformTaskLogDto.getTaskId());
        }

        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .with(PageRequest.of((int) page.getCurrent() - 1, (int) page.getSize()));

        // 字段投影：排除大字段
        query.fields().exclude("requestBody", "requestHeaders");

        List<TransformTaskLogDocument> list = mongoTemplate.find(query, TransformTaskLogDocument.class);
        long total = mongoTemplate.count(Query.of(query).limit(-1).skip(-1), TransformTaskLogDocument.class);

        List<TransformTaskLogVO> voList = list.stream().map(this::convertToVO).collect(Collectors.toList());
        Page<TransformTaskLogVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        result.setRecords(voList);
        return result;
    }

    @Override
    public TransformTaskLogVO getById(Long id) {
        // CR-1 越权防护：按 ID 查询必须限定当前租户，跨租户日志一律不可见
        String tenantId = RequestLocalContextHolder.getTenantId();
        Query query = new Query(Criteria.where("id").is(id).and("tenantId").is(tenantId));
        TransformTaskLogDocument doc = mongoTemplate.findOne(query, TransformTaskLogDocument.class);
        return doc != null ? convertToVO(doc) : null;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        // CR-1 越权防护：删除条件必须限定当前租户，跨租户 ID 删除结果与不存在一致（false）防探测
        String tenantId = RequestLocalContextHolder.getTenantId();
        Query query = new Query(Criteria.where("id").is(id).and("tenantId").is(tenantId));
        return mongoTemplate.remove(query, TransformTaskLogDocument.class).getDeletedCount() > 0;
    }

    @Override
    public Integer importExcel(MultipartFile multipartFile) {
        return 0;
    }

    @Override
    public void exportData(TransformTaskLogDTO transformTaskLogDto, HttpServletResponse response) {
        // 保留空实现
    }

    private TransformTaskLogVO convertToVO(TransformTaskLogDocument doc) {
        TransformTaskLogVO vo = new TransformTaskLogVO();
        vo.setId(doc.getId());
        vo.setTenantId(doc.getTenantId());
        vo.setRequestId(doc.getRequestId());
        vo.setTaskId(doc.getTaskId());
        vo.setInstanceId(doc.getInstanceId());
        vo.setModelCode(doc.getModelCode());
        vo.setModelName(doc.getModelName());
        vo.setRequestTime(doc.getRequestTime());
        vo.setResponseTime(doc.getResponseTime());
        vo.setDuration(doc.getDuration());
        vo.setRequestMethod(doc.getRequestMethod());
        vo.setRequestUrl(doc.getRequestUrl());
        vo.setRequestHeaders(doc.getRequestHeaders());
        vo.setRequestBody(doc.getRequestBody());
        vo.setResponseStatus(doc.getResponseStatus());
        vo.setResponseBody(doc.getResponseBody());
        vo.setErrorCode(doc.getErrorCode());
        vo.setErrorMessage(doc.getErrorMessage());
        vo.setIpAddress(doc.getIpAddress());
        vo.setUserAgent(doc.getUserAgent());
        vo.setCreatedAt(doc.getCreatedAt());
        return vo;
    }
}
