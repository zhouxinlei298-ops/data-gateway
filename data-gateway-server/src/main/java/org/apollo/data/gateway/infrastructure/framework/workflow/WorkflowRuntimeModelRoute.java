package org.apollo.data.gateway.infrastructure.framework.workflow;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 工作流运行期模型路由。
 * <p>同一个 modelCode 可能对应多个启用工作流的任务节点，candidates 存储所有候选。</p>
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
@Data
@Accessors(chain = true)
public class WorkflowRuntimeModelRoute implements Serializable {

    private static final long serialVersionUID = -3404691889749486200L;

    private boolean matched;
    private List<ModelRouteCandidate> candidates = new ArrayList<>();

    public static WorkflowRuntimeModelRoute empty() {
        return new WorkflowRuntimeModelRoute().setMatched(false);
    }

    /**
     * 单候选便捷方法：只有一个候选时返回它。
     *
     * @return 唯一候选；无候选或多个时返回 null
     */
    public ModelRouteCandidate singleCandidate() {
        if (!matched || candidates == null || candidates.size() != 1) {
            return null;
        }
        return candidates.getFirst();
    }
}
