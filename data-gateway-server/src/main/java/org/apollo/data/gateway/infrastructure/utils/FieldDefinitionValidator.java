package org.apollo.data.gateway.infrastructure.utils;

import com.github.sparkzxl.core.support.ArgumentException;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;

/**
 * API字段定义结构校验器。
 * <p>
 * 字段定义是字段映射配置的上游数据源，因此在保存/更新字段时提前校验路径结构，
 * 避免后续 FieldMapping 运行期才发现路径无法解析。该校验器只检查字段定义自身的
 * 结构合法性，不判断请求 Schema 包装层语义，也不跨记录校验父字段是否存在。
 */
public class FieldDefinitionValidator {

    public record ParentField(String code, String path) {
    }

    public static void validate(String fieldCode, String fieldPath, String fieldType) {
        String[] pathParts = validateFieldPath(fieldPath);
        String[] codeParts = validateFieldCode(fieldCode);
        validateFieldType(fieldType);
        validateNestedShape(fieldPath, pathParts, fieldCode, codeParts);
    }

    public static ParentField resolveParentField(String fieldCode, String fieldPath) {
        String[] pathParts = validateFieldPath(fieldPath);
        String[] codeParts = validateFieldCode(fieldCode);
        validateNestedShape(fieldPath, pathParts, fieldCode, codeParts);
        if (pathParts.length != 2) {
            return null;
        }
        return new ParentField(codeParts[0], "/" + pathParts[0]);
    }

    public static boolean isContainerFieldType(String fieldType) {
        FieldTypeEnum fieldTypeEnum = FieldTypeEnum.get(fieldType);
        return FieldTypeEnum.ARRAY == fieldTypeEnum || FieldTypeEnum.OBJECT == fieldTypeEnum;
    }

    private static String[] validateFieldPath(String fieldPath) {
        ArgumentAssert.notEmpty(fieldPath, "字段路径不能为空");
        if (!fieldPath.startsWith("/")) {
            throw new ArgumentException("字段路径必须以 / 开头，例如 /userCode 或 /organizationList/objectId");
        }
        String[] pathParts = fieldPath.substring(1).split("/", -1);
        if (pathParts.length == 0 || hasBlankPart(pathParts)) {
            throw new ArgumentException("字段路径格式不正确: " + fieldPath);
        }
        if (pathParts.length > 2) {
            throw new ArgumentException("当前字段路径仅支持普通字段 /userCode 或一层对象/集合子字段 "
                    + "/organizationList/objectId，不支持: " + fieldPath);
        }
        return pathParts;
    }

    private static String[] validateFieldCode(String fieldCode) {
        ArgumentAssert.notEmpty(fieldCode, "字段编码不能为空");
        if (fieldCode.contains("/")) {
            throw new ArgumentException("字段编码不能使用 / 路径格式，请使用 userCode 或 organizationList.id");
        }
        String[] codeParts = fieldCode.split("\\.", -1);
        if (codeParts.length > 2 || hasBlankPart(codeParts)) {
            throw new ArgumentException("字段编码仅支持普通字段 userCode 或一层对象/集合子字段 organizationList.id，"
                    + "不支持: " + fieldCode);
        }
        return codeParts;
    }

    private static void validateFieldType(String fieldType) {
        ArgumentAssert.notEmpty(fieldType, "字段类型不能为空");
        FieldTypeEnum fieldTypeEnum = FieldTypeEnum.get(fieldType);
        ArgumentAssert.notNull(fieldTypeEnum, "字段类型【{}】无法解析", fieldType);
    }

    private static void validateNestedShape(String fieldPath,
                                            String[] pathParts,
                                            String fieldCode,
                                            String[] codeParts) {
        if (pathParts.length == 2 && codeParts.length != 2) {
            throw new ArgumentException("对象/集合子字段路径 " + fieldPath
                    + " 的字段编码必须使用点号格式，例如 organizationList.id，当前为: " + fieldCode);
        }
        if (pathParts.length == 1 && codeParts.length == 2) {
            throw new ArgumentException("普通字段路径 " + fieldPath
                    + " 的字段编码不能使用对象/集合点号格式，当前为: " + fieldCode);
        }
    }

    private static boolean hasBlankPart(String[] parts) {
        for (String part : parts) {
            if (StringUtils.isBlank(part)) {
                return true;
            }
        }
        return false;
    }
}
