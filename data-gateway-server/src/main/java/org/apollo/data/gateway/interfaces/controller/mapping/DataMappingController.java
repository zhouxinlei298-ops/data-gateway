package org.apollo.data.gateway.interfaces.controller.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.DataMappingService;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.DataMappingVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 数据映射规则 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/data-mapping")
@Api(tags = {"数据映射规则管理"})
@RequiredArgsConstructor
public class DataMappingController {

    private final DataMappingService dataMappingService;

    /**
     * 数据映射规则分页查询
     *
     * @param current:        当前页
     * @param size:           分页显示数量
     * @param dataMappingDto: 数据映射规则DTO分页查询对象
     * @return Page<DataMapping>
     */
    @ApiOperation(value = "数据映射规则分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<DataMappingVO> dataMappingPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                               @RequestBody DataMappingDTO dataMappingDto) {
        return dataMappingService.page(new Page<>(current, size), dataMappingDto);
    }


    /**
     * 数据映射规则列表查询
     *
     * @param dataMappingDto: 数据映射规则DTO列表查询对象
     * @return List<DataMappingVO>
     */
    @ApiOperation(value = "数据映射规则列表查询", httpMethod = "POST", response = DataMappingVO.class)
    @PostMapping("/list")
    public List<DataMappingVO> dataMappingList(@RequestBody DataMappingDTO dataMappingDto) {
        return dataMappingService.list(dataMappingDto);
    }

    /**
     * 数据映射规则详情查询
     *
     * @param id id
     * @return DataMappingVO
     */
    @ApiOperation(value = "数据映射规则详情查询", httpMethod = "GET", response = DataMappingVO.class)
    @GetMapping("/getById")
    public DataMappingVO getDataMappingById(@RequestParam(value = "id") Long id) {
        return dataMappingService.getById(id);
    }

    /**
     * 数据映射规则新增
     *
     * @param dataMappingSaveDTO: 数据映射规则新增DTO
     * @return boolean
     */
    @ApiOperation(value = "数据映射规则新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveDataMapping(@Validated @RequestBody DataMappingSaveDTO dataMappingSaveDTO) {
        return dataMappingService.save(dataMappingSaveDTO);
    }


    /**
     * 数据映射规则修改
     *
     * @param dataMappingUpdateDTO: 数据映射规则修改DTO
     * @return boolean
     */
    @ApiOperation(value = "数据映射规则修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateDataMapping(@Validated @RequestBody DataMappingUpdateDTO dataMappingUpdateDTO) {
        return dataMappingService.updateById(dataMappingUpdateDTO);
    }


    /**
     * 数据映射规则删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "数据映射规则删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return dataMappingService.deleteById(id);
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
        return dataMappingService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param dataMappingDto 数据映射规则导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody DataMappingDTO dataMappingDto, HttpServletResponse response) {
        dataMappingService.exportData(dataMappingDto, response);
    }

}
