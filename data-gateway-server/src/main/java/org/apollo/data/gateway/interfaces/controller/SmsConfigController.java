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
import org.apollo.data.gateway.application.service.system.SmsConfigService;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsConfigVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * 短信配置 接口管理
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see org.apollo.data.gateway.domain.model.vo.system.SmsConfigVO
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/sms-config")
@Tag(name = "短信配置管理")
@RequiredArgsConstructor
public class SmsConfigController {

    private final SmsConfigService smsConfigService;

    /**
     * 分页查询匹配条件的管理记录。
     *
     * @param current 当前页码，从 1 开始
     * @param size 每页记录数
     * @param smsConfigDto 短信配置条件或变更数据
     * @return 匹配条件的分页查询结果
     */
    @Operation(summary = "短信配置分页查询", method = "POST")
    @Parameters({ @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"), })
    @HttpRequestLog(value = "短信配置分页查询")
    @PostMapping("/page")
    public Page<SmsConfigVO> smsConfigPage(@RequestParam(value = "current") Integer current,
            @RequestParam(value = "size") Integer size, @RequestBody SmsConfigDTO smsConfigDto) {
        return smsConfigService.page(new Page<>(current, size), smsConfigDto);
    }

    /**
     * 查询匹配条件的管理记录列表。
     *
     * @param smsConfigDto 短信配置条件或变更数据
     * @return 匹配条件的记录列表
     */
    @Operation(summary = "短信配置列表查询", method = "POST")
    @HttpRequestLog(value = "短信配置列表查询")
    @PostMapping("/list")
    public List<SmsConfigVO> smsConfigList(@RequestBody SmsConfigDTO smsConfigDto) {
        return smsConfigService.list(smsConfigDto);
    }

    /**
     * 按标识查询管理记录详情。
     *
     * @param id 记录标识
     * @return 短信配置详情，不包含明文 Secret
     */
    @Operation(summary = "短信配置详情查询", method = "GET")
    @HttpRequestLog(value = "短信配置详情查询")
    @GetMapping("/getById")
    public SmsConfigVO getSmsConfigById(@RequestParam(value = "id") Long id) {
        return smsConfigService.getById(id);
    }

    /**
     * 校验并新增管理记录。
     *
     * @param smsConfigSaveDTO 短信配置条件或变更数据
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Operation(summary = "短信配置新增", method = "POST")
    @PostMapping("/save")
    public boolean saveSmsConfig(@Validated @RequestBody SmsConfigSaveDTO smsConfigSaveDTO) {
        return smsConfigService.save(smsConfigSaveDTO);
    }

    /**
     * 校验并更新管理记录。
     *
     * @param smsConfigUpdateDTO 短信配置条件或变更数据
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Operation(summary = "短信配置修改", method = "POST")
    @PostMapping("/update")
    public boolean updateSmsConfig(@Validated @RequestBody SmsConfigUpdateDTO smsConfigUpdateDTO) {
        return smsConfigService.updateById(smsConfigUpdateDTO);
    }

    /**
     * 删除指定管理记录；引用保护和默认挂载约束由服务层执行。
     *
     * @param id 记录标识
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Operation(summary = "短信配置删除", method = "DELETE")
    @HttpRequestLog(value = "短信配置删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return smsConfigService.deleteById(id);
    }

}
