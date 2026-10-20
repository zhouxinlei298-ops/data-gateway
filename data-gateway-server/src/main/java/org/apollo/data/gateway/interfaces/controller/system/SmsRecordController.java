package org.apollo.data.gateway.interfaces.controller.system;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.SmsRecordService;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsRecordVO;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 短信消息记录 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 * @see org.apollo.data.gateway.application.service.system.SmsRecordService
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/sms-record")
@Tag(name = "短信消息记录管理")
@RequiredArgsConstructor
public class SmsRecordController {

    private final SmsRecordService smsRecordService;

    /**
     * 短信消息记录分页查询
     *
     * @param current 当前页
     * @param size 分页显示数量
     * @param smsRecordDto 短信消息记录DTO分页查询对象
     * @return 匹配条件的分页查询结果
     */
    @Operation(summary = "短信消息记录分页查询", method = "POST")
    @Parameters({ @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"), })
    @HttpRequestLog(value = "短信消息记录分页查询")
    @PostMapping("/page")
    public Page<SmsRecordVO> smsRecordPage(@RequestParam(value = "current") Integer current,
            @RequestParam(value = "size") Integer size, @RequestBody SmsRecordDTO smsRecordDto) {
        return smsRecordService.page(new Page<>(current, size), smsRecordDto);
    }

    /**
     * 短信消息记录列表查询
     *
     * @param smsRecordDto 短信消息记录DTO列表查询对象
     * @return 匹配条件的记录列表
     */
    @Operation(summary = "短信消息记录列表查询", method = "POST")
    @HttpRequestLog(value = "短信消息记录列表查询")
    @PostMapping("/list")
    public List<SmsRecordVO> smsRecordList(@RequestBody SmsRecordDTO smsRecordDto) {
        return smsRecordService.list(smsRecordDto);
    }

    /**
     * 短信消息记录详情查询
     *
     * @param id 记录标识
     * @return 短信发送记录详情
     */
    @Operation(summary = "短信消息记录详情查询", method = "GET")
    @HttpRequestLog(value = "短信消息记录详情查询")
    @GetMapping("/getById")
    public SmsRecordVO getSmsRecordById(@RequestParam(value = "id") Long id) {
        return smsRecordService.getById(id);
    }

    /**
     * 导出短信发送记录为 UTF-8 CSV
     *
     * @param smsRecordDto 短信消息记录导出DTO
     * @param response 承载 UTF-8 CSV 下载内容的 Servlet 响应
     */
    @Operation(summary = "导出短信发送记录为 UTF-8 CSV", method = "POST")
    @HttpRequestLog(value = "导出短信发送记录为 UTF-8 CSV")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody SmsRecordDTO smsRecordDto, HttpServletResponse response) {
        smsRecordService.exportData(smsRecordDto, response);
    }

}
