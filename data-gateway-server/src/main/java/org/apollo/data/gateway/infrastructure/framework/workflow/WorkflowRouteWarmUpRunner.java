package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 应用启动后预热已启用工作流的路由缓存。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowRouteWarmUpRunner implements ApplicationRunner {

    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<WorkflowDefinition> enabledWorkflows = workflowDefinitionRepository.list(
                    new LambdaQueryWrapper<WorkflowDefinition>()
                            .eq(WorkflowDefinition::getStatus, Boolean.TRUE));
            if (enabledWorkflows == null || enabledWorkflows.isEmpty()) {
                log.debug("工作流路由缓存预热：没有已启用的工作流定义，跳过预热");
                return;
            }
            int success = 0;
            for (WorkflowDefinition definition : enabledWorkflows) {
                try {
                    workflowRuntimeRouteService.warmUpWorkflowRoute(definition.getId());
                    success++;
                } catch (Exception e) {
                    log.warn("工作流路由缓存预热失败，workflowId={}：{}", definition.getId(), e.getMessage());
                }
            }
            log.debug("工作流路由缓存预热完成：成功 {} / 共 {} 个工作流", success, enabledWorkflows.size());
        } catch (Exception e) {
            log.error("工作流路由缓存预热异常", e);
        }
    }
}
