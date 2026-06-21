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
import org.apollo.data.gateway.application.service.system.SmsRecordService;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsRecordVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 短信消息记录 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/sms-record")
@Tag(name = "短信消息记录管理")
@RequiredArgsConstructor
public class SmsRecordController {

    private final SmsRecordService smsRecordService;

    /**
     * 短信消息记录分页查询
     *
     * @param current:      当前页
     * @param size:         分页显示数量
     * @param smsRecordDto: 短信消息记录DTO分页查询对象
     * @return Page<SmsRecord>
     */
    @Operation(summary = "短信消息记录分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "短信消息记录分页查询")
    @PostMapping("/page")
    public Page<SmsRecordVO> smsRecordPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                           @RequestBody SmsRecordDTO smsRecordDto) {
        return smsRecordService.page(new Page<>(current, size), smsRecordDto);
    }


    /**
     * 短信消息记录列表查询
     *
     * @param smsRecordDto: 短信消息记录DTO列表查询对象
     * @return List<SmsRecordVO>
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
     * @param id id
     * @return SmsRecordVO
     */
    @Operation(summary = "短信消息记录详情查询", method = "GET")
    @HttpRequestLog(value = "短信消息记录详情查询")
    @GetMapping("/getById")
    public SmsRecordVO getSmsRecordById(@RequestParam(value = "id") Long id) {
        return smsRecordService.getById(id);
    }

    /**
     * 短信消息记录新增
     *
     * @param smsRecordSaveDTO: 短信消息记录新增DTO
     * @return boolean
     */
    @Operation(summary = "短信消息记录新增", method = "POST")
    @HttpRequestLog(value = "短信消息记录新增")
    @PostMapping("/save")
    public boolean saveSmsRecord(@Validated @RequestBody SmsRecordSaveDTO smsRecordSaveDTO) {
        return smsRecordService.save(smsRecordSaveDTO);
    }


    /**
     * 短信消息记录修改
     *
     * @param smsRecordUpdateDTO: 短信消息记录修改DTO
     * @return boolean
     */
    @Operation(summary = "短信消息记录修改", method = "POST")
    @HttpRequestLog(value = "短信消息记录修改")
    @PostMapping("/update")
    public boolean updateSmsRecord(@Validated @RequestBody SmsRecordUpdateDTO smsRecordUpdateDTO) {
        return smsRecordService.updateById(smsRecordUpdateDTO);
    }


    /**
     * 短信消息记录删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "短信消息记录删除", method = "DELETE")
    @HttpRequestLog(value = "短信消息记录删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return smsRecordService.deleteById(id);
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
        return smsRecordService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param smsRecordDto 短信消息记录导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody SmsRecordDTO smsRecordDto, HttpServletResponse response) {
        smsRecordService.exportData(smsRecordDto, response);
    }
}
