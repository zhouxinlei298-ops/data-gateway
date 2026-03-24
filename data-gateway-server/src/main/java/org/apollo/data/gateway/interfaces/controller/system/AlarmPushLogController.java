package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.model.dto.AlarmPushLogDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushLogDetailVO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushLogVO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushStatisticsVO;
import org.apollo.data.gateway.application.service.openapi.AlarmPushLogService;
import org.phoenix.annotation.response.Response;
import org.springframework.web.bind.annotation.*;

/**
 * 告警推送日志管理控制器
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/alarm-push-log")
@Api(tags = {"告警推送日志管理"})
@RequiredArgsConstructor
public class AlarmPushLogController {

    private final AlarmPushLogService alarmPushLogService;

    @ApiOperation(value = "分页查询（支持关键字搜索）", notes = "传入 keyword 时使用 MongoDB 文本搜索，否则使用普通条件查询", httpMethod = "POST")
    @PostMapping("/page")
    public IPage<AlarmPushLogVO> page(@RequestParam(defaultValue = "1") Integer current,
                                      @RequestParam(defaultValue = "10") Integer size,
                                      @RequestBody AlarmPushLogDTO dto) {
        return alarmPushLogService.page(current, size, dto);
    }

    @ApiOperation(value = "详情查询", httpMethod = "GET")
    @GetMapping("/getById")
    public AlarmPushLogDetailVO getById(@RequestParam(value = "id")  String id) {
        return alarmPushLogService.getDetailById(id);
    }

    @ApiOperation(value = "统计汇总", httpMethod = "POST")
    @PostMapping("/statistics")
    public AlarmPushStatisticsVO getStatistics(@RequestBody AlarmPushLogDTO dto) {
        return alarmPushLogService.getStatistics(dto);
    }
}
