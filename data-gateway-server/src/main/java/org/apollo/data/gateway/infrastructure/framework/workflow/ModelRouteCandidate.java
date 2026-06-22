package org.apollo.data.gateway.infrastructure.framework.workflow;

import java.io.Serializable;

/**
 * 工作流模型路由候选项。
 *
 * @param workflowId     所属工作流定义ID
 * @param nodeKey        命中的任务节点编码
 * @param nodeType       节点类型（START / TASK / END）
 * @param sourceModelCode 节点绑定的 API 模型编码
 * @author zhouxinlei
 * @since 2026-06-22
 */
public record ModelRouteCandidate(Long workflowId, String nodeKey, String nodeType, String sourceModelCode)
        implements Serializable {

    private static final long serialVersionUID = 1L;
}
