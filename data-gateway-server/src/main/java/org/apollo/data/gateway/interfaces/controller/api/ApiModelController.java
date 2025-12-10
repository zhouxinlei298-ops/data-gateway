package org.apollo.data.gateway.interfaces.controller.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiModelService;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelInfoDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelInfoVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * <p>
 * API模型 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/api-model")
@Api(tags = {"API模型管理"})
@RequiredArgsConstructor
public class ApiModelController {

    private final ApiModelService apiModelService;

    /**
     * API模型分页查询
     *
     * @param current:         当前页
     * @param size:            分页显示数量
     * @param apiModelInfoDto: API模型DTO分页查询对象
     * @return Page<ApiModel>
     */
    @ApiOperation(value = "API模型分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<ApiModelInfoVO> apiModelPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                             @RequestBody ApiModelInfoDTO apiModelInfoDto) {
        return apiModelService.page(new Page<>(current, size), apiModelInfoDto);
    }


    /**
     * API模型列表查询
     *
     * @param apiModelInfoDto: API模型DTO列表查询对象
     * @return List<ApiModelVO>
     */
    @ApiOperation(value = "API模型列表查询", httpMethod = "POST", response = ApiModelInfoVO.class)
    @PostMapping("/list")
    public List<ApiModelInfoVO> apiModelList(@RequestBody ApiModelInfoDTO apiModelInfoDto) {
        return apiModelService.list(apiModelInfoDto);
    }

    /**
     * API模型列表查询
     *
     * @param apiModelInfoDto: API模型DTO列表查询对象
     * @return List<ApiModelVO>
     */
    @ApiOperation(value = "API模型列表查询", httpMethod = "POST", response = ApiModelInfoVO.class)
    @PostMapping("/filterList")
    public List<ApiModelInfoVO> apiModelFilterList(@RequestBody ApiModelInfoDTO apiModelInfoDto) {
        return apiModelService.apiModelFilterList(apiModelInfoDto);
    }

    /**
     * API模型详情查询
     *
     * @param id id
     * @return ApiModelVO
     */
    @ApiOperation(value = "API模型详情查询", httpMethod = "GET", response = ApiModelInfoVO.class)
    @GetMapping("/getById")
    public ApiModelInfoVO getApiModelById(@RequestParam(value = "id") Long id) {
        return apiModelService.getById(id);
    }

    /**
     * API模型新增
     *
     * @param apiModelSaveDTO: API模型新增DTO
     * @return boolean
     */
    @ApiOperation(value = "API模型新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveApiModel(@Validated @RequestBody ApiModelSaveDTO apiModelSaveDTO) {
        return apiModelService.save(apiModelSaveDTO);
    }


    /**
     * API模型修改
     *
     * @param apiModelUpdateDTO: API模型修改DTO
     * @return boolean
     */
    @ApiOperation(value = "API模型修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateApiModel(@Validated @RequestBody ApiModelUpdateDTO apiModelUpdateDTO) {
        return apiModelService.updateById(apiModelUpdateDTO);
    }


    /**
     * API模型删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "API模型删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiModelService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) throws IOException {
        return apiModelService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiModelInfoDto API模型导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiModelInfoDTO apiModelInfoDto, HttpServletResponse response) {
        apiModelService.exportData(apiModelInfoDto, response);
    }

}
