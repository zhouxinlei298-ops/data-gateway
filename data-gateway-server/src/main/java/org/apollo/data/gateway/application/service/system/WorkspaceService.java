package org.apollo.data.gateway.application.service.system;


import org.apollo.data.gateway.domain.model.vo.system.WorkspaceTransformTaskStatsVO;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceVO;

/**
 * description: 工作台服务类
 *
 * @author zhouxinlei
 * @since 2024-04-16 10:19:31
 */
public interface WorkspaceService {

    /**
     * 工作台统计
     *
     * @return WorkspaceVO
     */
    WorkspaceVO getCount();

    /**
     * 工作台月度数据转换任务统计
     *
     * @param month 统计月份，格式 yyyy-MM，为空时默认当月
     * @return WorkspaceTransformTaskStatsVO
     */
    WorkspaceTransformTaskStatsVO getTransformTaskMonthStats(String month);

}
