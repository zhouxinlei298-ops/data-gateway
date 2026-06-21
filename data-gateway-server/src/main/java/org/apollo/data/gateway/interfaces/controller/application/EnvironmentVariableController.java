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
import org.apollo.data.gateway.application.service.application.EnvironmentVariableService;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.EnvironmentVariableVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 应用环境变量 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/environment-variable")
@Tag(name = "应用环境变量管理")
@RequiredArgsConstructor
public class EnvironmentVariableController {

    private final EnvironmentVariableService environmentVariableService;

    /**
     * 应用环境变量分页查询
     *
     * @param current:                当前页
     * @param size:                   分页显示数量
     * @param environmentVariableDto: 应用环境变量DTO分页查询对象
     * @return Page<EnvironmentVariable>
     */
    @Operation(summary = "应用环境变量分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "应用环境变量分页查询")
    @PostMapping("/page")
    public Page<EnvironmentVariableVO> environmentVariablePage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                               @RequestBody EnvironmentVariableDTO environmentVariableDto) {
        return environmentVariableService.page(new Page<>(current, size), environmentVariableDto);
    }


    /**
     * 应用环境变量列表查询
     *
     * @param environmentVariableDto: 应用环境变量DTO列表查询对象
     * @return List<EnvironmentVariableVO>
     */
    @Operation(summary = "应用环境变量列表查询", method = "POST")
    @HttpRequestLog(value = "应用环境变量列表查询")
    @PostMapping("/list")
    public List<EnvironmentVariableVO> environmentVariableList(@RequestBody EnvironmentVariableDTO environmentVariableDto) {
        return environmentVariableService.list(environmentVariableDto);
    }

    /**
     * 应用环境变量详情查询
     *
     * @param id id
     * @return EnvironmentVariableVO
     */
    @Operation(summary = "应用环境变量详情查询", method = "GET")
    @HttpRequestLog(value = "应用环境变量详情查询")
    @GetMapping("/getById")
    public EnvironmentVariableVO getEnvironmentVariableById(@RequestParam(value = "id") Long id) {
        return environmentVariableService.getById(id);
    }

    /**
     * 应用环境变量新增
     *
     * @param environmentVariableSaveDTO: 应用环境变量新增DTO
     * @return boolean
     */
    @Operation(summary = "应用环境变量新增", method = "POST")
    @HttpRequestLog(value = "应用环境变量新增")
    @PostMapping("/save")
    public boolean saveEnvironmentVariable(@Validated @RequestBody EnvironmentVariableSaveDTO environmentVariableSaveDTO) {
        return environmentVariableService.save(environmentVariableSaveDTO);
    }


    /**
     * 应用环境变量修改
     *
     * @param environmentVariableUpdateDTO: 应用环境变量修改DTO
     * @return boolean
     */
    @Operation(summary = "应用环境变量修改", method = "POST")
    @HttpRequestLog(value = "应用环境变量修改")
    @PostMapping("/update")
    public boolean updateEnvironmentVariable(@Validated @RequestBody EnvironmentVariableUpdateDTO environmentVariableUpdateDTO) {
        return environmentVariableService.updateById(environmentVariableUpdateDTO);
    }


    /**
     * 应用环境变量删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "应用环境变量删除", method = "DELETE")
    @HttpRequestLog(value = "应用环境变量删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return environmentVariableService.deleteById(id);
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
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return environmentVariableService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param environmentVariableDto 应用环境变量导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody EnvironmentVariableDTO environmentVariableDto, HttpServletResponse response) {
        environmentVariableService.exportData(environmentVariableDto, response);
    }

}
