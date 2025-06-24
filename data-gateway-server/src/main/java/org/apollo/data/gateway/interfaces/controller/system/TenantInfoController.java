package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.TenantInfoService;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantInfoUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.TenantInfoVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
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
@Response
@RestController
@RequestMapping("/admin/tenant-info")
@Api(tags = {"租户信息管理"})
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
    @ApiOperation(value = "租户信息分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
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
    @ApiOperation(value = "租户信息列表查询", httpMethod = "POST", response = TenantInfoVO.class)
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
    @ApiOperation(value = "租户信息详情查询", httpMethod = "GET", response = TenantInfoVO.class)
    @GetMapping("/getById")
    public TenantInfoVO getTenantInfoById(@RequestParam(value = "id") Long id) {
        return tenantInfoService.getById(id);
    }

    /**
     * 租户信息新增
     *
     * @param tenantInfoSaveDTO: 租户信息新增DTO
     * @return boolean
     */
    @ApiOperation(value = "租户信息新增", httpMethod = "POST", response = Boolean.class)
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
    @ApiOperation(value = "租户信息修改", httpMethod = "POST", response = boolean.class)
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
    @ApiOperation(value = "租户信息删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return tenantInfoService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return tenantInfoService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param tenantInfoDto 租户信息导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody TenantInfoDTO tenantInfoDto, HttpServletResponse response) {
        tenantInfoService.exportData(tenantInfoDto, response);
    }

}
