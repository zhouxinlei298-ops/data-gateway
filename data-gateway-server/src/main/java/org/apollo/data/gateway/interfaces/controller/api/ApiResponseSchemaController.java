package org.apollo.data.gateway.interfaces.controller.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiResponseSchemaService;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseSchemaDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseSchemaSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseSchemaUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiResponseSchemaVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API响应体结构定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/api-response-schema")
@Api(tags = {"API响应体结构定义管理"})
@RequiredArgsConstructor
public class ApiResponseSchemaController {

    private final ApiResponseSchemaService apiResponseSchemaService;

    /**
     * API响应体结构定义分页查询
     *
     * @param current:              当前页
     * @param size:                 分页显示数量
     * @param apiResponseSchemaDto: API响应体结构定义DTO分页查询对象
     * @return Page<ApiResponseSchema>
     */
    @ApiOperation(value = "API响应体结构定义分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<ApiResponseSchemaVO> apiResponseSchemaPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                           @RequestBody ApiResponseSchemaDTO apiResponseSchemaDto) {
        return apiResponseSchemaService.page(new Page<>(current, size), apiResponseSchemaDto);
    }


    /**
     * API响应体结构定义列表查询
     *
     * @param apiResponseSchemaDto: API响应体结构定义DTO列表查询对象
     * @return List<ApiResponseSchemaVO>
     */
    @ApiOperation(value = "API响应体结构定义列表查询", httpMethod = "POST", response = ApiResponseSchemaVO.class)
    @PostMapping("/list")
    public List<ApiResponseSchemaVO> apiResponseSchemaList(@RequestBody ApiResponseSchemaDTO apiResponseSchemaDto) {
        return apiResponseSchemaService.list(apiResponseSchemaDto);
    }

    /**
     * API响应体结构定义详情查询
     *
     * @param id id
     * @return ApiResponseSchemaVO
     */
    @ApiOperation(value = "API响应体结构定义详情查询", httpMethod = "GET", response = ApiResponseSchemaVO.class)
    @GetMapping("/getById")
    public ApiResponseSchemaVO getApiResponseSchemaById(@RequestParam(value = "id") Long id) {
        return apiResponseSchemaService.getById(id);
    }

    /**
     * API响应体结构定义新增
     *
     * @param apiResponseSchemaSaveDTO: API响应体结构定义新增DTO
     * @return boolean
     */
    @ApiOperation(value = "API响应体结构定义新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveApiResponseSchema(@Validated @RequestBody ApiResponseSchemaSaveDTO apiResponseSchemaSaveDTO) {
        return apiResponseSchemaService.save(apiResponseSchemaSaveDTO);
    }


    /**
     * API响应体结构定义修改
     *
     * @param apiResponseSchemaUpdateDTO: API响应体结构定义修改DTO
     * @return boolean
     */
    @ApiOperation(value = "API响应体结构定义修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateApiResponseSchema(@Validated @RequestBody ApiResponseSchemaUpdateDTO apiResponseSchemaUpdateDTO) {
        return apiResponseSchemaService.updateById(apiResponseSchemaUpdateDTO);
    }


    /**
     * API响应体结构定义删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "API响应体结构定义删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiResponseSchemaService.deleteById(id);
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
        return apiResponseSchemaService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiResponseSchemaDto API响应体结构定义导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiResponseSchemaDTO apiResponseSchemaDto, HttpServletResponse response) {
        apiResponseSchemaService.exportData(apiResponseSchemaDto, response);
    }

}
