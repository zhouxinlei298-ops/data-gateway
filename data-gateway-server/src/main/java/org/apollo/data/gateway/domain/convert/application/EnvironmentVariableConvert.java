package org.apollo.data.gateway.domain.convert.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.EnvironmentVariableExportVO;
import org.apollo.data.gateway.domain.model.vo.application.EnvironmentVariableVO;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 应用环境变量 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
@Mapper
public interface EnvironmentVariableConvert {

    EnvironmentVariableConvert INSTANCE = Mappers.getMapper(EnvironmentVariableConvert.class);

    /**
     * environmentVariableDto转换为EnvironmentVariable
     *
     * @param environmentVariableDto 应用环境变量DTO对象
     * @return EnvironmentVariable
     */
    EnvironmentVariable convertEnvironmentVariable(EnvironmentVariableDTO environmentVariableDto);

    /**
     * environmentVariableSaveDto转换为EnvironmentVariable
     *
     * @param environmentVariableSaveDto 应用环境变量保存对象
     * @return EnvironmentVariable
     */
    EnvironmentVariable convertEnvironmentVariable(EnvironmentVariableSaveDTO environmentVariableSaveDto);

    /**
     * environmentVariableUpdateDto转换为EnvironmentVariable
     *
     * @param environmentVariableUpdateDto 应用环境变量更新对象
     * @return EnvironmentVariable
     */
    EnvironmentVariable convertEnvironmentVariable(EnvironmentVariableUpdateDTO environmentVariableUpdateDto);

    /**
     * EnvironmentVariable转换为EnvironmentVariableVO
     *
     * @param environmentVariable 应用环境变量DTO对象
     * @return EnvironmentVariableVO
     */
    EnvironmentVariableVO convertEnvironmentVariableVo(EnvironmentVariable environmentVariable);

    /**
     * environmentVariable列表转换为EnvironmentVariableVO列表
     *
     * @param environmentVariableList 应用环境变量列表
     * @return List<EnvironmentVariableVO>
     */
    List<EnvironmentVariableVO> convertEnvironmentVariableVoList(List<EnvironmentVariable> environmentVariableList);

    /**
     * 应用环境变量分页对象转换为EnvironmentVariableVO分页对象
     *
     * @param environmentVariablePage 应用环境变量分页对象
     * @return Page<EnvironmentVariableVO>
     */
    Page<EnvironmentVariableVO> convertEnvironmentVariableVoPage(Page<EnvironmentVariable> environmentVariablePage);

    /**
     * 应用环境变量列表转化为应用环境变量导出VO对象列表
     *
     * @param environmentVariableList 应用环境变量列表
     * @return List<EnvironmentVariableExportVO>
     */
    List<EnvironmentVariableExportVO> convertEnvironmentVariableExportVoList(List<EnvironmentVariable> environmentVariableList);
}
