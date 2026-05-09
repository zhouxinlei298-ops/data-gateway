package org.apollo.data.gateway.infrastructure.framework.transfer;

import com.google.common.collect.Lists;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;

import java.util.List;
import java.util.Optional;

/**
 * <p>
 * 数据字段映射Transfer
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-05-09 16:58
 */
public enum DataFieldMappingTransfer {

    INSTANCE;

    /**
     * 字段映射关系转换API字段映射
     * @param fieldMappingList 字段映射关系
     * @return List<DataFieldMapping>
     */
    public List<DataFieldMapping> fieldMappingTransfer(List<FieldMapping> fieldMappingList) {
        if (CollectionUtils.isEmpty(fieldMappingList)){
            return Lists.newArrayList();
        }
        List<DataFieldMapping> dataFieldMappingList = Lists.newArrayList();
        for (FieldMapping fieldMapping : fieldMappingList) {
            ApiRequestField targetField = fieldMapping.getTargetField();
            ApiRequestField sourceField = fieldMapping.getSourceField();
            dataFieldMappingList.add(DataFieldMapping.builder()
                    .paramCode(targetField.getFieldCode())
                    .paramType(targetField.getFieldType())
                    .required(targetField.getRequired())
                    .paramPath(sourceField.getFieldPath())
                    .defaultValue(targetField.getDefaultValue())
                    .valueMapping(targetField.getValueMapping())
                    .build());
        }
        return dataFieldMappingList;
    }
}
