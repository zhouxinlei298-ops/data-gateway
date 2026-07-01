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
import org.apollo.data.gateway.application.service.api.ApiModelService;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelInfoDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelInfoVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * <p>
 * API模型 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/api-model")
@Tag(name = "API模型管理")
@RequiredArgsConstructor
public class ApiModelController {

    private final ApiModelService apiModelService;

    /**
     * API模型分页查询
     *
     * @param current:         当前页
     * @param size:            分页显示数量
     * @param apiModelInfoDto: API模型DTO分页查询对象
     * @return Page<ApiModel>
     */
    @Operation(summary = "API模型分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "API模型分页查询")
    @PostMapping("/page")
    public Page<ApiModelInfoVO> apiModelPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                             @RequestBody ApiModelInfoDTO apiModelInfoDto) {
        return apiModelService.page(new Page<>(current, size), apiModelInfoDto);
    }


    /**
     * API模型列表查询
     *
     * @param apiModelInfoDto: API模型DTO列表查询对象
     * @return List<ApiModelVO>
     */
    @Operation(summary = "API模型列表查询", method = "POST")
    @HttpRequestLog(value = "API模型列表查询")
    @PostMapping("/list")
    public List<ApiModelInfoVO> apiModelList(@RequestBody ApiModelInfoDTO apiModelInfoDto) {
        return apiModelService.list(apiModelInfoDto);
    }

    /**
     * API模型列表查询
     *
     * @param apiModelInfoDto: API模型DTO列表查询对象
     * @return List<ApiModelVO>
     */
    @Operation(summary = "API模型列表查询", method = "POST")
    @HttpRequestLog(value = "API模型列表查询")
    @PostMapping("/filterList")
    public List<ApiModelInfoVO> apiModelFilterList(@RequestBody ApiModelInfoDTO apiModelInfoDto) {
        return apiModelService.apiModelFilterList(apiModelInfoDto);
    }

    /**
     * API模型详情查询
     *
     * @param id id
     * @return ApiModelVO
     */
    @Operation(summary = "API模型详情查询", method = "GET")
    @HttpRequestLog(value = "API模型详情查询")
    @GetMapping("/getById")
    public ApiModelInfoVO getApiModelById(@RequestParam(value = "id") Long id) {
        return apiModelService.getById(id);
    }

    /**
     * API模型新增
     *
     * @param apiModelSaveDTO: API模型新增DTO
     * @return boolean
     */
    @Operation(summary = "API模型新增", method = "POST")
    @HttpRequestLog(value = "API模型新增")
    @PostMapping("/save")
    public boolean saveApiModel(@Validated @RequestBody ApiModelSaveDTO apiModelSaveDTO) {
        return apiModelService.save(apiModelSaveDTO);
    }


    /**
     * API模型修改
     *
     * @param apiModelUpdateDTO: API模型修改DTO
     * @return boolean
     */
    @Operation(summary = "API模型修改", method = "POST")
    @HttpRequestLog(value = "API模型修改")
    @PostMapping("/update")
    public boolean updateApiModel(@Validated @RequestBody ApiModelUpdateDTO apiModelUpdateDTO) {
        return apiModelService.updateById(apiModelUpdateDTO);
    }


    /**
     * API模型删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "API模型删除", method = "DELETE")
    @HttpRequestLog(value = "API模型删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiModelService.deleteById(id);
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
    public Integer importData(@RequestParam("file") MultipartFile multipartFile,
                              @RequestParam(value = "importMode", required = false) String importMode) throws IOException {
        return apiModelService.importExcel(multipartFile, importMode);
    }

    /**
     * Excel导出
     *
     * @param apiModelInfoDto API模型导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiModelInfoDTO apiModelInfoDto, HttpServletResponse response) {
        apiModelService.exportData(apiModelInfoDto, response);
    }

    /**
     * 刷新模型缓存
     *
     * @param apiModelInfoDto API模型查询DTO
     * @return Boolean
     */
    @Operation(summary = "刷新模型缓存", method = "POST")
    @HttpRequestLog(value = "刷新模型缓存")
    @PostMapping("/refreshCache")
    public boolean refreshCache(@RequestBody ApiModelInfoDTO apiModelInfoDto) {
        return apiModelService.refreshCache(apiModelInfoDto);
    }

}
