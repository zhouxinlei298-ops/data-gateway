package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.model.vo.task.TaskFieldMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;

import java.util.Arrays;
import java.util.List;

/**
 * 字段映射表与规则类型之间的绑定槽位。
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

    public MappingRuleType ruleType() {
        return ruleType;
    }

    public abstract Long ruleId(TaskFieldMappingDTO source);

    public abstract Long ruleId(FieldMapping mapping);

    public abstract SFunction<FieldMapping, Long> ruleIdColumn();

    public abstract void setRuleId(FieldMapping mapping, Long ruleId);

    public abstract void setRuleId(TaskFieldMappingVO target, Long ruleId);

    public abstract MappingRule rule(FieldMapping mapping);

    public abstract void setRule(FieldMapping mapping, MappingRule rule);

    public RuleBinding bind(FieldMapping mapping) {
        return new RuleBinding(ruleType, ruleId(mapping));
    }

    public static List<MappingRuleBindingSlot> list() {
        return Arrays.asList(values());
    }

    public record RuleBinding(MappingRuleType ruleType, Long ruleId) {

        public boolean hasRule() {
            return ruleId != null;
        }
    }
}
