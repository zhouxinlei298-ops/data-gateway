package org.apollo.data.gateway.interfaces.controller.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import com.github.sparkzxl.core.util.ArgumentAssert;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationSignatureKeyService;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeyDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeySaveDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureKeyVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 应用签名密钥管理入口。
 * <p>只提供受控的轮换与撤销操作，不提供密钥物理删除或导出。</p>
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/application-signature-key")
@Tag(name = "应用签名密钥管理")
@RequiredArgsConstructor
public class ApplicationSignatureKeyController {

    private final ApplicationSignatureKeyService applicationSignatureKeyService;

    /**
     * 分页查询密钥版本。
     */
    @Operation(summary = "应用签名密钥分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10")
    })
    @HttpRequestLog(value = "应用签名密钥分页查询")
    @PostMapping("/page")
    public Page<ApplicationSignatureKeyVO> applicationSignatureKeyPage(
            @RequestParam(value = "current") Integer current,
            @RequestParam(value = "size") Integer size,
            @RequestBody ApplicationSignatureKeyDTO applicationSignatureKeyDto) {
        return applicationSignatureKeyService.page(new Page<>(current, size), applicationSignatureKeyDto);
    }

    /**
     * 查询指定应用的密钥版本。
     */
    @Operation(summary = "应用签名密钥列表查询", method = "POST")
    @HttpRequestLog(value = "应用签名密钥列表查询")
    @PostMapping("/list")
    public List<ApplicationSignatureKeyVO> applicationSignatureKeyList(
            @RequestBody ApplicationSignatureKeyDTO applicationSignatureKeyDto) {
        return applicationSignatureKeyService.list(applicationSignatureKeyDto);
    }

    /**
     * 查询密钥版本详情。
     */
    @Operation(summary = "应用签名密钥详情查询", method = "GET")
    @HttpRequestLog(value = "应用签名密钥详情查询")
    @GetMapping("/getById")
    public ApplicationSignatureKeyVO getApplicationSignatureKeyById(@RequestParam(value = "id") Long id) {
        return applicationSignatureKeyService.getById(id);
    }

    /**
     * 新增密钥版本并切换当前密钥。
     */
    @Operation(summary = "应用签名密钥轮换", method = "POST")
    @HttpRequestLog(value = "应用签名密钥轮换")
    @PostMapping("/rotate")
    public boolean rotateApplicationSignatureKey(
            @Validated @RequestBody ApplicationSignatureKeySaveDTO applicationSignatureKeySaveDTO) {
        return applicationSignatureKeyService.rotate(applicationSignatureKeySaveDTO);
    }

    /**
     * 撤销指定密钥版本。
     */
    @Operation(summary = "应用签名密钥撤销", method = "POST")
    @HttpRequestLog(value = "应用签名密钥撤销")
    @PostMapping("/revoke")
    public boolean revokeApplicationSignatureKey(@RequestParam(value = "id") Long id) {
        ArgumentAssert.notNull(id, "密钥ID不能为空");
        return applicationSignatureKeyService.revoke(id);
    }
}
