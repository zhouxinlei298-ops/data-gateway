package org.apollo.data.gateway.infrastructure.framework.transfer;

import com.google.common.collect.Lists;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;

import java.util.List;
import java.util.Optional;

/**
 * 数据字段映射转换器。
 * <p>
 * 将FieldMapping字段映射关系（包含源字段和目标字段定义）转换为DataFieldMapping数据字段映射对象，
 * 用于在数据解析阶段按paramPath从源数据中提取值并映射到目标paramCode字段。
 * <p>
 * 转换规则：
 * <ul>
 *   <li>目标字段编码(paramCode) ← 目标字段的fieldCode</li>
 *   <li>字段类型(paramType) ← 目标字段的fieldType</li>
 *   <li>是否必填(required) ← 目标字段的required</li>
 *   <li>字段路径(paramPath) ← 源字段的fieldPath</li>
 *   <li>默认值(defaultValue) ← 目标字段的defaultValue</li>
 *   <li>值映射(valueMapping) ← FieldMapping 的valueMapping</li>
 * </ul>
 * <p>
 * 配置约定：
 * <ul>
 *   <li>{@code sourceField.fieldPath} 表示从 Schema 抽取后的业务请求体读取源值，例如 {@code /userCode}、
 *   {@code /organizationList/objectId}</li>
 *   <li>{@code targetField.fieldCode} 表示写入目标请求体的字段编码，集合子字段使用点号表达，
 *   例如 {@code organizationList.id}</li>
 *   <li>源路径和目标编码可以不同，用于字段重命名；例如
 *   {@code /organizationList/objectId -> organizationList.id}</li>
 *   <li>外层请求包裹字段（如 {@code dataInfo}）由请求 Schema 的 {@code x-role=request_data}
 *   负责抽取和回填，字段映射中不要写成 {@code /dataInfo/organizationList/objectId}</li>
 * </ul>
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
                    .valueMapping(fieldMapping.getValueMapping())
                    .build());
        }
        return dataFieldMappingList;
    }
}
