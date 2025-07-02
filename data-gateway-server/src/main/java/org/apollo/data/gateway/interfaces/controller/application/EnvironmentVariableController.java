package org.apollo.data.gateway.interfaces.controller.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.phoenix.annotation.response.Response;

import org.springframework.validation.annotation.Validated;
import io.swagger.annotations.Api;
import org.apollo.data.gateway.domain.model.vo.application.EnvironmentVariableVO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableDTO;

import org.apollo.data.gateway.application.service.application.EnvironmentVariableService;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * API请求头定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/environment-variable")
@Api(tags = {"API请求头定义管理"})
@RequiredArgsConstructor
public class EnvironmentVariableController {

    private final EnvironmentVariableService environmentVariableService;

    /**
     * API请求头定义分页查询
     *
     * @param current: 当前页
     * @param size: 分页显示数量
     * @param environmentVariableDto: API请求头定义DTO分页查询对象
     * @return Page<EnvironmentVariable>
     */
    @ApiOperation(value = "API请求头定义分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
        @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
        @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<EnvironmentVariableVO> environmentVariablePage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody EnvironmentVariableDTO environmentVariableDto) {
        return environmentVariableService.page(new Page<>(current, size), environmentVariableDto);
    }


    /**
     * API请求头定义列表查询
     *
     * @param environmentVariableDto: API请求头定义DTO列表查询对象
     * @return List<EnvironmentVariableVO>
     */
    @ApiOperation(value = "API请求头定义列表查询", httpMethod = "POST", response = EnvironmentVariableVO.class)
    @PostMapping("/list")
    public List<EnvironmentVariableVO> environmentVariableList(@RequestBody EnvironmentVariableDTO environmentVariableDto) {
        return environmentVariableService.list(environmentVariableDto);
    }

    /**
     * API请求头定义详情查询
     *
     * @param id id
     * @return EnvironmentVariableVO
     */
    @ApiOperation(value = "API请求头定义详情查询", httpMethod = "GET", response = EnvironmentVariableVO.class)
    @GetMapping("/getById")
    public EnvironmentVariableVO getEnvironmentVariableById(@RequestParam(value="id") Long id) {
        return environmentVariableService.getById(id);
    }

    /**
     * API请求头定义新增
     *
     * @param environmentVariableSaveDTO: API请求头定义新增DTO
     * @return boolean
     */
    @ApiOperation(value = "API请求头定义新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveEnvironmentVariable(@Validated @RequestBody EnvironmentVariableSaveDTO environmentVariableSaveDTO) {
        return environmentVariableService.save(environmentVariableSaveDTO);
    }


    /**
     * API请求头定义修改
     *
     * @param environmentVariableUpdateDTO: API请求头定义修改DTO
     * @return boolean
     */
    @ApiOperation(value = "API请求头定义修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateEnvironmentVariable(@Validated @RequestBody EnvironmentVariableUpdateDTO environmentVariableUpdateDTO) {
        return environmentVariableService.updateById(environmentVariableUpdateDTO);
    }


    /**
     * API请求头定义删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "API请求头定义删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return environmentVariableService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return environmentVariableService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param environmentVariableDto API请求头定义导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody EnvironmentVariableDTO environmentVariableDto, HttpServletResponse response) {
        environmentVariableService.exportData(environmentVariableDto,response);
    }

}
