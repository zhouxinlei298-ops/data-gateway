package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.TenantSignatureService;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantSignatureVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 租户签名管理控制器。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/tenant-signature")
@Tag(name = "租户签名管理")
@RequiredArgsConstructor
public class TenantSignatureController {

    private final TenantSignatureService tenantSignatureService;

    @Operation(summary = "租户签名分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "租户签名分页查询")
    @PostMapping("/page")
    public Page<TenantSignatureVO> page(@RequestParam("current") Integer current,
                                        @RequestParam("size") Integer size, @RequestBody TenantSignatureDTO dto) {
        return tenantSignatureService.page(new Page<>(current, size), dto);
    }

    @Operation(summary = "租户签名列表查询", method = "POST")
    @HttpRequestLog(value = "租户签名列表查询")
    @PostMapping("/list")
    public List<TenantSignatureVO> list(@RequestBody TenantSignatureDTO dto) {
        return tenantSignatureService.list(dto);
    }

    @Operation(summary = "租户签名详情查询", method = "GET")
    @HttpRequestLog(value = "租户签名详情查询")
    @GetMapping("/getById")
    public TenantSignatureVO getById(@RequestParam("id") Long id) {
        return tenantSignatureService.getById(id);
    }

    @Operation(summary = "租户签名新增", method = "POST")
    @HttpRequestLog(value = "租户签名新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody TenantSignatureSaveDTO dto) {
        return tenantSignatureService.save(dto);
    }

    @Operation(summary = "租户签名更新", method = "POST")
    @HttpRequestLog(value = "租户签名更新")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody TenantSignatureUpdateDTO dto) {
        return tenantSignatureService.updateById(dto);
    }

    @Operation(summary = "租户签名删除", method = "DELETE")
    @HttpRequestLog(value = "租户签名删除")
    @DeleteMapping("/delete")
    public boolean delete(@RequestParam("id") Long id) {
        return tenantSignatureService.deleteById(id);
    }
}
