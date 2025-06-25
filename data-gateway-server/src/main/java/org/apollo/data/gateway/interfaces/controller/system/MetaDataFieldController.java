package org.apollo.data.gateway.interfaces.controller.system;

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
import org.apollo.data.gateway.domain.model.vo.system.MetaDataFieldVO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataFieldDTO;

import org.apollo.data.gateway.application.service.system.MetaDataFieldService;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 元数据字段 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
@Slf4j
@Response
@RestController
@RequestMapping("/meta-data-field")
@Api(tags = {"元数据字段管理"})
@RequiredArgsConstructor
public class MetaDataFieldController {

    private final MetaDataFieldService metaDataFieldService;

    /**
     * 元数据字段分页查询
     *
     * @param current: 当前页
     * @param size: 分页显示数量
     * @param metaDataFieldDto: 元数据字段DTO分页查询对象
     * @return Page<MetaDataField>
     */
    @ApiOperation(value = "元数据字段分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
        @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
        @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<MetaDataFieldVO> metaDataFieldPage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody MetaDataFieldDTO metaDataFieldDto) {
        return metaDataFieldService.page(new Page<>(current, size), metaDataFieldDto);
    }


    /**
     * 元数据字段列表查询
     *
     * @param metaDataFieldDto: 元数据字段DTO列表查询对象
     * @return List<MetaDataFieldVO>
     */
    @ApiOperation(value = "元数据字段列表查询", httpMethod = "POST", response = MetaDataFieldVO.class)
    @PostMapping("/list")
    public List<MetaDataFieldVO> metaDataFieldList(@RequestBody MetaDataFieldDTO metaDataFieldDto) {
        return metaDataFieldService.list(metaDataFieldDto);
    }

    /**
     * 元数据字段详情查询
     *
     * @param id id
     * @return MetaDataFieldVO
     */
    @ApiOperation(value = "元数据字段详情查询", httpMethod = "GET", response = MetaDataFieldVO.class)
    @GetMapping("/getById")
    public MetaDataFieldVO getMetaDataFieldById(@RequestParam(value="id") Long id) {
        return metaDataFieldService.getById(id);
    }

    /**
     * 元数据字段新增
     *
     * @param metaDataFieldSaveDTO: 元数据字段新增DTO
     * @return boolean
     */
    @ApiOperation(value = "元数据字段新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveMetaDataField(@Validated @RequestBody MetaDataFieldSaveDTO metaDataFieldSaveDTO) {
        return metaDataFieldService.save(metaDataFieldSaveDTO);
    }


    /**
     * 元数据字段修改
     *
     * @param metaDataFieldUpdateDTO: 元数据字段修改DTO
     * @return boolean
     */
    @ApiOperation(value = "元数据字段修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateMetaDataField(@Validated @RequestBody MetaDataFieldUpdateDTO metaDataFieldUpdateDTO) {
        return metaDataFieldService.updateById(metaDataFieldUpdateDTO);
    }


    /**
     * 元数据字段删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "元数据字段删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return metaDataFieldService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return metaDataFieldService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param metaDataFieldDto 元数据字段导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody MetaDataFieldDTO metaDataFieldDto, HttpServletResponse response) {
        metaDataFieldService.exportData(metaDataFieldDto,response);
    }

}
