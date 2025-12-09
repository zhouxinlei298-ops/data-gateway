package org.apollo.data.gateway.interfaces.controller.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationService;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationVO;
import org.phoenix.annotation.response.Response;
import org.phoenix.log.annotation.HttpRequestLog;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * <p>
 * 应用信息 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/application")
@Api(tags = {"应用信息管理"})
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    /**
     * 应用信息分页查询
     *
     * @param current:        当前页
     * @param size:           分页显示数量
     * @param applicationDto: 应用信息DTO分页查询对象
     * @return Page<Application>
     */
    @ApiOperation(value = "应用信息分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<ApplicationVO> applicationPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                               @RequestBody ApplicationDTO applicationDto) {
        return applicationService.page(new Page<>(current, size), applicationDto);
    }


    /**
     * 应用信息列表查询
     *
     * @param applicationDto: 应用信息DTO列表查询对象
     * @return List<ApplicationVO>
     */
    @ApiOperation(value = "应用信息列表查询", httpMethod = "POST", response = ApplicationVO.class)
    @PostMapping("/list")
    public List<ApplicationVO> applicationList(@RequestBody ApplicationDTO applicationDto) {
        return applicationService.list(applicationDto);
    }

    /**
     * 应用信息详情查询
     *
     * @param id id
     * @return ApplicationVO
     */
    @ApiOperation(value = "应用信息详情查询", httpMethod = "GET", response = ApplicationVO.class)
    @GetMapping("/getById")
    public ApplicationVO getApplicationById(@RequestParam(value = "id") Long id) {
        return applicationService.getById(id);
    }

    @ApiOperation(value = "应用ID查询应用详情", httpMethod = "GET", response = ApplicationVO.class)
    @HttpRequestLog(value = "应用ID查询应用详情")
    @GetMapping("/getByAppId")
    public ApplicationVO getApplicationByAppId(@RequestParam(value = "appId") String appId) {
        return applicationService.getByAppId(appId);
    }

    /**
     * 应用信息新增
     *
     * @param applicationSaveDTO: 应用信息新增DTO
     * @return boolean
     */
    @ApiOperation(value = "应用信息新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveApplication(@Validated @RequestBody ApplicationSaveDTO applicationSaveDTO) {
        return applicationService.save(applicationSaveDTO);
    }


    /**
     * 应用信息修改
     *
     * @param applicationUpdateDto: 应用信息修改DTO
     * @return boolean
     */
    @ApiOperation(value = "应用信息修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateApplication(@Validated @RequestBody ApplicationUpdateDTO applicationUpdateDto) {
        return applicationService.updateById(applicationUpdateDto);
    }


    /**
     * 应用信息删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "应用信息删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return applicationService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile,
                              @RequestParam(value = "generateAppId", required = false) Boolean generateAppId) throws IOException {
        return applicationService.importExcel(multipartFile, generateAppId);
    }

    /**
     * Excel导出
     *
     * @param applicationDto 应用信息导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApplicationDTO applicationDto, HttpServletResponse response) {
        applicationService.exportData(applicationDto, response);
    }

}
