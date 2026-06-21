package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.model.vo.task.TaskFieldMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;

import java.util.Arrays;
import java.util.List;

/**
 * <p>
 * 字段映射表与规则类型之间的绑定槽位。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public enum MappingRuleBindingSlot {

    DEFAULT(MappingRuleType.DEFAULT) {
        @Override
        public Long ruleId(TaskFieldMappingDTO source) {
            return source.getDefaultRuleId();
        }

        @Override
        public Long ruleId(FieldMapping mapping) {
            return mapping.getDefaultRuleId();
        }

        @Override
        public SFunction<FieldMapping, Long> ruleIdColumn() {
            return FieldMapping::getDefaultRuleId;
        }

        @Override
        public void setRuleId(FieldMapping mapping, Long ruleId) {
            mapping.setDefaultRuleId(ruleId);
        }

        @Override
        public void setRuleId(TaskFieldMappingVO target, Long ruleId) {
            target.setDefaultRuleId(ruleId);
        }

        @Override
        public MappingRule rule(FieldMapping mapping) {
            return mapping.getDefaultRule();
        }

        @Override
        public void setRule(FieldMapping mapping, MappingRule rule) {
            mapping.setDefaultRule(rule);
        }
    },
    CONDITION(MappingRuleType.CONDITION) {
        @Override
        public Long ruleId(TaskFieldMappingDTO source) {
            return source.getConditionRuleId();
        }

        @Override
        public Long ruleId(FieldMapping mapping) {
            return mapping.getConditionRuleId();
        }

        @Override
        public SFunction<FieldMapping, Long> ruleIdColumn() {
            return FieldMapping::getConditionRuleId;
        }

        @Override
        public void setRuleId(FieldMapping mapping, Long ruleId) {
            mapping.setConditionRuleId(ruleId);
        }

        @Override
        public void setRuleId(TaskFieldMappingVO target, Long ruleId) {
            target.setConditionRuleId(ruleId);
        }

        @Override
        public MappingRule rule(FieldMapping mapping) {
            return mapping.getConditionRule();
        }

        @Override
        public void setRule(FieldMapping mapping, MappingRule rule) {
            mapping.setConditionRule(rule);
        }
    },
    COMPOSE(MappingRuleType.COMPOSE) {
        @Override
        public Long ruleId(TaskFieldMappingDTO source) {
            return source.getComposeRuleId();
        }

        @Override
        public Long ruleId(FieldMapping mapping) {
            return mapping.getComposeRuleId();
        }

        @Override
        public SFunction<FieldMapping, Long> ruleIdColumn() {
            return FieldMapping::getComposeRuleId;
        }

        @Override
        public void setRuleId(FieldMapping mapping, Long ruleId) {
            mapping.setComposeRuleId(ruleId);
        }

        @Override
        public void setRuleId(TaskFieldMappingVO target, Long ruleId) {
            target.setComposeRuleId(ruleId);
        }

        @Override
        public MappingRule rule(FieldMapping mapping) {
            return mapping.getComposeRule();
        }

        @Override
        public void setRule(FieldMapping mapping, MappingRule rule) {
            mapping.setComposeRule(rule);
        }
    },
    TYPE_CONVERSION(MappingRuleType.TYPE_CONVERSION) {
        @Override
        public Long ruleId(TaskFieldMappingDTO source) {
            return source.getTypeConversionRuleId();
        }

        @Override
        public Long ruleId(FieldMapping mapping) {
            return mapping.getTypeConversionRuleId();
        }

        @Override
        public SFunction<FieldMapping, Long> ruleIdColumn() {
            return FieldMapping::getTypeConversionRuleId;
        }

        @Override
        public void setRuleId(FieldMapping mapping, Long ruleId) {
            mapping.setTypeConversionRuleId(ruleId);
        }

        @Override
        public void setRuleId(TaskFieldMappingVO target, Long ruleId) {
            target.setTypeConversionRuleId(ruleId);
        }

        @Override
        public MappingRule rule(FieldMapping mapping) {
            return mapping.getTypeConversionRule();
        }

        @Override
        public void setRule(FieldMapping mapping, MappingRule rule) {
            mapping.setTypeConversionRule(rule);
        }
    };

    private final MappingRuleType ruleType;

    MappingRuleBindingSlot(MappingRuleType ruleType) {
        this.ruleType = ruleType;
    }

    /**
     * 返回所有规则绑定槽位。
     *
     * @return 槽位列表
     */
    public static List<MappingRuleBindingSlot> list() {
        return Arrays.asList(values());
    }

    /**
     * 返回槽位绑定的规则类型。
     *
     * @return 规则类型
     */
    public MappingRuleType ruleType() {
        return ruleType;
    }

    /**
     * 从字段映射保存请求中读取该槽位的规则 ID。
     *
     * @param source 字段映射保存请求
     * @return 规则 ID
     */
    public abstract Long ruleId(TaskFieldMappingDTO source);

    /**
     * 从字段映射实体中读取该槽位的规则 ID。
     *
     * @param mapping 字段映射实体
     * @return 规则 ID
     */
    public abstract Long ruleId(FieldMapping mapping);

    /**
     * 返回该槽位规则 ID 在字段映射实体上的列引用。
     *
     * @return MyBatis-Plus 字段函数
     */
    public abstract SFunction<FieldMapping, Long> ruleIdColumn();

    /**
     * 写入字段映射实体上的规则 ID。
     *
     * @param mapping 字段映射实体
     * @param ruleId  规则 ID
     */
    public abstract void setRuleId(FieldMapping mapping, Long ruleId);

    /**
     * 写入字段映射视图对象上的规则 ID。
     *
     * @param target 字段映射视图对象
     * @param ruleId 规则 ID
     */
    public abstract void setRuleId(TaskFieldMappingVO target, Long ruleId);

    /**
     * 从字段映射实体中读取该槽位预加载的规则实体。
     *
     * @param mapping 字段映射实体
     * @return 规则实体
     */
    public abstract MappingRule rule(FieldMapping mapping);

    /**
     * 写入字段映射实体上的预加载规则实体。
     *
     * @param mapping 字段映射实体
     * @param rule    规则实体
     */
    public abstract void setRule(FieldMapping mapping, MappingRule rule);

    /**
     * 从字段映射实体生成规则绑定描述。
     *
     * @param mapping 字段映射实体
     * @return 规则类型与规则 ID 的绑定
     */
    public RuleBinding bind(FieldMapping mapping) {
        return new RuleBinding(ruleType, ruleId(mapping));
    }

    /**
     * 单个规则类型与规则 ID 的绑定。
     *
     * @param ruleType 规则类型
     * @param ruleId   规则 ID
     */
    public record RuleBinding(MappingRuleType ruleType, Long ruleId) {

        /**
         * 判断该绑定是否引用了实际规则。
         *
         * @return 规则 ID 非空时返回 true
         */
        public boolean hasRule() {
            return ruleId != null;
        }
    }
}
