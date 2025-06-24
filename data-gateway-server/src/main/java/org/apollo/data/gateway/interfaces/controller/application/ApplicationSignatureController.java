package org.apollo.data.gateway.interfaces.controller.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationSignatureService;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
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
@Response
@RestController
@RequestMapping("/admin/application-signature")
@Api(tags = {"应用签名配置管理"})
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
    @ApiOperation(value = "应用签名配置分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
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
    @ApiOperation(value = "应用签名配置列表查询", httpMethod = "POST", response = ApplicationSignatureVO.class)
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
    @ApiOperation(value = "应用签名配置详情查询", httpMethod = "GET", response = ApplicationSignatureVO.class)
    @GetMapping("/getById")
    public ApplicationSignatureVO getApplicationSignatureById(@RequestParam(value = "id") Long id) {
        return applicationSignatureService.getById(id);
    }

    /**
     * 应用签名配置新增
     *
     * @param applicationSignatureSaveDTO: 应用签名配置新增DTO
     * @return boolean
     */
    @ApiOperation(value = "应用签名配置新增", httpMethod = "POST", response = Boolean.class)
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
    @ApiOperation(value = "应用签名配置修改", httpMethod = "POST", response = boolean.class)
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
    @ApiOperation(value = "应用签名配置删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return applicationSignatureService.deleteById(id);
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
        return applicationSignatureService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param applicationSignatureDto 应用签名配置导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApplicationSignatureDTO applicationSignatureDto, HttpServletResponse response) {
        applicationSignatureService.exportData(applicationSignatureDto, response);
    }

}
