package org.apollo.data.gateway.interfaces.controller.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.task.TransformTaskDailyStatsService;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsSummaryVO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsVO;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
@RequestMapping("/admin/transform-task-daily-stats")
@Tag(name = "数据转换任务每日统计管理")
@RequiredArgsConstructor
public class TransformTaskDailyStatsController {

    private final TransformTaskDailyStatsService transformTaskDailyStatsService;

    @Operation(summary = "数据转换任务每日统计分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "数据转换任务每日统计分页查询")
    @PostMapping("/page")
    public Page<TransformTaskDailyStatsVO> transformTaskDailyStatsPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                                       @RequestBody TransformTaskDailyStatsDTO transformTaskDailyStatsDto) {
        return transformTaskDailyStatsService.page(new Page<>(current, size), transformTaskDailyStatsDto);
    }

    @Operation(summary = "数据转换任务每日统计列表查询", method = "POST")
    @HttpRequestLog(value = "数据转换任务每日统计列表查询")
    @PostMapping("/list")
    public List<TransformTaskDailyStatsVO> transformTaskDailyStatsList(@RequestBody TransformTaskDailyStatsDTO transformTaskDailyStatsDto) {
        return transformTaskDailyStatsService.list(transformTaskDailyStatsDto);
    }

    @Operation(summary = "数据转换任务每日统计详情查询", method = "GET")
    @HttpRequestLog(value = "数据转换任务每日统计详情查询")
    @GetMapping("/getById")
    public TransformTaskDailyStatsVO getTransformTaskDailyStatsById(@RequestParam(value = "id") Long id) {
        return transformTaskDailyStatsService.getById(id);
    }

    @Operation(summary = "任务执行累计统计查询（跨租户汇总）", method = "GET")
    @HttpRequestLog(value = "任务执行累计统计查询")
    @GetMapping("/summary")
    public TransformTaskDailyStatsSummaryVO transformTaskDailyStatsSummary() {
        return transformTaskDailyStatsService.summaryTotals();
    }

}
