package org.apollo.data.gateway.infrastructure.repository.mongo;

import com.github.sparkzxl.mongodb.repository.BaseRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.AlarmPushLogEntity;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 告警推送日志 MongoDB Repository
 * 继承 phoenix-mongodb-starter 的 BaseRepository
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
public interface AlarmPushLogRepository extends BaseRepository<AlarmPushLogEntity> {

    /**
     * 根据租户ID查询（未删除）
     */
    List<AlarmPushLogEntity> findByTenantIdAndIsDeleteOrderByCreatedAtDesc(String tenantId, Boolean isDelete);

    /**
     * 根据租户、渠道查询（未删除）
     */
    List<AlarmPushLogEntity> findByTenantIdAndChannelAndIsDeleteOrderByCreatedAtDesc(String tenantId, String channel, Boolean isDelete);

    /**
     * 根据租户、状态查询（未删除）
     */
    List<AlarmPushLogEntity> findByTenantIdAndStatusAndIsDeleteOrderByCreatedAtDesc(String tenantId, String status, Boolean isDelete);

    /**
     * 根据租户、状态、时间范围查询（未删除）
     */
    @Query("{ 'tenantId': ?0, 'status': ?1, 'isDelete': false, 'createdAt': { $gte: ?2, $lte: ?3 } }")
    List<AlarmPushLogEntity> findByTenantIdAndStatusAndTimeRange(String tenantId, String status, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 统计总数（未删除）
     */
    long countByTenantIdAndIsDelete(String tenantId, Boolean isDelete);

    /**
     * 统计成功/失败数量（未删除）
     */
    long countByTenantIdAndStatusAndIsDelete(String tenantId, String status, Boolean isDelete);
}
