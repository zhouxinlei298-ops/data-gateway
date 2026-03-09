package org.apollo.data.gateway.domain.service.system;

import org.apollo.data.gateway.application.service.system.WorkspaceService;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.system.UserRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * description: 工作台 服务实现类
 *
 * @author zhouxinlei
 * @since 2024-04-16 10:20:22
 */
@Service
public class WorkspaceServiceImpl implements WorkspaceService {

    @Autowired
    private ApiModelRepository apiModelRepository;
    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private ApiRepository apiRepository;
    @Autowired
    private TransformTaskRepository transformTaskRepository;

    @Override
    public WorkspaceVO getCount() {
        WorkspaceVO workspaceVo = new WorkspaceVO();
        long apiModelCount = apiModelRepository.count();
        workspaceVo.setApiModelCount(apiModelCount);
        long appCount = applicationRepository.count();
        workspaceVo.setAppCount(appCount);
        long apiCount = apiRepository.count();
        workspaceVo.setApiModelCount(apiCount);
        long taskCount = transformTaskRepository.count();
        workspaceVo.setTaskCount(taskCount);
        return workspaceVo;
    }
}
