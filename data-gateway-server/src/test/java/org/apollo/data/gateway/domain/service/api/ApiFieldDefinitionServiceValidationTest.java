package org.apollo.data.gateway.domain.service.api;

import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.application.service.api.ModelDataScopeRepository;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataUpdateDTO;
import org.apollo.data.gateway.domain.repository.api.ModelDataRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ModelData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiFieldDefinitionServiceValidationTest {

    @Test
    void requestFieldSaveValidatesFieldPath() {
        ApiRequestFieldRepository requestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiRequestFieldServiceImpl service = new ApiRequestFieldServiceImpl(
                requestFieldRepository,
                mock(ApiRepository.class),
                mock(ModelScopeRefreshService.class)
        );

        assertThatThrownBy(() -> service.save(requestSaveDto("userCode", "userCode", FieldTypeEnum.STRING.getCode())))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("字段路径必须以 / 开头");

        verify(requestFieldRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void requestFieldUpdateValidatesCollectionCode() {
        ApiRequestFieldRepository requestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiRequestFieldServiceImpl service = new ApiRequestFieldServiceImpl(
                requestFieldRepository,
                mock(ApiRepository.class),
                mock(ModelScopeRefreshService.class)
        );

        assertThatThrownBy(() -> service.updateById(requestUpdateDto(
                        "id",
                        "/organizationList/objectId",
                        FieldTypeEnum.STRING.getCode())))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("字段编码必须使用点号格式");

        verify(requestFieldRepository, never()).update(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void responseFieldSaveValidatesTooDeepFieldPath() {
        ApiResponseFieldRepository responseFieldRepository = mock(ApiResponseFieldRepository.class);
        ApiResponseFieldServiceImpl service = new ApiResponseFieldServiceImpl(
                responseFieldRepository,
                mock(ApiRepository.class),
                mock(ModelScopeRefreshService.class));

        assertThatThrownBy(() -> service.save(responseSaveDto(
                        "files.meta.name",
                        "/files/meta/name",
                        FieldTypeEnum.STRING.getCode())))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("仅支持普通字段 /userCode 或一层对象/集合子字段");

        verify(responseFieldRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void responseFieldUpdateValidatesInvalidFieldType() {
        ApiResponseFieldRepository responseFieldRepository = mock(ApiResponseFieldRepository.class);
        ApiResponseFieldServiceImpl service = new ApiResponseFieldServiceImpl(
                responseFieldRepository,
                mock(ApiRepository.class),
                mock(ModelScopeRefreshService.class));

        assertThatThrownBy(() -> service.updateById(responseUpdateDto(
                        "organizationList.id",
                        "/organizationList/objectId",
                        "UNKNOWN")))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("字段类型【UNKNOWN】无法解析");

        verify(responseFieldRepository, never()).update(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void modelDataSaveValidatesFieldPath() {
        ModelDataRepository modelDataRepository = mock(ModelDataRepository.class);
        ModelDataServiceImpl service = new ModelDataServiceImpl(
                modelDataRepository,
                mock(ModelRepository.class),
                mock(ModelDataScopeRepository.class));

        assertThatThrownBy(() -> service.save(modelDataSaveDto(
                        "userCode",
                        "userCode",
                        FieldTypeEnum.STRING.getCode())))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("字段路径必须以 / 开头");

        verify(modelDataRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void modelDataUpdateValidatesPlainPathCodeShape() {
        ModelDataRepository modelDataRepository = mock(ModelDataRepository.class);
        ModelDataServiceImpl service = new ModelDataServiceImpl(
                modelDataRepository,
                mock(ModelRepository.class),
                mock(ModelDataScopeRepository.class));

        assertThatThrownBy(() -> service.updateById(modelDataUpdateDto(
                        "dataInfo.id",
                        "/dataInfo",
                        FieldTypeEnum.STRING.getCode())))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("字段编码不能使用对象/集合点号格式");

        verify(modelDataRepository, never()).update(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void requestFieldSaveRejectsMissingParentField() {
        ApiRequestFieldRepository requestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiRequestFieldServiceImpl service = new ApiRequestFieldServiceImpl(
                requestFieldRepository,
                mock(ApiRepository.class),
                mock(ModelScopeRefreshService.class));

        assertThatThrownBy(() -> service.save(requestSaveDto(
                        "organizationList.id",
                        "/organizationList/id",
                        FieldTypeEnum.STRING.getCode())))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("父字段【organizationList】不存在");

        verify(requestFieldRepository, never()).save(any());
    }

    @Test
    void responseFieldSaveRejectsNonContainerParentField() {
        ApiResponseFieldRepository responseFieldRepository = mock(ApiResponseFieldRepository.class);
        when(responseFieldRepository.getOne(any())).thenReturn(new ApiResponseField()
                .setFieldCode("user")
                .setFieldPath("/user")
                .setFieldType(FieldTypeEnum.STRING.getCode()));
        ApiResponseFieldServiceImpl service = new ApiResponseFieldServiceImpl(
                responseFieldRepository,
                mock(ApiRepository.class),
                mock(ModelScopeRefreshService.class));

        assertThatThrownBy(() -> service.save(responseSaveDto(
                        "user.name",
                        "/user/name",
                        FieldTypeEnum.STRING.getCode())))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("父字段【user】必须是对象或数组");

        verify(responseFieldRepository, never()).save(any());
    }

    @Test
    void modelDataSaveRejectsNestedContainerField() {
        ModelDataRepository modelDataRepository = mock(ModelDataRepository.class);
        when(modelDataRepository.getOne(any())).thenReturn(new ModelData()
                .setFieldCode("items")
                .setFieldPath("/items")
                .setFieldType(FieldTypeEnum.ARRAY.getCode()));
        ModelDataServiceImpl service = new ModelDataServiceImpl(
                modelDataRepository,
                mock(ModelRepository.class),
                mock(ModelDataScopeRepository.class));

        assertThatThrownBy(() -> service.save(modelDataSaveDto(
                        "items.detail",
                        "/items/detail",
                        FieldTypeEnum.OBJECT.getCode())))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("对象/集合子字段不能再配置为对象或数组");

        verify(modelDataRepository, never()).save(any());
    }

    @Test
    void requestFieldSaveRejectsScalarParentWhenChildrenExist() {
        ApiRequestFieldRepository requestFieldRepository = mock(ApiRequestFieldRepository.class);
        when(requestFieldRepository.count(any())).thenReturn(0L, 1L);
        ApiRequestFieldServiceImpl service = new ApiRequestFieldServiceImpl(
                requestFieldRepository,
                mock(ApiRepository.class),
                mock(ModelScopeRefreshService.class));

        assertThatThrownBy(() -> service.save(requestSaveDto(
                        "organizationList",
                        "/organizationList",
                        FieldTypeEnum.STRING.getCode())))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("已有子字段，字段类型必须是对象或数组");

        verify(requestFieldRepository, never()).save(any());
    }

    @Test
    void modelDataSaveAllowsChildFieldWhenParentIsObject() {
        ModelDataRepository modelDataRepository = mock(ModelDataRepository.class);
        when(modelDataRepository.getOne(any())).thenReturn(new ModelData()
                .setFieldCode("user")
                .setFieldPath("/user")
                .setFieldType(FieldTypeEnum.OBJECT.getCode()));
        when(modelDataRepository.save(any())).thenReturn(true);
        ModelDataServiceImpl service = new ModelDataServiceImpl(
                modelDataRepository,
                mock(ModelRepository.class),
                mock(ModelDataScopeRepository.class));

        service.save(modelDataSaveDto(
                "user.name",
                "/user/name",
                FieldTypeEnum.STRING.getCode()));

        verify(modelDataRepository).save(any());
    }

    private static ApiRequestFieldSaveDTO requestSaveDto(String fieldCode, String fieldPath, String fieldType) {
        return new ApiRequestFieldSaveDTO()
                .setApiId(1L)
                .setModelDataId(1L)
                .setFieldCode(fieldCode)
                .setFieldName("字段")
                .setFieldPath(fieldPath)
                .setFieldType(fieldType)
                .setLocation(3)
                .setRequired(false)
                .setVersion("1.0")
                .setStatus(true);
    }

    private static ApiRequestFieldUpdateDTO requestUpdateDto(String fieldCode, String fieldPath, String fieldType) {
        return new ApiRequestFieldUpdateDTO()
                .setId(1L)
                .setApiId(1L)
                .setModelDataId(1L)
                .setFieldCode(fieldCode)
                .setFieldName("字段")
                .setFieldPath(fieldPath)
                .setFieldType(fieldType)
                .setLocation(3)
                .setRequired(false)
                .setVersion("1.0")
                .setStatus(true);
    }

    private static ApiResponseFieldSaveDTO responseSaveDto(String fieldCode, String fieldPath, String fieldType) {
        return new ApiResponseFieldSaveDTO()
                .setApiId(1L)
                .setModelDataId(1L)
                .setFieldCode(fieldCode)
                .setFieldName("字段")
                .setFieldPath(fieldPath)
                .setFieldType(fieldType)
                .setRequired(false)
                .setVersion("1.0")
                .setStatus(true);
    }

    private static ApiResponseFieldUpdateDTO responseUpdateDto(String fieldCode, String fieldPath, String fieldType) {
        return new ApiResponseFieldUpdateDTO()
                .setId(1L)
                .setApiId(1L)
                .setModelDataId(1L)
                .setFieldCode(fieldCode)
                .setFieldName("字段")
                .setFieldPath(fieldPath)
                .setFieldType(fieldType)
                .setRequired(false)
                .setVersion("1.0")
                .setStatus(true);
    }

    private static ApiModelDataSaveDTO modelDataSaveDto(String fieldCode, String fieldPath, String fieldType) {
        return new ApiModelDataSaveDTO()
                .setModelId(1L)
                .setDataType("request")
                .setFieldCode(fieldCode)
                .setFieldName("字段")
                .setFieldPath(fieldPath)
                .setFieldType(fieldType)
                .setRequired(false)
                .setVersion("1.0")
                .setStatus(true);
    }

    private static ApiModelDataUpdateDTO modelDataUpdateDto(String fieldCode, String fieldPath, String fieldType) {
        return new ApiModelDataUpdateDTO()
                .setId(1L)
                .setModelId(1L)
                .setDataType("request")
                .setFieldCode(fieldCode)
                .setFieldName("字段")
                .setFieldPath(fieldPath)
                .setFieldType(fieldType)
                .setRequired(false)
                .setVersion("1.0")
                .setStatus(true);
    }
}
