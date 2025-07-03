package org.apollo.data.gateway.interfaces.controller.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiService;
import org.apollo.data.gateway.domain.model.dto.api.ApiDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * <p>
 * API接口定义 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/api")
@Api(tags = {"API接口定义管理"})
@RequiredArgsConstructor
public class ApiController {

    private final ApiService apiService;

    /**
     * API接口定义分页查询
     *
     * @param current: 当前页
     * @param size:    分页显示数量
     * @param apiDto:  API接口定义DTO分页查询对象
     * @return Page<Api>
     */
    @ApiOperation(value = "API接口定义分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<ApiVO> apiPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                               @RequestBody ApiDTO apiDto) {
        return apiService.page(new Page<>(current, size), apiDto);
    }


    /**
     * API接口定义列表查询
     *
     * @param apiDto: API接口定义DTO列表查询对象
     * @return List<ApiVO>
     */
    @ApiOperation(value = "API接口定义列表查询", httpMethod = "POST", response = ApiVO.class)
    @PostMapping("/list")
    public List<ApiVO> apiList(@RequestBody ApiDTO apiDto) {
        return apiService.list(apiDto);
    }

    /**
     * API接口定义详情查询
     *
     * @param id id
     * @return ApiVO
     */
    @ApiOperation(value = "API接口定义详情查询", httpMethod = "GET", response = ApiVO.class)
    @GetMapping("/getById")
    public ApiVO getApiById(@RequestParam(value = "id") Long id) {
        return apiService.getById(id);
    }

    @ApiOperation(value = "根据应用ID和API模型编码查询API接口定义", httpMethod = "GET", response = ApiVO.class)
    @GetMapping("/getByModelCode")
    public ApiVO getApiByModelCode(@RequestParam(value = "appId") String appId,
                                   @RequestParam(value = "modelCode") String modelCode) {
        return apiService.getApiByModelCode(appId, modelCode);
    }

    /**
     * API接口定义新增
     *
     * @param apiSaveDTO: API接口定义新增DTO
     * @return boolean
     */
    @ApiOperation(value = "API接口定义新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveApi(@Validated @RequestBody ApiSaveDTO apiSaveDTO) {
        return apiService.save(apiSaveDTO);
    }


    /**
     * API接口定义修改
     *
     * @param apiUpdateDTO: API接口定义修改DTO
     * @return boolean
     */
    @ApiOperation(value = "API接口定义修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateApi(@Validated @RequestBody ApiUpdateDTO apiUpdateDTO) {
        return apiService.updateById(apiUpdateDTO);
    }


    /**
     * API接口定义删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "API接口定义删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return apiService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Boolean importData(@RequestParam("file") MultipartFile multipartFile) throws IOException {
        return apiService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param apiDto API接口定义导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ApiDTO apiDto, HttpServletResponse response) {
        apiService.exportData(apiDto, response);
    }

}
