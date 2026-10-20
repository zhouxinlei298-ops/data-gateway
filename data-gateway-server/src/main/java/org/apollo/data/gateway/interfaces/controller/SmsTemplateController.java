package org.apollo.data.gateway.interfaces.controller;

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
import org.apollo.data.gateway.application.service.system.SmsTemplateService;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsTemplateVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * 短信模板配置 接口管理
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see org.apollo.data.gateway.domain.model.vo.system.SmsTemplateVO
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/sms-template")
@Tag(name = "短信模板配置管理")
@RequiredArgsConstructor
public class SmsTemplateController {

    private final SmsTemplateService smsTemplateService;

    /**
     * 获取可配置的业务模板枚举选项，不包含厂商模板 ID。
     *
     * @return 枚举名称及业务说明组成的选项列表
     */
    @GetMapping("/business-codes")
    public List<java.util.Map<String, String>> businessCodes() {
        return java.util.Arrays.stream(org.apollo.gateway.common.enums.SmsTemplateEnum.values())
            .map(value -> java.util.Map.of("value", value.name(), "label", value.name() + " - " + value.getDesc()))
            .toList();
    }

    /**
     * 分页查询匹配条件的管理记录。
     *
     * @param current 当前页码，从 1 开始
     * @param size 每页记录数
     * @param smsTemplateDto 短信模板条件或变更数据
     * @return 匹配条件的分页查询结果
     */
    @Operation(summary = "短信模板配置分页查询", method = "POST")
    @Parameters({ @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"), })
    @HttpRequestLog(value = "短信模板配置分页查询")
    @PostMapping("/page")
    public Page<SmsTemplateVO> smsTemplatePage(@RequestParam(value = "current") Integer current,
            @RequestParam(value = "size") Integer size, @RequestBody SmsTemplateDTO smsTemplateDto) {
        return smsTemplateService.page(new Page<>(current, size), smsTemplateDto);
    }

    /**
     * 查询匹配条件的管理记录列表。
     *
     * @param smsTemplateDto 短信模板条件或变更数据
     * @return 匹配条件的记录列表
     */
    @Operation(summary = "短信模板配置列表查询", method = "POST")
    @HttpRequestLog(value = "短信模板配置列表查询")
    @PostMapping("/list")
    public List<SmsTemplateVO> smsTemplateList(@RequestBody SmsTemplateDTO smsTemplateDto) {
        return smsTemplateService.list(smsTemplateDto);
    }

    /**
     * 按标识查询管理记录详情。
     *
     * @param id 记录标识
     * @return 匹配条件的短信模板配置
     */
    @Operation(summary = "短信模板配置详情查询", method = "GET")
    @HttpRequestLog(value = "短信模板配置详情查询")
    @GetMapping("/getById")
    public SmsTemplateVO getSmsTemplateById(@RequestParam(value = "id") Long id) {
        return smsTemplateService.getById(id);
    }

    /**
     * 校验并新增管理记录。
     *
     * @param smsTemplateSaveDTO 短信模板条件或变更数据
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Operation(summary = "短信模板配置新增", method = "POST")
    @HttpRequestLog(value = "短信模板配置新增")
    @PostMapping("/save")
    public boolean saveSmsTemplate(@Validated @RequestBody SmsTemplateSaveDTO smsTemplateSaveDTO) {
        return smsTemplateService.save(smsTemplateSaveDTO);
    }

    /**
     * 校验并更新管理记录。
     *
     * @param smsTemplateUpdateDTO 短信模板条件或变更数据
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Operation(summary = "短信模板配置修改", method = "POST")
    @HttpRequestLog(value = "短信模板配置修改")
    @PostMapping("/update")
    public boolean updateSmsTemplate(@Validated @RequestBody SmsTemplateUpdateDTO smsTemplateUpdateDTO) {
        return smsTemplateService.updateById(smsTemplateUpdateDTO);
    }

    /**
     * 删除指定管理记录；引用保护和默认挂载约束由服务层执行。
     *
     * @param id 记录标识
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Operation(summary = "短信模板配置删除", method = "DELETE")
    @HttpRequestLog(value = "短信模板配置删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return smsTemplateService.deleteById(id);
    }

}
