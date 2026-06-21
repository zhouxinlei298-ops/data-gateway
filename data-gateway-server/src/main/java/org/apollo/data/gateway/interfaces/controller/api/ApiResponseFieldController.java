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
import org.apollo.data.gateway.application.service.api.ApiResponseFieldService;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiResponseFieldVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * API响应字段定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/api-response-field")
@Tag(name = "API响应字段定义管理")
@RequiredArgsConstructor
public class ApiResponseFieldController {

    private final ApiResponseFieldService apiResponseFieldService;

    /**
     * API响应字段定义分页查询
     *
     * @param current:             当前页
     * @param size:                分页显示数量
     * @param apiResponseFieldDto: API响应字段定义DTO分页查询对象
     * @return Page<ApiResponseField>
     */
    @Operation(summary = "API响应字段定义分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "API响应字段定义分页查询")
    @PostMapping("/page")
    public Page<ApiResponseFieldVO> apiResponseFieldPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                         @RequestBody ApiResponseFieldDTO apiResponseFieldDto) {
        return apiResponseFieldService.page(new Page<>(current, size), apiResponseFieldDto);
    }


    /**
     * API响应字段定义列表查询
     *
     * @param apiResponseFieldDto: API响应字段定义DTO列表查询对象
     * @return List<ApiResponseFieldVO>
     */
    @Operation(summary = "API响应字段定义列表查询", method = "POST")
    @HttpRequestLog(value = "API响应字段定义列表查询")
    @PostMapping("/list")
    public List<ApiResponseFieldVO> apiResponseFieldList(@RequestBody ApiResponseFieldDTO apiResponseFieldDto) {
        return apiResponseFieldService.list(apiResponseFieldDto);
    }

    /**
     * API响应字段定义详情查询
     *
     * @param id id
     * @return ApiResponseFieldVO
     */
    @Operation(summary = "API响应字段定义详情查询", method = "GET")
    @HttpRequestLog(value = "API响应字段定义详情查询")
    @GetMapping("/getById")
    public ApiResponseFieldVO getApiResponseFieldById(@RequestParam(value = "id") Long id) {
        return apiResponseFieldService.getById(id);
    }

    /**
     * API响应字段定义新增
     *
     * @param apiResponseFieldSaveDTO: API响应字段定义新增DTO
     * @return boolean
     */
    @Operation(summary = "API响应字段定义新增", method = "POST")
    @HttpRequestLog(value = "API响应字段定义新增")
    @PostMapping("/save")
    public boolean saveApiResponseField(@Validated @RequestBody ApiResponseFieldSaveDTO apiResponseFieldSaveDTO) {
        return apiResponseFieldService.save(apiResponseFieldSaveDTO);
    }


    /**
     * API响应字段定义修改
     *
     * @param apiResponseFieldUpdateDTO: API响应字段定义修改DTO
     * @return boolean
     */
    @Operation(summary = "API响应字段定义修改", method = "POST")
    @HttpRequestLog(value = "API响应字段定义修改")
    @PostMapping("/update")
    public boolean updateApiResponseField(@Validated @RequestBody ApiResponseFieldUpdateDTO apiResponseFieldUpdateDTO) {
        return apiResponseFieldService.updateById(apiResponseFieldUpdateDTO);
    }


    /**
     * API响应字段定义删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "API响应字段定义删除", method = "DELETE")
    @HttpRequestLog(value = "API响应字段定义删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiResponseFieldService.deleteById(id);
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
        return apiResponseFieldService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiResponseFieldDto API响应字段定义导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiResponseFieldDTO apiResponseFieldDto, HttpServletResponse response) {
        apiResponseFieldService.exportData(apiResponseFieldDto, response);
    }

}
