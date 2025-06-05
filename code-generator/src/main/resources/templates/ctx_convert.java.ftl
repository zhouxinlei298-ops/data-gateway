package ${customFileConfig.convertConfig.packageName};

import ${package.Entity}.${entity};
import ${customFileConfig.voConfig.packageName}.${entity}VO;
import ${customFileConfig.saveDtoFileConfig.packageName}.${entity}SaveDTO;
import ${customFileConfig.updateDtoFileConfig.packageName}.${entity}UpdateDTO;
import ${customFileConfig.dtoConfig.packageName}.${entity}DTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * <p>
 * ${table.comment!} 转换类
 * </p>
 *
 * @author ${author}
 * @since ${date}
 */
<#if kotlin>
@Mapper
interface ${entity}Convert
<#else>
@Mapper
public interface ${entity}Convert {

    ${entity}Convert INSTANCE = Mappers.getMapper(${entity}Convert.class);

    /**
     * ${entity?uncap_first}Dto转换为${entity}
     *
     * @param ${entity?uncap_first}Dto ${table.comment!}DTO对象
     * @return ${entity}
     */
    ${entity} convert${entity}(${entity}DTO ${entity?uncap_first}Dto);

    /**
     * ${entity?uncap_first}SaveDto转换为${entity}
     *
     * @param ${entity?uncap_first}SaveDto ${table.comment!}保存对象
     * @return ${entity}
     */
    ${entity} convert${entity}(${entity}SaveDTO ${entity?uncap_first}SaveDto);

    /**
     * ${entity?uncap_first}UpdateDto转换为${entity}
     *
     * @param ${entity?uncap_first}UpdateDto ${table.comment!}更新对象
     * @return ${entity}
     */
    ${entity} convert${entity}(${entity}UpdateDTO ${entity?uncap_first}UpdateDto);

    /**
     * ${entity}转换为${entity}VO
     *
     * @param ${entity?uncap_first} ${table.comment!}DTO对象
     * @return ${entity}VO
     */
    ${entity}VO convert${entity}Vo(${entity} ${entity?uncap_first});

    /**
     * ${entity?uncap_first}列表转换为${entity}VO列表
     *
     * @param ${entity?uncap_first}List ${table.comment!}列表
     * @return List<${entity}VO>
     */
    List<${entity}VO> convert${entity}VoList(List<${entity}> ${entity?uncap_first}List);

    /**
     * ${table.comment!}分页对象转换为${entity}VO分页对象
     *
     * @param ${entity?uncap_first}Page ${table.comment!}分页对象
     * @return Page<${entity}VO>
     */
    Page<${entity}VO> convert${entity}VoPage(Page<${entity}> ${entity?uncap_first}Page);
}
</#if>
