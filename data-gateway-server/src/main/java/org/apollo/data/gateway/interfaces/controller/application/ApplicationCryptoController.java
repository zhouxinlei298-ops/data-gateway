package org.apollo.data.gateway.interfaces.controller.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationCryptoService;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationCryptoVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 应用加密配置 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/application-crypto")
@Tag(name = "应用加密配置管理")
@RequiredArgsConstructor
public class ApplicationCryptoController {

    private final ApplicationCryptoService applicationCryptoService;

    /**
     * 应用加密配置分页查询
     *
     * @param current:              当前页
     * @param size:                 分页显示数量
     * @param applicationCryptoDto: 应用加密配置DTO分页查询对象
     * @return Page<ApplicationCrypto>
     */
    @Operation(summary = "应用加密配置分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "应用加密配置分页查询")
    @PostMapping("/page")
    public Page<ApplicationCryptoVO> applicationCryptoPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                           @RequestBody ApplicationCryptoDTO applicationCryptoDto) {
        return applicationCryptoService.page(new Page<>(current, size), applicationCryptoDto);
    }


    /**
     * 应用加密配置列表查询
     *
     * @param applicationCryptoDto: 应用加密配置DTO列表查询对象
     * @return List<ApplicationCryptoVO>
     */
    @Operation(summary = "应用加密配置列表查询", method = "POST")
    @HttpRequestLog(value = "应用加密配置列表查询")
    @PostMapping("/list")
    public List<ApplicationCryptoVO> applicationCryptoList(@RequestBody ApplicationCryptoDTO applicationCryptoDto) {
        return applicationCryptoService.list(applicationCryptoDto);
    }

    /**
     * 应用加密配置详情查询
     *
     * @param id id
     * @return ApplicationCryptoVO
     */
    @Operation(summary = "应用加密配置详情查询", method = "GET")
    @HttpRequestLog(value = "应用加密配置详情查询")
    @GetMapping("/getById")
    public ApplicationCryptoVO getApplicationCryptoById(@RequestParam(value = "id") Long id) {
        return applicationCryptoService.getById(id);
    }

    @Operation(summary = "应用ID查询应用加密配置", method = "GET")
    @HttpRequestLog(value = "应用ID查询应用加密配置")
    @GetMapping("/getByAppId")
    public ApplicationCryptoVO getApplicationByAppId(@RequestParam(value = "appId") String appId) {
        return applicationCryptoService.getByAppId(appId);
    }

    /**
     * 应用加密配置新增
     *
     * @param applicationCryptoSaveDTO: 应用加密配置新增DTO
     * @return boolean
     */
    @Operation(summary = "应用加密配置新增", method = "POST")
    @HttpRequestLog(value = "应用加密配置新增")
    @PostMapping("/save")
    public boolean saveApplicationCrypto(@Validated @RequestBody ApplicationCryptoSaveDTO applicationCryptoSaveDTO) {
        return applicationCryptoService.save(applicationCryptoSaveDTO);
    }


    /**
     * 应用加密配置修改
     *
     * @param applicationCryptoUpdateDTO: 应用加密配置修改DTO
     * @return boolean
     */
    @Operation(summary = "应用加密配置修改", method = "POST")
    @HttpRequestLog(value = "应用加密配置修改")
    @PostMapping("/update")
    public boolean updateApplicationCrypto(@Validated @RequestBody ApplicationCryptoUpdateDTO applicationCryptoUpdateDTO) {
        return applicationCryptoService.updateById(applicationCryptoUpdateDTO);
    }


    /**
     * 应用加密配置删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "应用加密配置删除", method = "DELETE")
    @HttpRequestLog(value = "应用加密配置删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return applicationCryptoService.deleteById(id);
    }

}
