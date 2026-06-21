package org.apollo.data.gateway.interfaces.controller.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiRequestFieldService;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestFieldVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * API请求字段定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/api-request-field")
@Tag(name = "API请求字段定义管理")
@RequiredArgsConstructor
public class ApiRequestFieldController {

    private final ApiRequestFieldService apiRequestFieldService;

    /**
     * API请求字段定义分页查询
     *
     * @param current:            当前页
     * @param size:               分页显示数量
     * @param apiRequestFieldDto: API请求字段定义DTO分页查询对象
     * @return Page<ApiRequestField>
     */
    @Operation(summary = "API请求字段定义分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "API请求字段定义分页查询")
    @PostMapping("/page")
    public Page<ApiRequestFieldVO> apiRequestFieldPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                       @RequestBody ApiRequestFieldDTO apiRequestFieldDto) {
        return apiRequestFieldService.page(new Page<>(current, size), apiRequestFieldDto);
    }


    /**
     * API请求字段定义列表查询
     *
     * @param apiRequestFieldDto: API请求字段定义DTO列表查询对象
     * @return List<ApiRequestFieldVO>
     */
    @Operation(summary = "API请求字段定义列表查询", method = "POST")
    @HttpRequestLog(value = "API请求字段定义列表查询")
    @PostMapping("/list")
    public List<ApiRequestFieldVO> apiRequestFieldList(@RequestBody ApiRequestFieldDTO apiRequestFieldDto) {
        return apiRequestFieldService.list(apiRequestFieldDto);
    }

    /**
     * API请求字段定义详情查询
     *
     * @param id id
     * @return ApiRequestFieldVO
     */
    @Operation(summary = "API请求字段定义详情查询", method = "GET")
    @HttpRequestLog(value = "API请求字段定义详情查询")
    @GetMapping("/getById")
    public ApiRequestFieldVO getApiRequestFieldById(@RequestParam(value = "id") Long id) {
        return apiRequestFieldService.getById(id);
    }

    /**
     * API请求字段定义新增
     *
     * @param apiRequestFieldSaveDTO: API请求字段定义新增DTO
     * @return boolean
     */
    @Operation(summary = "API请求字段定义新增", method = "POST")
    @HttpRequestLog(value = "API请求字段定义新增")
    @PostMapping("/save")
    public boolean saveApiRequestField(@Validated @RequestBody ApiRequestFieldSaveDTO apiRequestFieldSaveDTO) {
        return apiRequestFieldService.save(apiRequestFieldSaveDTO);
    }


    /**
     * API请求字段定义修改
     *
     * @param apiRequestFieldUpdateDTO: API请求字段定义修改DTO
     * @return boolean
     */
    @Operation(summary = "API请求字段定义修改", method = "POST")
    @HttpRequestLog(value = "API请求字段定义修改")
    @PostMapping("/update")
    public boolean updateApiRequestField(@Validated @RequestBody ApiRequestFieldUpdateDTO apiRequestFieldUpdateDTO) {
        return apiRequestFieldService.updateById(apiRequestFieldUpdateDTO);
    }


    /**
     * API请求字段定义删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "API请求字段定义删除", method = "DELETE")
    @HttpRequestLog(value = "API请求字段定义删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiRequestFieldService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @Operation(summary = "Excel导入", method = "POST")
    @HttpRequestLog(value = "Excel导入")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return apiRequestFieldService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiRequestFieldDto API请求字段定义导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiRequestFieldDTO apiRequestFieldDto, HttpServletResponse response) {
        apiRequestFieldService.exportData(apiRequestFieldDto, response);
    }

}
