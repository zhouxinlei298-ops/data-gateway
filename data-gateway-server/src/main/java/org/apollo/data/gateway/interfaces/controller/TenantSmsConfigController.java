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
import org.apollo.data.gateway.application.service.system.TenantSmsConfigService;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantSmsConfigVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * 租户短信配置挂载 接口管理
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see org.apollo.data.gateway.domain.model.vo.system.TenantSmsConfigVO
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/tenant-sms-config")
@Tag(name = "租户短信配置挂载管理")
@RequiredArgsConstructor
public class TenantSmsConfigController {

    private final TenantSmsConfigService tenantSmsConfigService;

    /**
     * 分页查询匹配条件的管理记录。
     *
     * @param current 当前页码，从 1 开始
     * @param size 每页记录数
     * @param tenantSmsConfigDto 租户短信挂载条件或变更数据
     * @return 匹配条件的分页查询结果
     */
    @Operation(summary = "租户短信配置挂载分页查询", method = "POST")
    @Parameters({ @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"), })
    @HttpRequestLog(value = "租户短信配置挂载分页查询")
    @PostMapping("/page")
    public Page<TenantSmsConfigVO> tenantSmsConfigPage(@RequestParam(value = "current") Integer current,
            @RequestParam(value = "size") Integer size, @RequestBody TenantSmsConfigDTO tenantSmsConfigDto) {
        return tenantSmsConfigService.page(new Page<>(current, size), tenantSmsConfigDto);
    }

    /**
     * 查询匹配条件的管理记录列表。
     *
     * @param tenantSmsConfigDto 租户短信挂载条件或变更数据
     * @return 匹配条件的记录列表
     */
    @Operation(summary = "租户短信配置挂载列表查询", method = "POST")
    @HttpRequestLog(value = "租户短信配置挂载列表查询")
    @PostMapping("/list")
    public List<TenantSmsConfigVO> tenantSmsConfigList(@RequestBody TenantSmsConfigDTO tenantSmsConfigDto) {
        return tenantSmsConfigService.list(tenantSmsConfigDto);
    }

    /**
     * 按标识查询管理记录详情。
     *
     * @param id 记录标识
     * @return 匹配条件的租户短信挂载
     */
    @Operation(summary = "租户短信配置挂载详情查询", method = "GET")
    @HttpRequestLog(value = "租户短信配置挂载详情查询")
    @GetMapping("/getById")
    public TenantSmsConfigVO getTenantSmsConfigById(@RequestParam(value = "id") Long id) {
        return tenantSmsConfigService.getById(id);
    }

    /**
     * 校验并新增管理记录。
     *
     * @param tenantSmsConfigSaveDTO 租户短信挂载条件或变更数据
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Operation(summary = "租户短信配置挂载新增", method = "POST")
    @HttpRequestLog(value = "租户短信配置挂载新增")
    @PostMapping("/save")
    public boolean saveTenantSmsConfig(@Validated @RequestBody TenantSmsConfigSaveDTO tenantSmsConfigSaveDTO) {
        return tenantSmsConfigService.save(tenantSmsConfigSaveDTO);
    }

    /**
     * 校验并更新管理记录。
     *
     * @param tenantSmsConfigUpdateDTO 租户短信挂载条件或变更数据
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Operation(summary = "租户短信配置挂载修改", method = "POST")
    @HttpRequestLog(value = "租户短信配置挂载修改")
    @PostMapping("/update")
    public boolean updateTenantSmsConfig(@Validated @RequestBody TenantSmsConfigUpdateDTO tenantSmsConfigUpdateDTO) {
        return tenantSmsConfigService.updateById(tenantSmsConfigUpdateDTO);
    }

    /**
     * 删除指定管理记录；引用保护和默认挂载约束由服务层执行。
     *
     * @param id 记录标识
     * @return 操作成功返回 {@code true}，否则返回 {@code false}
     */
    @Operation(summary = "租户短信配置挂载删除", method = "DELETE")
    @HttpRequestLog(value = "租户短信配置挂载删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return tenantSmsConfigService.deleteById(id);
    }

}
