package org.apollo.data.gateway.interfaces.controller.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiHeaderService;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiHeaderUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiHeaderVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API请求头定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/api-header")
@Api(tags = {"API请求头定义管理"})
@RequiredArgsConstructor
public class ApiHeaderController {

    private final ApiHeaderService apiHeaderService;

    /**
     * API请求头定义分页查询
     *
     * @param current:      当前页
     * @param size:         分页显示数量
     * @param apiHeaderDto: API请求头定义DTO分页查询对象
     * @return Page<ApiHeader>
     */
    @ApiOperation(value = "API请求头定义分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<ApiHeaderVO> apiHeaderPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                           @RequestBody ApiHeaderDTO apiHeaderDto) {
        return apiHeaderService.page(new Page<>(current, size), apiHeaderDto);
    }


    /**
     * API请求头定义列表查询
     *
     * @param apiHeaderDto: API请求头定义DTO列表查询对象
     * @return List<ApiHeaderVO>
     */
    @ApiOperation(value = "API请求头定义列表查询", httpMethod = "POST", response = ApiHeaderVO.class)
    @PostMapping("/list")
    public List<ApiHeaderVO> apiHeaderList(@RequestBody ApiHeaderDTO apiHeaderDto) {
        return apiHeaderService.list(apiHeaderDto);
    }

    /**
     * API请求头定义详情查询
     *
     * @param id id
     * @return ApiHeaderVO
     */
    @ApiOperation(value = "API请求头定义详情查询", httpMethod = "GET", response = ApiHeaderVO.class)
    @GetMapping("/getById")
    public ApiHeaderVO getApiHeaderById(@RequestParam(value = "id") Long id) {
        return apiHeaderService.getById(id);
    }

    /**
     * API请求头定义新增
     *
     * @param apiHeaderSaveDTO: API请求头定义新增DTO
     * @return boolean
     */
    @ApiOperation(value = "API请求头定义新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveApiHeader(@Validated @RequestBody ApiHeaderSaveDTO apiHeaderSaveDTO) {
        return apiHeaderService.save(apiHeaderSaveDTO);
    }


    /**
     * API请求头定义修改
     *
     * @param apiHeaderUpdateDTO: API请求头定义修改DTO
     * @return boolean
     */
    @ApiOperation(value = "API请求头定义修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateApiHeader(@Validated @RequestBody ApiHeaderUpdateDTO apiHeaderUpdateDTO) {
        return apiHeaderService.updateById(apiHeaderUpdateDTO);
    }


    /**
     * API请求头定义删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "API请求头定义删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiHeaderService.deleteById(id);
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
        return apiHeaderService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiHeaderDto API请求头定义导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiHeaderDTO apiHeaderDto, HttpServletResponse response) {
        apiHeaderService.exportData(apiHeaderDto, response);
    }

}
