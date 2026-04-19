package ${package.Controller};

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.github.sparkzxl.web.annotation.ResponseResult;
import org.springframework.validation.annotation.Validated;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import ${customizeConfig.voConfig.packageName}.${entity}VO;
import ${customizeConfig.saveDtoConfig.packageName}.${entity}SaveDTO;
import ${customizeConfig.updateDtoConfig.packageName}.${entity}UpdateDTO;
import ${customizeConfig.dtoConfig.packageName}.${entity}DTO;

<#if superControllerClassPackage??>
import ${superControllerClassPackage};
</#if>
import ${customizeConfig.insideServiceConfig.packageName}.${entity}Service;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpServletResponse;

/**
 * <p>
 * ${table.comment!} 接口管理
 * </p>
 *
 * @author ${author}
 * @since ${date}
 */
@Slf4j
@ResponseResult
<#if restControllerStyle>
@RestController
<#else>
@Controller
</#if>
@RequestMapping("/<#if controllerMappingHyphenStyle??>${controllerMappingHyphen}<#else>${table.entityPath}</#if>")
@Tag(name = "${table.comment!}管理")
@RequiredArgsConstructor
<#if kotlin>
class ${table.controllerName}<#if superControllerClass??> : ${superControllerClass}()</#if>
<#else>
<#if superControllerClass??>
public class ${table.controllerName} extends ${superControllerClass} {
<#else>
public class ${table.controllerName} {
</#if>

    private final ${entity}Service ${entity?uncap_first}Service;

    @Operation(summary = "${table.comment!}分页查询", method="POST")
    @Parameters({
        @Parameter(name = "current", description = "当前页", example = "1"),
        @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "${table.comment!}分页查询")
    @PostMapping("/page")
    public Page<${entity}VO> ${entity?uncap_first}Page(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody ${entity}DTO ${entity?uncap_first}Dto) {
        return ${entity?uncap_first}Service.page(new Page<>(current, size), ${entity?uncap_first}Dto);
    }

    @Operation(summary = "${table.comment!}列表查询", method="POST")
    @HttpRequestLog(value = "${table.comment!}列表查询")
    @PostMapping("/list")
    public List<${entity}VO> ${entity?uncap_first}List(@RequestBody ${entity}DTO ${entity?uncap_first}Dto) {
        return ${entity?uncap_first}Service.list(${entity?uncap_first}Dto);
    }

    @Operation(summary = "${table.comment!}详情查询", method="GET")
    @HttpRequestLog(value = "${table.comment!}详情查询")
    @GetMapping("/getById")
    public ${entity}VO get${entity}ById(@RequestParam(value="id") Long id) {
        return ${entity?uncap_first}Service.getById(id);
    }

    @Operation(summary = "${table.comment!}新增", method="POST")
    @HttpRequestLog(value = "${table.comment!}新增")
    @PostMapping("/save")
    public boolean save${entity}(@Validated @RequestBody ${entity}SaveDTO ${entity?uncap_first}SaveDTO) {
        return ${entity?uncap_first}Service.save(${entity?uncap_first}SaveDTO);
    }


    @Operation(summary = "${table.comment!}修改", method="POST")
    @HttpRequestLog(value = "${table.comment!}修改")
    @PostMapping("/update")
    public boolean update${entity}(@Validated @RequestBody ${entity}UpdateDTO ${entity?uncap_first}UpdateDTO) {
        return ${entity?uncap_first}Service.updateById(${entity?uncap_first}UpdateDTO);
    }

    @Operation(summary = "${table.comment!}删除", method="DELETE")
    @HttpRequestLog(value = "${table.comment!}删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return ${entity?uncap_first}Service.deleteById(id);
    }

    @Operation(summary = "${table.comment!}Excel导入", method="POST")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return ${entity?uncap_first}Service.importExcel(multipartFile);
    }

    @Operation(summary = "${table.comment!}Excel导出", method="POST")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ${entity}DTO ${entity?uncap_first}Dto, HttpServletResponse response) {
        ${entity?uncap_first}Service.exportData(${entity?uncap_first}Dto,response);
    }

}
</#if>
