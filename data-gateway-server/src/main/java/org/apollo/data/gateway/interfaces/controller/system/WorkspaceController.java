package org.apollo.data.gateway.interfaces.controller.system;


import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.WorkspaceService;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceTransformTaskStatsVO;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * description:  工作台管理
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-03-09 09:46:45
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/workspace")
@Tag(name = "工作台管理")
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    @Operation(summary = "工作台统计查询", method = "GET")
    @HttpRequestLog(value = "工作台统计查询")
    @GetMapping("/count")
    public WorkspaceVO getCount() {
        return workspaceService.getCount();
    }

    @Operation(summary = "工作台月度数据转换任务统计查询", method = "GET")
    @HttpRequestLog(value = "工作台月度数据转换任务统计查询")
    @GetMapping("/transform-task/month-stats")
    public WorkspaceTransformTaskStatsVO getTransformTaskMonthStats(
            @Parameter(description = "统计月份，格式 yyyy-MM，默认当月") @RequestParam(required = false) String month) {
        return workspaceService.getTransformTaskMonthStats(month);
    }

}
