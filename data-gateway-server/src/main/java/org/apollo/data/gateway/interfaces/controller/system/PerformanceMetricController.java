package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.PerformanceMetricService;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricDTO;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.PerformanceMetricVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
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
@Response
@RestController
@RequestMapping("/admin/performance-metric")
@Api(tags = {"API性能指标表管理"})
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
    @ApiOperation(value = "API性能指标表分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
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
    @ApiOperation(value = "API性能指标表列表查询", httpMethod = "POST", response = PerformanceMetricVO.class)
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
    @ApiOperation(value = "API性能指标表详情查询", httpMethod = "GET", response = PerformanceMetricVO.class)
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
    @ApiOperation(value = "API性能指标表新增", httpMethod = "POST", response = Boolean.class)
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
    @ApiOperation(value = "API性能指标表修改", httpMethod = "POST", response = boolean.class)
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
    @ApiOperation(value = "API性能指标表删除", httpMethod = "DELETE", response = boolean.class)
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
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return performanceMetricService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param performanceMetricDto API性能指标表导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody PerformanceMetricDTO performanceMetricDto, HttpServletResponse response) {
        performanceMetricService.exportData(performanceMetricDto, response);
    }

}
