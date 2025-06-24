package org.apollo.data.gateway.interfaces.controller.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationCryptoService;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationCryptoUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationCryptoVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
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
@Response
@RestController
@RequestMapping("/admin/application-crypto")
@Api(tags = {"应用加密配置管理"})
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
    @ApiOperation(value = "应用加密配置分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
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
    @ApiOperation(value = "应用加密配置列表查询", httpMethod = "POST", response = ApplicationCryptoVO.class)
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
    @ApiOperation(value = "应用加密配置详情查询", httpMethod = "GET", response = ApplicationCryptoVO.class)
    @GetMapping("/getById")
    public ApplicationCryptoVO getApplicationCryptoById(@RequestParam(value = "id") Long id) {
        return applicationCryptoService.getById(id);
    }

    /**
     * 应用加密配置新增
     *
     * @param applicationCryptoSaveDTO: 应用加密配置新增DTO
     * @return boolean
     */
    @ApiOperation(value = "应用加密配置新增", httpMethod = "POST", response = Boolean.class)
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
    @ApiOperation(value = "应用加密配置修改", httpMethod = "POST", response = boolean.class)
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
    @ApiOperation(value = "应用加密配置删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return applicationCryptoService.deleteById(id);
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
        return applicationCryptoService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param applicationCryptoDto 应用加密配置导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApplicationCryptoDTO applicationCryptoDto, HttpServletResponse response) {
        applicationCryptoService.exportData(applicationCryptoDto, response);
    }

}
