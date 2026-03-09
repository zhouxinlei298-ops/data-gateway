package org.apollo.data.gateway.application.service.system;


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
     * @return HomeVO
     */
    WorkspaceVO getCount();

}
