package org.apollo.data.gateway.interfaces.controller.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiRequestSchemaService;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestSchemaVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API请求体结构定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/api-request-schema")
@Api(tags = {"API请求体结构定义管理"})
@RequiredArgsConstructor
public class ApiRequestSchemaController {

    private final ApiRequestSchemaService apiRequestSchemaService;

    /**
     * API请求体结构定义分页查询
     *
     * @param current:             当前页
     * @param size:                分页显示数量
     * @param apiRequestSchemaDto: API请求体结构定义DTO分页查询对象
     * @return Page<ApiRequestSchema>
     */
    @ApiOperation(value = "API请求体结构定义分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<ApiRequestSchemaVO> apiRequestSchemaPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                         @RequestBody ApiRequestSchemaDTO apiRequestSchemaDto) {
        return apiRequestSchemaService.page(new Page<>(current, size), apiRequestSchemaDto);
    }


    /**
     * API请求体结构定义列表查询
     *
     * @param apiRequestSchemaDto: API请求体结构定义DTO列表查询对象
     * @return List<ApiRequestSchemaVO>
     */
    @ApiOperation(value = "API请求体结构定义列表查询", httpMethod = "POST", response = ApiRequestSchemaVO.class)
    @PostMapping("/list")
    public List<ApiRequestSchemaVO> apiRequestSchemaList(@RequestBody ApiRequestSchemaDTO apiRequestSchemaDto) {
        return apiRequestSchemaService.list(apiRequestSchemaDto);
    }

    /**
     * API请求体结构定义详情查询
     *
     * @param id id
     * @return ApiRequestSchemaVO
     */
    @ApiOperation(value = "API请求体结构定义详情查询", httpMethod = "GET", response = ApiRequestSchemaVO.class)
    @GetMapping("/getById")
    public ApiRequestSchemaVO getApiRequestSchemaById(@RequestParam(value = "id") Long id) {
        return apiRequestSchemaService.getById(id);
    }

    /**
     * API请求体结构定义新增
     *
     * @param apiRequestSchemaSaveDTO: API请求体结构定义新增DTO
     * @return boolean
     */
    @ApiOperation(value = "API请求体结构定义新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveApiRequestSchema(@Validated @RequestBody ApiRequestSchemaSaveDTO apiRequestSchemaSaveDTO) {
        return apiRequestSchemaService.save(apiRequestSchemaSaveDTO);
    }


    /**
     * API请求体结构定义修改
     *
     * @param apiRequestSchemaUpdateDTO: API请求体结构定义修改DTO
     * @return boolean
     */
    @ApiOperation(value = "API请求体结构定义修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateApiRequestSchema(@Validated @RequestBody ApiRequestSchemaUpdateDTO apiRequestSchemaUpdateDTO) {
        return apiRequestSchemaService.updateById(apiRequestSchemaUpdateDTO);
    }


    /**
     * API请求体结构定义删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "API请求体结构定义删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiRequestSchemaService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return apiRequestSchemaService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiRequestSchemaDto API请求体结构定义导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiRequestSchemaDTO apiRequestSchemaDto, HttpServletResponse response) {
        apiRequestSchemaService.exportData(apiRequestSchemaDto, response);
    }

}
