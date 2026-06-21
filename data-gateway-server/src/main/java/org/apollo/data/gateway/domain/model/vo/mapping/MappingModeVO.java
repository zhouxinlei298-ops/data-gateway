package org.apollo.data.gateway.domain.model.vo.mapping;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 字段映射取值模式VO。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "字段映射取值模式VO")
public class MappingModeVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -6909557432990258617L;

    @Schema(description = "模式编码")
    private String code;

    @Schema(description = "模式名称")
    private String label;

    @Schema(description = "模式能力矩阵")
    private Capability capability;

    @Schema(description = "支持的规则类型")
    private List<String> supportedRuleTypes;

    /**
     * <p>
     * 字段映射取值模式能力矩阵VO。
     * </p>
     *
     * @author zhouxinlei
     * @version 1.0
     * @since 2026-06-14 11:08:15
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Accessors(chain = true)
    @Schema(description = "字段映射取值模式能力矩阵VO")
    public static class Capability implements Serializable {

        @Serial
        private static final long serialVersionUID = -8207233235617514093L;

        @Schema(description = "是否读取源字段值")
        private boolean sourceValue;

        @Schema(description = "是否读取固定值")
        private boolean staticValue;

        @Schema(description = "是否启用值映射表")
        private boolean valueMapping;

        @Schema(description = "是否支持默认值规则")
        private boolean defaultRule;

        @Schema(description = "是否支持条件规则")
        private boolean conditionRule;

        @Schema(description = "是否支持组合规则")
        private boolean composeRule;

        @Schema(description = "是否支持类型转换规则")
        private boolean typeConversionRule;
    }
}
