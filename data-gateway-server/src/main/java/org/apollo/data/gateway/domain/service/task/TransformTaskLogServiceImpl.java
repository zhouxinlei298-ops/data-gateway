package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.application.service.task.TransformTaskLogService;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskLogVO;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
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

import javax.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

    private final TransformTaskLogRepository transformTaskLogRepository;
    private final MongoTemplate mongoTemplate;

    @Override
    public Page<TransformTaskLogVO> page(Page<?> page, TransformTaskLogDTO transformTaskLogDto) {
        String tenantId = RequestLocalContextHolder.getTenant();
        Criteria criteria = Criteria.where("tenantId").is(tenantId);

        // month 转为时间范围查询
        if (ObjectUtils.isNotEmpty(transformTaskLogDto.getMonth())) {
            LocalDate month = transformTaskLogDto.getMonth();
            criteria.and("createdTime")
                    .gte(month.atStartOfDay())
                    .lte(month.atTime(23, 59, 59));
        } else {
            // 默认当天
            LocalDate today = LocalDate.now();
            criteria.and("createdTime")
                    .gte(today.atStartOfDay())
                    .lte(today.atTime(23, 59, 59));
        }

        // 精确匹配
        if (transformTaskLogDto.getInstanceId() != null) {
            criteria.and("instanceId").is(transformTaskLogDto.getInstanceId());
        }
        if (transformTaskLogDto.getTaskId() != null) {
            criteria.and("taskId").is(transformTaskLogDto.getTaskId());
        }

        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "createdTime"))
                .with(PageRequest.of((int) page.getCurrent() - 1, (int) page.getSize()));

        // 字段投影：排除大字段
        query.fields().exclude("requestBody", "responseBody", "requestHeaders");

        List<TransformTaskLogDocument> list = mongoTemplate.find(query, TransformTaskLogDocument.class);
        long total = mongoTemplate.count(Query.of(query).limit(-1).skip(-1), TransformTaskLogDocument.class);

        List<TransformTaskLogVO> voList = list.stream().map(this::convertToVO).collect(Collectors.toList());
        Page<TransformTaskLogVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        result.setRecords(voList);
        return result;
    }

    @Override
    public List<TransformTaskLogVO> list(TransformTaskLogDTO transformTaskLogDto) {
        String tenantId = RequestLocalContextHolder.getTenant();
        Criteria criteria = Criteria.where("tenantId").is(tenantId);

        if (transformTaskLogDto.getInstanceId() != null) {
            criteria.and("instanceId").is(transformTaskLogDto.getInstanceId());
        }

        Query query = new Query(criteria).with(Sort.by(Sort.Direction.DESC, "createdTime"));
        List<TransformTaskLogDocument> list = mongoTemplate.find(query, TransformTaskLogDocument.class);
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public TransformTaskLogVO getById(Long id) {
        TransformTaskLogDocument doc = mongoTemplate.findById(id, TransformTaskLogDocument.class);
        return doc != null ? convertToVO(doc) : null;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(TransformTaskLogSaveDTO transformTaskLogSaveDto) {
        TransformTaskLogDocument doc = new TransformTaskLogDocument();
        doc.setTenantId(RequestLocalContextHolder.getTenant());
        doc.setTaskId(transformTaskLogSaveDto.getTaskId());
        doc.setRequestUrl(transformTaskLogSaveDto.getRequestUrl());
        doc.setRequestMethod(transformTaskLogSaveDto.getRequestMethod());
        doc.setRequestTime(transformTaskLogSaveDto.getRequestTime());
        doc.setResponseTime(transformTaskLogSaveDto.getResponseTime());
        doc.setDuration(transformTaskLogSaveDto.getDuration());
        doc.setResponseStatus(transformTaskLogSaveDto.getResponseStatus());
        doc.setErrorCode(transformTaskLogSaveDto.getErrorCode());
        doc.setErrorMessage(transformTaskLogSaveDto.getErrorMessage());
        transformTaskLogRepository.save(doc);
        return true;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(TransformTaskLogUpdateDTO transformTaskLogUpdateDto) {
        ArgumentAssert.notNull(transformTaskLogUpdateDto.getId(), "id不能为空");
        TransformTaskLogDocument doc = mongoTemplate.findById(transformTaskLogUpdateDto.getId(), TransformTaskLogDocument.class);
        ArgumentAssert.notNull(doc, "任务日志不存在");
        transformTaskLogRepository.save(doc);
        return true;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        Query query = new Query(Criteria.where("id").is(id));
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
        vo.setCreatedAt(doc.getCreatedTime());
        return vo;
    }
}
