package org.apollo.data.gateway.interfaces.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.github.sparkzxl.web.annotation.ResponseResult;
import org.springframework.validation.annotation.Validated;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsVO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsDTO;

import org.apollo.data.gateway.application.service.task.TransformTaskDailyStatsService;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpServletResponse;

/**
 * <p>
 * 数据转换任务每日统计 接口管理
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-04-19 10:53:57
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/transform-task-daily-stats")
@Tag(name = "数据转换任务每日统计管理")
@RequiredArgsConstructor
public class TransformTaskDailyStatsController {

    private final TransformTaskDailyStatsService transformTaskDailyStatsService;

    @Operation(summary = "数据转换任务每日统计分页查询", method="POST")
    @Parameters({
        @Parameter(name = "current", description = "当前页", example = "1"),
        @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "数据转换任务每日统计分页查询")
    @PostMapping("/page")
    public Page<TransformTaskDailyStatsVO> transformTaskDailyStatsPage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody TransformTaskDailyStatsDTO transformTaskDailyStatsDto) {
        return transformTaskDailyStatsService.page(new Page<>(current, size), transformTaskDailyStatsDto);
    }

    @Operation(summary = "数据转换任务每日统计列表查询", method="POST")
    @HttpRequestLog(value = "数据转换任务每日统计列表查询")
    @PostMapping("/list")
    public List<TransformTaskDailyStatsVO> transformTaskDailyStatsList(@RequestBody TransformTaskDailyStatsDTO transformTaskDailyStatsDto) {
        return transformTaskDailyStatsService.list(transformTaskDailyStatsDto);
    }

    @Operation(summary = "数据转换任务每日统计详情查询", method="GET")
    @HttpRequestLog(value = "数据转换任务每日统计详情查询")
    @GetMapping("/getById")
    public TransformTaskDailyStatsVO getTransformTaskDailyStatsById(@RequestParam(value="id") Long id) {
        return transformTaskDailyStatsService.getById(id);
    }

    @Operation(summary = "数据转换任务每日统计新增", method="POST")
    @HttpRequestLog(value = "数据转换任务每日统计新增")
    @PostMapping("/save")
    public boolean saveTransformTaskDailyStats(@Validated @RequestBody TransformTaskDailyStatsSaveDTO transformTaskDailyStatsSaveDTO) {
        return transformTaskDailyStatsService.save(transformTaskDailyStatsSaveDTO);
    }


    @Operation(summary = "数据转换任务每日统计修改", method="POST")
    @HttpRequestLog(value = "数据转换任务每日统计修改")
    @PostMapping("/update")
    public boolean updateTransformTaskDailyStats(@Validated @RequestBody TransformTaskDailyStatsUpdateDTO transformTaskDailyStatsUpdateDTO) {
        return transformTaskDailyStatsService.updateById(transformTaskDailyStatsUpdateDTO);
    }

    @Operation(summary = "数据转换任务每日统计删除", method="DELETE")
    @HttpRequestLog(value = "数据转换任务每日统计删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return transformTaskDailyStatsService.deleteById(id);
    }

    @Operation(summary = "数据转换任务每日统计Excel导入", method="POST")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return transformTaskDailyStatsService.importExcel(multipartFile);
    }

    @Operation(summary = "数据转换任务每日统计Excel导出", method="POST")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody TransformTaskDailyStatsDTO transformTaskDailyStatsDto, HttpServletResponse response) {
        transformTaskDailyStatsService.exportData(transformTaskDailyStatsDto,response);
    }

}
