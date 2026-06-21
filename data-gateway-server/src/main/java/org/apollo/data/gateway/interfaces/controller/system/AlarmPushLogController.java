package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.openapi.AlarmPushLogService;
import org.apollo.data.gateway.domain.model.dto.AlarmPushLogDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushLogDetailVO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushLogVO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushStatisticsVO;
import org.springframework.web.bind.annotation.*;

/**
 * 告警推送日志管理控制器
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/alarm-push-log")
@Tag(name = "告警推送日志管理")
@RequiredArgsConstructor
public class AlarmPushLogController {

    private final AlarmPushLogService alarmPushLogService;

    @Operation(summary = "分页查询（支持关键字搜索）", method = "POST")
    @HttpRequestLog(value = "分页查询（支持关键字搜索）")
    @PostMapping("/page")
    public IPage<AlarmPushLogVO> page(@RequestParam(defaultValue = "1") Integer current,
                                      @RequestParam(defaultValue = "10") Integer size,
                                      @RequestBody AlarmPushLogDTO dto) {
        return alarmPushLogService.page(current, size, dto);
    }

    @Operation(summary = "详情查询", method = "GET")
    @HttpRequestLog(value = "详情查询")
    @GetMapping("/getById")
    public AlarmPushLogDetailVO getById(@RequestParam(value = "id") String id) {
        return alarmPushLogService.getDetailById(id);
    }

    @Operation(summary = "统计汇总", method = "POST")
    @HttpRequestLog(value = "统计汇总")
    @PostMapping("/statistics")
    public AlarmPushStatisticsVO getStatistics(@RequestBody AlarmPushLogDTO dto) {
        return alarmPushLogService.getStatistics(dto);
    }
}
