package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.MetaDataService;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.MetaDataVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 元数据 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/meta-data")
@Api(tags = {"元数据管理"})
@RequiredArgsConstructor
public class MetaDataController {

    private final MetaDataService metaDataService;

    /**
     * 元数据分页查询
     *
     * @param current:     当前页
     * @param size:        分页显示数量
     * @param metaDataDto: 元数据DTO分页查询对象
     * @return Page<MetaData>
     */
    @ApiOperation(value = "元数据分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<MetaDataVO> metaDataPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                         @RequestBody MetaDataDTO metaDataDto) {
        return metaDataService.page(new Page<>(current, size), metaDataDto);
    }


    /**
     * 元数据列表查询
     *
     * @param metaDataDto: 元数据DTO列表查询对象
     * @return List<MetaDataVO>
     */
    @ApiOperation(value = "元数据列表查询", httpMethod = "POST", response = MetaDataVO.class)
    @PostMapping("/list")
    public List<MetaDataVO> metaDataList(@RequestBody MetaDataDTO metaDataDto) {
        return metaDataService.list(metaDataDto);
    }

    /**
     * 元数据详情查询
     *
     * @param id id
     * @return MetaDataVO
     */
    @ApiOperation(value = "元数据详情查询", httpMethod = "GET", response = MetaDataVO.class)
    @GetMapping("/getById")
    public MetaDataVO getMetaDataById(@RequestParam(value = "id") Long id) {
        return metaDataService.getById(id);
    }

    /**
     * 元数据新增
     *
     * @param metaDataSaveDTO: 元数据新增DTO
     * @return boolean
     */
    @ApiOperation(value = "元数据新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveMetaData(@Validated @RequestBody MetaDataSaveDTO metaDataSaveDTO) {
        return metaDataService.save(metaDataSaveDTO);
    }


    /**
     * 元数据修改
     *
     * @param metaDataUpdateDTO: 元数据修改DTO
     * @return boolean
     */
    @ApiOperation(value = "元数据修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateMetaData(@Validated @RequestBody MetaDataUpdateDTO metaDataUpdateDTO) {
        return metaDataService.updateById(metaDataUpdateDTO);
    }


    /**
     * 元数据删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "元数据删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return metaDataService.deleteById(id);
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
        return metaDataService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param metaDataDto 元数据导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody MetaDataDTO metaDataDto, HttpServletResponse response) {
        metaDataService.exportData(metaDataDto, response);
    }

}
