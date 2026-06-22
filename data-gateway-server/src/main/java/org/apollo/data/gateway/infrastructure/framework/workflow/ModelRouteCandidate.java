package org.apollo.data.gateway.infrastructure.framework.workflow;

import java.io.Serializable;

/**
 * 工作流模型路由候选项。
 * <p>携带触发规则的关键字段，使多候选匹配时无需逐个加载完整工作流路由即可提取业务标识。</p>
 *
 * @param workflowId      所属工作流定义ID
 * @param workflowKey     所属工作流标识（用于实例查询）
 * @param workflowVersion 所属工作流版本
 * @param nodeKey         命中的任务节点编码
 * @param nodeType        节点类型（START / TASK / END）
 * @param sourceModelCode 节点绑定的 API 模型编码
 * @param businessKeyCode 业务标识编码（来自触发规则）
 * @param businessKeyExpr 业务标识提取表达式（来自触发规则）
 * @author zhouxinlei
 * @since 2026-06-22
 */
public record ModelRouteCandidate(Long workflowId, String workflowKey, Integer workflowVersion,
                                  String nodeKey, String nodeType, String sourceModelCode,
                                  String businessKeyCode, String businessKeyExpr)
        implements Serializable {

    private static final long serialVersionUID = 1L;
}
