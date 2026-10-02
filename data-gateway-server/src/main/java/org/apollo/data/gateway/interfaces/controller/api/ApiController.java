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
import org.apollo.data.gateway.application.service.api.ApiService;
import org.apollo.data.gateway.domain.model.dto.api.ApiDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * <p>
 * API接口定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/api")
@Tag(name = "API接口定义管理")
@RequiredArgsConstructor
public class ApiController {

    private final ApiService apiService;

    /**
     * API接口定义分页查询
     *
     * @param current: 当前页
     * @param size:    分页显示数量
     * @param apiDto:  API接口定义DTO分页查询对象
     * @return Page<Api>
     */
    @Operation(summary = "API接口定义分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "API接口定义分页查询")
    @PostMapping("/page")
    public Page<ApiVO> apiPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                               @RequestBody ApiDTO apiDto) {
        return apiService.page(new Page<>(current, size), apiDto);
    }


    /**
     * API接口定义列表查询
     *
     * @param apiDto: API接口定义DTO列表查询对象
     * @return List<ApiVO>
     */
    @Operation(summary = "API接口定义列表查询", method = "POST")
    @HttpRequestLog(value = "API接口定义列表查询")
    @PostMapping("/list")
    public List<ApiVO> apiList(@RequestBody ApiDTO apiDto) {
        return apiService.list(apiDto);
    }

    /**
     * 任务配置 API 候选列表查询
     *
     * @param apiDto API接口定义DTO列表查询对象
     * @return List<ApiVO>
     */
    @Operation(summary = "任务配置API候选列表查询", method = "POST")
    @HttpRequestLog(value = "任务配置API候选列表查询")
    @PostMapping("/filterList")
    public List<ApiVO> apiFilterList(@RequestBody ApiDTO apiDto) {
        return apiService.filterList(apiDto);
    }

    /**
     * API接口定义详情查询
     *
     * @param id id
     * @return ApiVO
     */
    @Operation(summary = "API接口定义详情查询", method = "GET")
    @HttpRequestLog(value = "API接口定义详情查询")
    @GetMapping("/getById")
    public ApiVO getApiById(@RequestParam(value = "id") Long id) {
        return apiService.getById(id);
    }

    @Operation(summary = "根据应用ID和模型编码查询API接口定义", method = "GET")
    @HttpRequestLog(value = "根据应用ID和模型编码查询API接口定义")
    @GetMapping("/getByModelCode")
    public ApiVO getApiByModelCode(@RequestParam(value = "appId") String appId,
                                   @RequestParam(value = "modelCode") String modelCode) {
        return apiService.getApiByModelCode(appId, modelCode);
    }

    /**
     * API接口定义新增
     *
     * @param apiSaveDTO: API接口定义新增DTO
     * @return boolean
     */
    @Operation(summary = "API接口定义新增", method = "POST")
    @HttpRequestLog(value = "API接口定义新增")
    @PostMapping("/save")
    public boolean saveApi(@Validated @RequestBody ApiSaveDTO apiSaveDTO) {
        return apiService.save(apiSaveDTO);
    }


    /**
     * API接口定义修改
     *
     * @param apiUpdateDTO: API接口定义修改DTO
     * @return boolean
     */
    @Operation(summary = "API接口定义修改", method = "POST")
    @HttpRequestLog(value = "API接口定义修改")
    @PostMapping("/update")
    public boolean updateApi(@Validated @RequestBody ApiUpdateDTO apiUpdateDTO) {
        return apiService.updateById(apiUpdateDTO);
    }


    /**
     * API接口定义删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "API接口定义删除", method = "DELETE")
    @HttpRequestLog(value = "API接口定义删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiService.deleteById(id);
    }

    /**
     * JSON API配置导入；未传导入方式时默认按覆盖导入执行。
     *
     * @param multipartFile JSON配置文件
     * @param importMode    导入方式
     * @return Boolean
     */
    @Operation(summary = "API配置JSON导入", method = "POST")
    @HttpRequestLog(value = "API配置JSON导入")
    @PostMapping("/import")
    public Boolean importData(@RequestParam("file") MultipartFile multipartFile,
                              @RequestParam(value = "importMode", required = false)
                              @Parameter(description = "导入方式：FULL_COVER-全量导入；不传默认UPDATE_COVER") String importMode) throws IOException {
        return apiService.importExcel(multipartFile, importMode);
    }

    /**
     * API配置JSON导出
     *
     * @param apiDto API接口定义导出DTO
     */
    @Operation(summary = "API配置JSON导出", method = "POST")
    @HttpRequestLog(value = "API配置JSON导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiDTO apiDto, HttpServletResponse response) {
        apiService.exportData(apiDto, response);
    }

    /**
     * 刷新接口缓存
     *
     * @param apiDto API接口定义查询DTO
     * @return Boolean
     */
    @Operation(summary = "刷新接口缓存", method = "POST")
    @HttpRequestLog(value = "刷新接口缓存")
    @PostMapping("/refreshCache")
    public boolean refreshCache(@RequestBody ApiDTO apiDto) {
        return apiService.refreshCache(apiDto);
    }

}
