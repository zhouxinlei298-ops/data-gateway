package org.apollo.data.gateway.interfaces.controller.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiResponseFieldService;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiResponseFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiResponseFieldVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API响应字段定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/api-response-field")
@Api(tags = {"API响应字段定义管理"})
@RequiredArgsConstructor
public class ApiResponseFieldController {

    private final ApiResponseFieldService apiResponseFieldService;

    /**
     * API响应字段定义分页查询
     *
     * @param current:             当前页
     * @param size:                分页显示数量
     * @param apiResponseFieldDto: API响应字段定义DTO分页查询对象
     * @return Page<ApiResponseField>
     */
    @ApiOperation(value = "API响应字段定义分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<ApiResponseFieldVO> apiResponseFieldPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                         @RequestBody ApiResponseFieldDTO apiResponseFieldDto) {
        return apiResponseFieldService.page(new Page<>(current, size), apiResponseFieldDto);
    }


    /**
     * API响应字段定义列表查询
     *
     * @param apiResponseFieldDto: API响应字段定义DTO列表查询对象
     * @return List<ApiResponseFieldVO>
     */
    @ApiOperation(value = "API响应字段定义列表查询", httpMethod = "POST", response = ApiResponseFieldVO.class)
    @PostMapping("/list")
    public List<ApiResponseFieldVO> apiResponseFieldList(@RequestBody ApiResponseFieldDTO apiResponseFieldDto) {
        return apiResponseFieldService.list(apiResponseFieldDto);
    }

    /**
     * API响应字段定义详情查询
     *
     * @param id id
     * @return ApiResponseFieldVO
     */
    @ApiOperation(value = "API响应字段定义详情查询", httpMethod = "GET", response = ApiResponseFieldVO.class)
    @GetMapping("/getById")
    public ApiResponseFieldVO getApiResponseFieldById(@RequestParam(value = "id") Long id) {
        return apiResponseFieldService.getById(id);
    }

    /**
     * API响应字段定义新增
     *
     * @param apiResponseFieldSaveDTO: API响应字段定义新增DTO
     * @return boolean
     */
    @ApiOperation(value = "API响应字段定义新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveApiResponseField(@Validated @RequestBody ApiResponseFieldSaveDTO apiResponseFieldSaveDTO) {
        return apiResponseFieldService.save(apiResponseFieldSaveDTO);
    }


    /**
     * API响应字段定义修改
     *
     * @param apiResponseFieldUpdateDTO: API响应字段定义修改DTO
     * @return boolean
     */
    @ApiOperation(value = "API响应字段定义修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateApiResponseField(@Validated @RequestBody ApiResponseFieldUpdateDTO apiResponseFieldUpdateDTO) {
        return apiResponseFieldService.updateById(apiResponseFieldUpdateDTO);
    }


    /**
     * API响应字段定义删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "API响应字段定义删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiResponseFieldService.deleteById(id);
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
        return apiResponseFieldService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiResponseFieldDto API响应字段定义导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiResponseFieldDTO apiResponseFieldDto, HttpServletResponse response) {
        apiResponseFieldService.exportData(apiResponseFieldDto, response);
    }

}
