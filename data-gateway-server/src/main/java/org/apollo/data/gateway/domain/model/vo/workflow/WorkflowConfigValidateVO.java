package org.apollo.data.gateway.domain.model.vo.workflow;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 工作流配置校验结果。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
@Schema(description = "工作流配置校验结果")
public class WorkflowConfigValidateVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7102186592910188087L;

    @Schema(description = "是否通过")
    private Boolean passed;

    @Schema(description = "校验摘要")
    private String summary;

    @Schema(description = "错误列表")
    private List<String> errors = new ArrayList<>();

    @Schema(description = "警告列表")
    private List<String> warnings = new ArrayList<>();

    public WorkflowConfigValidateVO addError(String message) {
        this.errors.add(message);
        return this;
    }

    public void addWarning(String message) {
        this.warnings.add(message);
    }
}
