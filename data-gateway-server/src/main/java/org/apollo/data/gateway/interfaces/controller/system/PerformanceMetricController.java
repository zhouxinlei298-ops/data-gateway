package org.apollo.data.gateway.interfaces.controller.system;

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
import org.apollo.data.gateway.application.service.system.PerformanceMetricService;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricDTO;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.PerformanceMetricVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * API性能指标表 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/performance-metric")
@Tag(name = "API性能指标表管理")
@RequiredArgsConstructor
public class PerformanceMetricController {

    private final PerformanceMetricService performanceMetricService;

    /**
     * API性能指标表分页查询
     *
     * @param current:              当前页
     * @param size:                 分页显示数量
     * @param performanceMetricDto: API性能指标表DTO分页查询对象
     * @return Page<PerformanceMetric>
     */
    @Operation(summary = "API性能指标表分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "API性能指标表分页查询")
    @PostMapping("/page")
    public Page<PerformanceMetricVO> performanceMetricPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                           @RequestBody PerformanceMetricDTO performanceMetricDto) {
        return performanceMetricService.page(new Page<>(current, size), performanceMetricDto);
    }


    /**
     * API性能指标表列表查询
     *
     * @param performanceMetricDto: API性能指标表DTO列表查询对象
     * @return List<PerformanceMetricVO>
     */
    @Operation(summary = "API性能指标表列表查询", method = "POST")
    @HttpRequestLog(value = "API性能指标表列表查询")
    @PostMapping("/list")
    public List<PerformanceMetricVO> performanceMetricList(@RequestBody PerformanceMetricDTO performanceMetricDto) {
        return performanceMetricService.list(performanceMetricDto);
    }

    /**
     * API性能指标表详情查询
     *
     * @param id id
     * @return PerformanceMetricVO
     */
    @Operation(summary = "API性能指标表详情查询", method = "GET")
    @HttpRequestLog(value = "API性能指标表详情查询")
    @GetMapping("/getById")
    public PerformanceMetricVO getPerformanceMetricById(@RequestParam(value = "id") Long id) {
        return performanceMetricService.getById(id);
    }

    /**
     * API性能指标表新增
     *
     * @param performanceMetricSaveDTO: API性能指标表新增DTO
     * @return boolean
     */
    @Operation(summary = "API性能指标表新增", method = "POST")
    @HttpRequestLog(value = "API性能指标表新增")
    @PostMapping("/save")
    public boolean savePerformanceMetric(@Validated @RequestBody PerformanceMetricSaveDTO performanceMetricSaveDTO) {
        return performanceMetricService.save(performanceMetricSaveDTO);
    }


    /**
     * API性能指标表修改
     *
     * @param performanceMetricUpdateDTO: API性能指标表修改DTO
     * @return boolean
     */
    @Operation(summary = "API性能指标表修改", method = "POST")
    @HttpRequestLog(value = "API性能指标表修改")
    @PostMapping("/update")
    public boolean updatePerformanceMetric(@Validated @RequestBody PerformanceMetricUpdateDTO performanceMetricUpdateDTO) {
        return performanceMetricService.updateById(performanceMetricUpdateDTO);
    }


    /**
     * API性能指标表删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "API性能指标表删除", method = "DELETE")
    @HttpRequestLog(value = "API性能指标表删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return performanceMetricService.deleteById(id);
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
        return performanceMetricService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param performanceMetricDto API性能指标表导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody PerformanceMetricDTO performanceMetricDto, HttpServletResponse response) {
        performanceMetricService.exportData(performanceMetricDto, response);
    }

}
