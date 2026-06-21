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
import org.apollo.data.gateway.application.service.api.ApiModelDataService;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * API模型数据 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/api-model-data")
@Tag(name = "API模型数据管理")
@RequiredArgsConstructor
public class ApiModelDataController {

    private final ApiModelDataService apiModelDataService;

    /**
     * API模型数据分页查询
     *
     * @param current:         当前页
     * @param size:            分页显示数量
     * @param apiModelDataDto: API模型数据DTO分页查询对象
     * @return Page<ApiModelData>
     */
    @Operation(summary = "API模型数据分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "API模型数据分页查询")
    @PostMapping("/page")
    public Page<ApiModelDataVO> apiModelDataPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                 @RequestBody ApiModelDataDTO apiModelDataDto) {
        return apiModelDataService.page(new Page<>(current, size), apiModelDataDto);
    }


    /**
     * API模型数据列表查询
     *
     * @param apiModelDataDto: API模型数据DTO列表查询对象
     * @return List<ApiModelDataVO>
     */
    @Operation(summary = "API模型数据列表查询", method = "POST")
    @HttpRequestLog(value = "API模型数据列表查询")
    @PostMapping("/list")
    public List<ApiModelDataVO> apiModelDataList(@RequestBody ApiModelDataDTO apiModelDataDto) {
        return apiModelDataService.list(apiModelDataDto);
    }


    @Operation(summary = "API模型数据列表过滤查询", method = "POST")
    @HttpRequestLog(value = "API模型数据列表过滤查询")
    @PostMapping("/filterList")
    public List<ApiModelDataVO> apiModelDataFilterList(@RequestBody ApiModelDataDTO apiModelDataDto) {
        return apiModelDataService.apiModelDataFilterList(apiModelDataDto);
    }

    /**
     * API模型数据详情查询
     *
     * @param id id
     * @return ApiModelDataVO
     */
    @Operation(summary = "API模型数据详情查询", method = "GET")
    @HttpRequestLog(value = "API模型数据详情查询")
    @GetMapping("/getById")
    public ApiModelDataVO getApiModelDataById(@RequestParam(value = "id") Long id) {
        return apiModelDataService.getById(id);
    }

    /**
     * API模型数据新增
     *
     * @param apiModelDataSaveDTO: API模型数据新增DTO
     * @return boolean
     */
    @Operation(summary = "API模型数据新增", method = "POST")
    @HttpRequestLog(value = "API模型数据新增")
    @PostMapping("/save")
    public boolean saveApiModelData(@Validated @RequestBody ApiModelDataSaveDTO apiModelDataSaveDTO) {
        return apiModelDataService.save(apiModelDataSaveDTO);
    }


    /**
     * API模型数据修改
     *
     * @param apiModelDataUpdateDTO: API模型数据修改DTO
     * @return boolean
     */
    @Operation(summary = "API模型数据修改", method = "POST")
    @HttpRequestLog(value = "API模型数据修改")
    @PostMapping("/update")
    public boolean updateApiModelData(@Validated @RequestBody ApiModelDataUpdateDTO apiModelDataUpdateDTO) {
        return apiModelDataService.updateById(apiModelDataUpdateDTO);
    }


    /**
     * API模型数据删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "API模型数据删除", method = "DELETE")
    @HttpRequestLog(value = "API模型数据删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiModelDataService.deleteById(id);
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
        return apiModelDataService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiModelDataDto API模型数据导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiModelDataDTO apiModelDataDto, HttpServletResponse response) {
        apiModelDataService.exportData(apiModelDataDto, response);
    }

}
