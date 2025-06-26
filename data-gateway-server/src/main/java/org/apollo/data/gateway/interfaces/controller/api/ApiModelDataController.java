package org.apollo.data.gateway.interfaces.controller.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiModelDataService;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelDataUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelDataVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API模型数据 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/api-model-data")
@Api(tags = {"API模型数据管理"})
@RequiredArgsConstructor
public class ApiModelDataController {

    private final ApiModelDataService apiModelDataService;

    /**
     * API模型数据分页查询
     *
     * @param current:         当前页
     * @param size:            分页显示数量
     * @param apiModelDataDto: API模型数据DTO分页查询对象
     * @return Page<ApiModelData>
     */
    @ApiOperation(value = "API模型数据分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<ApiModelDataVO> apiModelDataPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                 @RequestBody ApiModelDataDTO apiModelDataDto) {
        return apiModelDataService.page(new Page<>(current, size), apiModelDataDto);
    }


    /**
     * API模型数据列表查询
     *
     * @param apiModelDataDto: API模型数据DTO列表查询对象
     * @return List<ApiModelDataVO>
     */
    @ApiOperation(value = "API模型数据列表查询", httpMethod = "POST", response = ApiModelDataVO.class)
    @PostMapping("/list")
    public List<ApiModelDataVO> apiModelDataList(@RequestBody ApiModelDataDTO apiModelDataDto) {
        return apiModelDataService.list(apiModelDataDto);
    }


    @ApiOperation(value = "API模型数据列表过滤查询", httpMethod = "POST", response = ApiModelDataVO.class)
    @PostMapping("/filterList")
    public List<ApiModelDataVO> apiModelDataFilterList(@RequestBody ApiModelDataDTO apiModelDataDto) {
        return apiModelDataService.apiModelDataFilterList(apiModelDataDto);
    }

    /**
     * API模型数据详情查询
     *
     * @param id id
     * @return ApiModelDataVO
     */
    @ApiOperation(value = "API模型数据详情查询", httpMethod = "GET", response = ApiModelDataVO.class)
    @GetMapping("/getById")
    public ApiModelDataVO getApiModelDataById(@RequestParam(value = "id") Long id) {
        return apiModelDataService.getById(id);
    }

    /**
     * API模型数据新增
     *
     * @param apiModelDataSaveDTO: API模型数据新增DTO
     * @return boolean
     */
    @ApiOperation(value = "API模型数据新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveApiModelData(@Validated @RequestBody ApiModelDataSaveDTO apiModelDataSaveDTO) {
        return apiModelDataService.save(apiModelDataSaveDTO);
    }


    /**
     * API模型数据修改
     *
     * @param apiModelDataUpdateDTO: API模型数据修改DTO
     * @return boolean
     */
    @ApiOperation(value = "API模型数据修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateApiModelData(@Validated @RequestBody ApiModelDataUpdateDTO apiModelDataUpdateDTO) {
        return apiModelDataService.updateById(apiModelDataUpdateDTO);
    }


    /**
     * API模型数据删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "API模型数据删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiModelDataService.deleteById(id);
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
        return apiModelDataService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiModelDataDto API模型数据导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiModelDataDTO apiModelDataDto, HttpServletResponse response) {
        apiModelDataService.exportData(apiModelDataDto, response);
    }

}
