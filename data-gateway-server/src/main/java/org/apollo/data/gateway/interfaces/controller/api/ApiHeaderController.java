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
import org.apollo.data.gateway.application.service.api.ApiHeaderService;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiHeaderVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * API请求头定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/api-header")
@Tag(name = "API请求头定义管理")
@RequiredArgsConstructor
public class ApiHeaderController {

    private final ApiHeaderService apiHeaderService;

    /**
     * API请求头定义分页查询
     *
     * @param current:      当前页
     * @param size:         分页显示数量
     * @param apiHeaderDto: API请求头定义DTO分页查询对象
     * @return Page<ApiHeader>
     */
    @Operation(summary = "API请求头定义分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "API请求头定义分页查询")
    @PostMapping("/page")
    public Page<ApiHeaderVO> apiHeaderPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                           @RequestBody ApiHeaderDTO apiHeaderDto) {
        return apiHeaderService.page(new Page<>(current, size), apiHeaderDto);
    }


    /**
     * API请求头定义列表查询
     *
     * @param apiHeaderDto: API请求头定义DTO列表查询对象
     * @return List<ApiHeaderVO>
     */
    @Operation(summary = "API请求头定义列表查询", method = "POST")
    @HttpRequestLog(value = "API请求头定义列表查询")
    @PostMapping("/list")
    public List<ApiHeaderVO> apiHeaderList(@RequestBody ApiHeaderDTO apiHeaderDto) {
        return apiHeaderService.list(apiHeaderDto);
    }

    /**
     * API请求头定义详情查询
     *
     * @param id id
     * @return ApiHeaderVO
     */
    @Operation(summary = "API请求头定义详情查询", method = "GET")
    @HttpRequestLog(value = "API请求头定义详情查询")
    @GetMapping("/getById")
    public ApiHeaderVO getApiHeaderById(@RequestParam(value = "id") Long id) {
        return apiHeaderService.getById(id);
    }

    /**
     * API请求头定义新增
     *
     * @param apiHeaderSaveDTO: API请求头定义新增DTO
     * @return boolean
     */
    @Operation(summary = "API请求头定义新增", method = "POST")
    @HttpRequestLog(value = "API请求头定义新增")
    @PostMapping("/save")
    public boolean saveApiHeader(@Validated @RequestBody ApiHeaderSaveDTO apiHeaderSaveDTO) {
        return apiHeaderService.save(apiHeaderSaveDTO);
    }


    /**
     * API请求头定义修改
     *
     * @param apiHeaderUpdateDTO: API请求头定义修改DTO
     * @return boolean
     */
    @Operation(summary = "API请求头定义修改", method = "POST")
    @HttpRequestLog(value = "API请求头定义修改")
    @PostMapping("/update")
    public boolean updateApiHeader(@Validated @RequestBody ApiHeaderUpdateDTO apiHeaderUpdateDTO) {
        return apiHeaderService.updateById(apiHeaderUpdateDTO);
    }


    /**
     * API请求头定义删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "API请求头定义删除", method = "DELETE")
    @HttpRequestLog(value = "API请求头定义删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiHeaderService.deleteById(id);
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
        return apiHeaderService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiHeaderDto API请求头定义导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiHeaderDTO apiHeaderDto, HttpServletResponse response) {
        apiHeaderService.exportData(apiHeaderDto, response);
    }

}
