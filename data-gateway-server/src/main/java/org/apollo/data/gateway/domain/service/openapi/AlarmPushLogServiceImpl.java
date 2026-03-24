package org.apollo.data.gateway.domain.service.openapi;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.model.dto.AlarmPushLogDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushLogDetailVO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushLogVO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushStatisticsVO;
import org.apollo.data.gateway.application.service.openapi.AlarmPushLogService;
import org.apollo.data.gateway.infrastructure.entity.AlarmPushLogEntity;
import org.apollo.data.gateway.infrastructure.repository.AlarmPushLogRepository;
import org.apollo.gateway.common.enums.AlarmPushStatus;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.thread.ThreadPoolExecutorFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.TextQuery;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.stream.Collectors;

/**
 * 告警推送日志服务实现
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmPushLogServiceImpl implements AlarmPushLogService {

    private final AlarmPushLogRepository repository;
    private final MongoTemplate mongoTemplate;

    // 使用项目已有的线程池工厂创建线程池
    private final ExecutorService executorService = ThreadPoolExecutorFactory.getThreadPoolExecutor(
            1,      // 核心线程数
            2,      // 最大线程数
            5,      // 空闲线程存活时间（分钟）
            50,     // 队列大小
            "alarm-thread-pool",  // 线程名前缀
            new ThreadPoolExecutor.CallerRunsPolicy()  // 拒绝策略
    );

    @Override
    public void asyncSave(AlarmPushLogEntity entity) {
        // 使用 CompletableFuture 实现异步保存
        CompletableFuture.runAsync(() -> {
            try {
                repository.save(entity);
            } catch (Exception e) {
                log.error("异步保存告警推送日志到MongoDB失败: {}", entity, e);
            }
        }, executorService);
    }

    @Override
    public IPage<AlarmPushLogVO> page(Integer current, Integer size, AlarmPushLogDTO dto) {
        // 从上下文获取租户ID
        String tenantId = RequestLocalContextHolder.getTenant();

        // 判断是否使用文本搜索
        boolean useTextSearch = StrUtil.isNotBlank(dto.getKeyword());

        Query query;
        if (useTextSearch) {
            // 使用 MongoDB 文本搜索
            query = new TextQuery(dto.getKeyword());
            query.addCriteria(Criteria.where("tenantId").is(tenantId).and("isDelete").is(false));
        } else {
            // 使用普通条件查询
            query = new Query();
            Criteria criteria = Criteria.where("tenantId").is(tenantId)
                .and("isDelete").is(false);
            query.addCriteria(criteria);
        }

        // 添加筛选条件（两种查询方式通用）
        if (StrUtil.isNotBlank(dto.getChannel())) {
            query.addCriteria(Criteria.where("channel").is(dto.getChannel()));
        }
        if (StrUtil.isNotBlank(dto.getStatus())) {
            query.addCriteria(Criteria.where("status").is(dto.getStatus()));
        }
        if (dto.getStartTime() != null) {
            query.addCriteria(Criteria.where("createdTime").gte(dto.getStartTime()));
        }
        if (dto.getEndTime() != null) {
            query.addCriteria(Criteria.where("createdTime").lte(dto.getEndTime()));
        }

        // 分页
        Pageable pageable = PageRequest.of(current - 1, size);
        query.with(pageable);

        // 排序
        if (useTextSearch) {
            // 文本搜索按相关性分数排序
            query.with(Sort.by(
                Sort.Order.desc("$meta:textScore"),
                Sort.Order.desc("createdTime")
            ));
        } else {
            // 普通查询按时间降序
            query.with(Sort.by(Sort.Direction.DESC, "createdTime"));
        }

        // 字段投影：只返回需要的字段，排除大字段
        query.fields()
            .include("id", "channel", "channelName", "title", "status",
                     "consumingTime", "requestIp", "createdTime")
            .exclude("content", "responseBody", "errorMessage", "errorCode", "plainText");

        // 查询
        List<AlarmPushLogEntity> entities = mongoTemplate.find(query, AlarmPushLogEntity.class);
        long total = mongoTemplate.count(query, AlarmPushLogEntity.class);

        List<AlarmPushLogVO> voList = entities.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());

        Page<AlarmPushLogVO> page = new Page<>(current, size, total);
        page.setRecords(voList);
        return page;
    }

    @Override
    public AlarmPushLogDetailVO getDetailById(String id) {
        AlarmPushLogEntity entity = repository.findById(id).orElse(null);
        if (entity == null) {
            return null;
        }

        AlarmPushLogDetailVO vo = new AlarmPushLogDetailVO();
        vo.setId(entity.getId());
        vo.setChannel(entity.getChannel());
        vo.setChannelName(entity.getChannelName());
        vo.setTitle(entity.getTitle());
        vo.setStatus(entity.getStatus());
        vo.setStatusName(AlarmPushStatus.getNameByCode(entity.getStatus()));
        vo.setConsumingTime(entity.getConsumingTime());
        vo.setRequestIp(entity.getRequestIp());
        vo.setCreatedTime(entity.getCreatedTime());

        // 详情包含完整内容
        vo.setContent(entity.getContent());
        vo.setPlainText(entity.getPlainText());
        vo.setMsgType(entity.getMsgType());
        vo.setRequestUrl(entity.getRequestUrl());
        vo.setErrorCode(entity.getErrorCode());
        vo.setErrorMessage(entity.getErrorMessage());
        vo.setResponseBody(entity.getResponseBody());

        return vo;
    }

    @Override
    public AlarmPushStatisticsVO getStatistics(AlarmPushLogDTO dto) {
        // 从上下文获取租户ID
        String tenantId = RequestLocalContextHolder.getTenant();
        LocalDateTime startTime = dto.getStartTime() != null ? dto.getStartTime() : LocalDateTime.now().minusDays(7);
        LocalDateTime endTime = dto.getEndTime() != null ? dto.getEndTime() : LocalDateTime.now();

        // 总数统计
        long totalCount = repository.countByTenantIdAndIsDelete(tenantId, false);
        long successCount = repository.countByTenantIdAndStatusAndIsDelete(tenantId, "SUCCESS", false);
        long failedCount = repository.countByTenantIdAndStatusAndIsDelete(tenantId, "FAILED", false);

        // 简化的平均耗时计算（从查询结果中计算）
        List<AlarmPushLogEntity> allLogs = repository.findByTenantIdAndIsDeleteOrderByCreatedTimeDesc(tenantId, false);
        double avgConsumingTime = allLogs.stream()
            .filter(log -> log.getConsumingTime() != null)
            .mapToLong(AlarmPushLogEntity::getConsumingTime)
            .average()
            .orElse(0.0);

        // 各渠道统计
        List<AlarmPushStatisticsVO.ChannelStatisticsVO> channelStats = new ArrayList<>();
        for (String channel : new String[]{"DINGTALK", "WECHAT"}) {
            List<AlarmPushLogEntity> channelLogs = repository.findByTenantIdAndChannelAndIsDeleteOrderByCreatedTimeDesc(tenantId, channel, false);
            int channelTotal = channelLogs.size();
            int channelSuccess = (int) channelLogs.stream().filter(log -> "SUCCESS".equals(log.getStatus())).count();
            int channelFailed = channelTotal - channelSuccess;

            AlarmPushStatisticsVO.ChannelStatisticsVO channelVO = new AlarmPushStatisticsVO.ChannelStatisticsVO();
            channelVO.setChannel(channel);
            channelVO.setChannelName("DINGTALK".equals(channel) ? "钉钉" : "企业微信");
            channelVO.setCount(channelTotal);
            channelVO.setSuccessCount(channelSuccess);
            channelVO.setFailedCount(channelFailed);
            channelStats.add(channelVO);
        }

        AlarmPushStatisticsVO statistics = new AlarmPushStatisticsVO();
        statistics.setTotalCount((int) totalCount);
        statistics.setSuccessCount((int) successCount);
        statistics.setFailedCount((int) failedCount);
        statistics.setSuccessRate(totalCount > 0 ? (successCount * 100.0 / totalCount) : 0);
        statistics.setAvgConsumingTime((long) avgConsumingTime);
        statistics.setChannelStats(channelStats);

        return statistics;
    }

    /**
     * 转换为 VO
     */
    private AlarmPushLogVO convertToVO(AlarmPushLogEntity entity) {
        if (entity == null) {
            return null;
        }
        AlarmPushLogVO vo = new AlarmPushLogVO();
        vo.setId(entity.getId());
        vo.setChannel(entity.getChannel());
        vo.setChannelName(entity.getChannelName());
        vo.setTitle(entity.getTitle());
        vo.setStatus(entity.getStatus());
        vo.setStatusName(AlarmPushStatus.getNameByCode(entity.getStatus()));
        vo.setConsumingTime(entity.getConsumingTime());
        vo.setRequestIp(entity.getRequestIp());
        vo.setCreatedTime(entity.getCreatedTime());
        return vo;
    }
}
