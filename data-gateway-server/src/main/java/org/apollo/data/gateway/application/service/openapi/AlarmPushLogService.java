package org.apollo.data.gateway.application.service.openapi;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apollo.data.gateway.domain.model.dto.AlarmPushLogDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushLogDetailVO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushLogVO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushStatisticsVO;
import org.apollo.data.gateway.infrastructure.entity.mongo.AlarmPushLogEntity;

/**
 * 告警推送日志服务接口
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
public interface AlarmPushLogService {

    /**
     * 异步保存日志到 MongoDB
     *
     * @param entity 日志实体
     */
    void asyncSave(AlarmPushLogEntity entity);

    /**
     * 分页查询（支持关键字搜索）
     * 有关键字时使用 MongoDB 文本搜索，否则使用普通条件查询
     *
     * @param current 当前页
     * @param size    每页大小
     * @param dto     查询条件（包含 keyword 时使用文本搜索）
     * @return 分页结果
     */
    IPage<AlarmPushLogVO> page(Integer current, Integer size, AlarmPushLogDTO dto);

    /**
     * 详情查询（包含完整 content）
     *
     * @param id 日志ID
     * @return 详情VO
     */
    AlarmPushLogDetailVO getDetailById(String id);

    /**
     * 统计汇总
     *
     * @param dto 查询条件
     * @return 统计结果
     */
    AlarmPushStatisticsVO getStatistics(AlarmPushLogDTO dto);
}
