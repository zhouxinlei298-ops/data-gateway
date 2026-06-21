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
import org.apollo.data.gateway.application.service.application.ApplicationSignatureService;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 应用签名配置 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/application-signature")
@Tag(name = "应用签名配置管理")
@RequiredArgsConstructor
public class ApplicationSignatureController {

    private final ApplicationSignatureService applicationSignatureService;

    /**
     * 应用签名配置分页查询
     *
     * @param current:                 当前页
     * @param size:                    分页显示数量
     * @param applicationSignatureDto: 应用签名配置DTO分页查询对象
     * @return Page<ApplicationSignature>
     */
    @Operation(summary = "应用签名配置分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "应用签名配置分页查询")
    @PostMapping("/page")
    public Page<ApplicationSignatureVO> applicationSignaturePage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                                 @RequestBody ApplicationSignatureDTO applicationSignatureDto) {
        return applicationSignatureService.page(new Page<>(current, size), applicationSignatureDto);
    }


    /**
     * 应用签名配置列表查询
     *
     * @param applicationSignatureDto: 应用签名配置DTO列表查询对象
     * @return List<ApplicationSignatureVO>
     */
    @Operation(summary = "应用签名配置列表查询", method = "POST")
    @HttpRequestLog(value = "应用签名配置列表查询")
    @PostMapping("/list")
    public List<ApplicationSignatureVO> applicationSignatureList(@RequestBody ApplicationSignatureDTO applicationSignatureDto) {
        return applicationSignatureService.list(applicationSignatureDto);
    }

    /**
     * 应用签名配置详情查询
     *
     * @param id id
     * @return ApplicationSignatureVO
     */
    @Operation(summary = "应用签名配置详情查询", method = "GET")
    @HttpRequestLog(value = "应用签名配置详情查询")
    @GetMapping("/getById")
    public ApplicationSignatureVO getApplicationSignatureById(@RequestParam(value = "id") Long id) {
        return applicationSignatureService.getById(id);
    }

    @Operation(summary = "应用ID查询应用签名配置", method = "GET")
    @HttpRequestLog(value = "应用ID查询应用签名配置")
    @GetMapping("/getByAppId")
    public ApplicationSignatureVO getApplicationByAppId(@RequestParam(value = "appId") String appId) {
        return applicationSignatureService.getByAppId(appId);
    }

    /**
     * 应用签名配置新增
     *
     * @param applicationSignatureSaveDTO: 应用签名配置新增DTO
     * @return boolean
     */
    @Operation(summary = "应用签名配置新增", method = "POST")
    @HttpRequestLog(value = "应用签名配置新增")
    @PostMapping("/save")
    public boolean saveApplicationSignature(@Validated @RequestBody ApplicationSignatureSaveDTO applicationSignatureSaveDTO) {
        return applicationSignatureService.save(applicationSignatureSaveDTO);
    }


    /**
     * 应用签名配置修改
     *
     * @param applicationSignatureUpdateDTO: 应用签名配置修改DTO
     * @return boolean
     */
    @Operation(summary = "应用签名配置修改", method = "POST")
    @HttpRequestLog(value = "应用签名配置修改")
    @PostMapping("/update")
    public boolean updateApplicationSignature(@Validated @RequestBody ApplicationSignatureUpdateDTO applicationSignatureUpdateDTO) {
        return applicationSignatureService.updateById(applicationSignatureUpdateDTO);
    }


    /**
     * 应用签名配置删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "应用签名配置删除", method = "DELETE")
    @HttpRequestLog(value = "应用签名配置删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return applicationSignatureService.deleteById(id);
    }

}
