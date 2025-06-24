package org.apollo.data.gateway.interfaces.controller.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiRequestFieldService;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestFieldVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API请求字段定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/api-request-field")
@Api(tags = {"API请求字段定义管理"})
@RequiredArgsConstructor
public class ApiRequestFieldController {

    private final ApiRequestFieldService apiRequestFieldService;

    /**
     * API请求字段定义分页查询
     *
     * @param current:            当前页
     * @param size:               分页显示数量
     * @param apiRequestFieldDto: API请求字段定义DTO分页查询对象
     * @return Page<ApiRequestField>
     */
    @ApiOperation(value = "API请求字段定义分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<ApiRequestFieldVO> apiRequestFieldPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                       @RequestBody ApiRequestFieldDTO apiRequestFieldDto) {
        return apiRequestFieldService.page(new Page<>(current, size), apiRequestFieldDto);
    }


    /**
     * API请求字段定义列表查询
     *
     * @param apiRequestFieldDto: API请求字段定义DTO列表查询对象
     * @return List<ApiRequestFieldVO>
     */
    @ApiOperation(value = "API请求字段定义列表查询", httpMethod = "POST", response = ApiRequestFieldVO.class)
    @PostMapping("/list")
    public List<ApiRequestFieldVO> apiRequestFieldList(@RequestBody ApiRequestFieldDTO apiRequestFieldDto) {
        return apiRequestFieldService.list(apiRequestFieldDto);
    }

    /**
     * API请求字段定义详情查询
     *
     * @param id id
     * @return ApiRequestFieldVO
     */
    @ApiOperation(value = "API请求字段定义详情查询", httpMethod = "GET", response = ApiRequestFieldVO.class)
    @GetMapping("/getById")
    public ApiRequestFieldVO getApiRequestFieldById(@RequestParam(value = "id") Long id) {
        return apiRequestFieldService.getById(id);
    }

    /**
     * API请求字段定义新增
     *
     * @param apiRequestFieldSaveDTO: API请求字段定义新增DTO
     * @return boolean
     */
    @ApiOperation(value = "API请求字段定义新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveApiRequestField(@Validated @RequestBody ApiRequestFieldSaveDTO apiRequestFieldSaveDTO) {
        return apiRequestFieldService.save(apiRequestFieldSaveDTO);
    }


    /**
     * API请求字段定义修改
     *
     * @param apiRequestFieldUpdateDTO: API请求字段定义修改DTO
     * @return boolean
     */
    @ApiOperation(value = "API请求字段定义修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateApiRequestField(@Validated @RequestBody ApiRequestFieldUpdateDTO apiRequestFieldUpdateDTO) {
        return apiRequestFieldService.updateById(apiRequestFieldUpdateDTO);
    }


    /**
     * API请求字段定义删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "API请求字段定义删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiRequestFieldService.deleteById(id);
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
        return apiRequestFieldService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiRequestFieldDto API请求字段定义导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiRequestFieldDTO apiRequestFieldDto, HttpServletResponse response) {
        apiRequestFieldService.exportData(apiRequestFieldDto, response);
    }

}
