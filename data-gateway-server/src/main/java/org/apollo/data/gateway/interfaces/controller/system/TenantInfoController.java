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
import org.apollo.data.gateway.application.service.system.TenantInfoService;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantInfoVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 租户信息 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/tenant")
@Tag(name = "租户信息管理")
@RequiredArgsConstructor
public class TenantInfoController {

    private final TenantInfoService tenantInfoService;

    /**
     * 租户信息分页查询
     *
     * @param current:       当前页
     * @param size:          分页显示数量
     * @param tenantInfoDto: 租户信息DTO分页查询对象
     * @return Page<TenantInfo>
     */
    @Operation(summary = "租户信息分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "租户信息分页查询")
    @PostMapping("/page")
    public Page<TenantInfoVO> tenantInfoPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                             @RequestBody TenantInfoDTO tenantInfoDto) {
        return tenantInfoService.page(new Page<>(current, size), tenantInfoDto);
    }


    /**
     * 租户信息列表查询
     *
     * @param tenantInfoDto: 租户信息DTO列表查询对象
     * @return List<TenantInfoVO>
     */
    @Operation(summary = "租户信息列表查询", method = "POST")
    @HttpRequestLog(value = "租户信息列表查询")
    @PostMapping("/list")
    public List<TenantInfoVO> tenantInfoList(@RequestBody TenantInfoDTO tenantInfoDto) {
        return tenantInfoService.list(tenantInfoDto);
    }

    /**
     * 租户信息详情查询
     *
     * @param id id
     * @return TenantInfoVO
     */
    @Operation(summary = "租户信息详情查询", method = "GET")
    @HttpRequestLog(value = "租户信息详情查询")
    @GetMapping("/getById")
    public TenantInfoVO getTenantInfoById(@RequestParam(value = "id") Long id) {
        return tenantInfoService.getById(id);
    }

    @Operation(summary = "根据租户id查询租户信息详情", method = "GET")
    @HttpRequestLog(value = "根据租户id查询租户信息详情")
    @GetMapping("/getByTenantId")
    public TenantInfoVO getByTenantId(@RequestParam(value = "tenantId") String tenantId) {
        return tenantInfoService.getByTenantId(tenantId);
    }

    /**
     * 租户信息新增
     *
     * @param tenantInfoSaveDTO: 租户信息新增DTO
     * @return boolean
     */
    @Operation(summary = "租户信息新增", method = "POST")
    @HttpRequestLog(value = "租户信息新增")
    @PostMapping("/save")
    public boolean saveTenantInfo(@Validated @RequestBody TenantInfoSaveDTO tenantInfoSaveDTO) {
        return tenantInfoService.save(tenantInfoSaveDTO);
    }


    /**
     * 租户信息修改
     *
     * @param tenantInfoUpdateDTO: 租户信息修改DTO
     * @return boolean
     */
    @Operation(summary = "租户信息修改", method = "POST")
    @HttpRequestLog(value = "租户信息修改")
    @PostMapping("/update")
    public boolean updateTenantInfo(@Validated @RequestBody TenantInfoUpdateDTO tenantInfoUpdateDTO) {
        return tenantInfoService.updateById(tenantInfoUpdateDTO);
    }


    /**
     * 租户信息删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "租户信息删除", method = "DELETE")
    @HttpRequestLog(value = "租户信息删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return tenantInfoService.deleteById(id);
    }

}
