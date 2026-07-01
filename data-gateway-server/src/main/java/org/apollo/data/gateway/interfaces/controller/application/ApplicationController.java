package org.apollo.data.gateway.interfaces.controller.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.ApplicationService;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
@ResponseResult
@RestController
@RequestMapping("/admin/application")
@Tag(name = "应用信息管理")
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
    @Operation(summary = "应用信息分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "应用信息分页查询")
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
    @Operation(summary = "应用信息列表查询", method = "POST")
    @HttpRequestLog(value = "应用信息列表查询")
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
    @Operation(summary = "应用信息详情查询", method = "GET")
    @HttpRequestLog(value = "应用信息详情查询")
    @GetMapping("/getById")
    public ApplicationVO getApplicationById(@RequestParam(value = "id") Long id) {
        return applicationService.getById(id);
    }

    @Operation(summary = "应用ID查询应用详情", method = "GET")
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
    @Operation(summary = "应用信息新增", method = "POST")
    @HttpRequestLog(value = "应用信息新增")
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
    @Operation(summary = "应用信息修改", method = "POST")
    @HttpRequestLog(value = "应用信息修改")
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
    @Operation(summary = "应用信息删除", method = "DELETE")
    @HttpRequestLog(value = "应用信息删除")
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
    @Operation(summary = "Excel导入", method = "POST")
    @HttpRequestLog(value = "Excel导入")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile,
                              @RequestParam(value = "importMode", required = false) String importMode,
                              @RequestParam(value = "generateAppId", required = false) Boolean generateAppId) throws IOException {
        return applicationService.importExcel(multipartFile, importMode, generateAppId);
    }

    /**
     * Excel导出
     *
     * @param applicationDto 应用信息导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApplicationDTO applicationDto, HttpServletResponse response) {
        applicationService.exportData(applicationDto, response);
    }

    /**
     * 刷新应用缓存
     *
     * @param applicationDto 应用信息查询DTO
     * @return Boolean
     */
    @Operation(summary = "刷新应用缓存", method = "POST")
    @HttpRequestLog(value = "刷新应用缓存")
    @PostMapping("/refreshCache")
    public boolean refreshCache(@RequestBody ApplicationDTO applicationDto) {
        return applicationService.refreshCache(applicationDto);
    }

}
