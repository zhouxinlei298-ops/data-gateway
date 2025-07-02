package org.apollo.data.gateway.domain.convert.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.EnvironmentVariableVO;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * API请求头定义 转换类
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
     * @param environmentVariableDto API请求头定义DTO对象
     * @return EnvironmentVariable
     */
    EnvironmentVariable convertEnvironmentVariable(EnvironmentVariableDTO environmentVariableDto);

    /**
     * environmentVariableSaveDto转换为EnvironmentVariable
     *
     * @param environmentVariableSaveDto API请求头定义保存对象
     * @return EnvironmentVariable
     */
    EnvironmentVariable convertEnvironmentVariable(EnvironmentVariableSaveDTO environmentVariableSaveDto);

    /**
     * environmentVariableUpdateDto转换为EnvironmentVariable
     *
     * @param environmentVariableUpdateDto API请求头定义更新对象
     * @return EnvironmentVariable
     */
    EnvironmentVariable convertEnvironmentVariable(EnvironmentVariableUpdateDTO environmentVariableUpdateDto);

    /**
     * EnvironmentVariable转换为EnvironmentVariableVO
     *
     * @param environmentVariable API请求头定义DTO对象
     * @return EnvironmentVariableVO
     */
    EnvironmentVariableVO convertEnvironmentVariableVo(EnvironmentVariable environmentVariable);

    /**
     * environmentVariable列表转换为EnvironmentVariableVO列表
     *
     * @param environmentVariableList API请求头定义列表
     * @return List<EnvironmentVariableVO>
     */
    List<EnvironmentVariableVO> convertEnvironmentVariableVoList(List<EnvironmentVariable> environmentVariableList);

    /**
     * API请求头定义分页对象转换为EnvironmentVariableVO分页对象
     *
     * @param environmentVariablePage API请求头定义分页对象
     * @return Page<EnvironmentVariableVO>
     */
    Page<EnvironmentVariableVO> convertEnvironmentVariableVoPage(Page<EnvironmentVariable> environmentVariablePage);
}
