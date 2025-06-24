package org.apollo.data.gateway.interfaces.controller.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.FieldMappingService;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.FieldMappingVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 字段映射关系表 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/field-mapping")
@Api(tags = {"字段映射关系表管理"})
@RequiredArgsConstructor
public class FieldMappingController {

    private final FieldMappingService fieldMappingService;

    /**
     * 字段映射关系表分页查询
     *
     * @param current:         当前页
     * @param size:            分页显示数量
     * @param fieldMappingDto: 字段映射关系表DTO分页查询对象
     * @return Page<FieldMapping>
     */
    @ApiOperation(value = "字段映射关系表分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<FieldMappingVO> fieldMappingPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                 @RequestBody FieldMappingDTO fieldMappingDto) {
        return fieldMappingService.page(new Page<>(current, size), fieldMappingDto);
    }


    /**
     * 字段映射关系表列表查询
     *
     * @param fieldMappingDto: 字段映射关系表DTO列表查询对象
     * @return List<FieldMappingVO>
     */
    @ApiOperation(value = "字段映射关系表列表查询", httpMethod = "POST", response = FieldMappingVO.class)
    @PostMapping("/list")
    public List<FieldMappingVO> fieldMappingList(@RequestBody FieldMappingDTO fieldMappingDto) {
        return fieldMappingService.list(fieldMappingDto);
    }

    /**
     * 字段映射关系表详情查询
     *
     * @param id id
     * @return FieldMappingVO
     */
    @ApiOperation(value = "字段映射关系表详情查询", httpMethod = "GET", response = FieldMappingVO.class)
    @GetMapping("/getById")
    public FieldMappingVO getFieldMappingById(@RequestParam(value = "id") Long id) {
        return fieldMappingService.getById(id);
    }

    /**
     * 字段映射关系表新增
     *
     * @param fieldMappingSaveDTO: 字段映射关系表新增DTO
     * @return boolean
     */
    @ApiOperation(value = "字段映射关系表新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveFieldMapping(@Validated @RequestBody FieldMappingSaveDTO fieldMappingSaveDTO) {
        return fieldMappingService.save(fieldMappingSaveDTO);
    }


    /**
     * 字段映射关系表修改
     *
     * @param fieldMappingUpdateDTO: 字段映射关系表修改DTO
     * @return boolean
     */
    @ApiOperation(value = "字段映射关系表修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateFieldMapping(@Validated @RequestBody FieldMappingUpdateDTO fieldMappingUpdateDTO) {
        return fieldMappingService.updateById(fieldMappingUpdateDTO);
    }


    /**
     * 字段映射关系表删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "字段映射关系表删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return fieldMappingService.deleteById(id);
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
        return fieldMappingService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param fieldMappingDto 字段映射关系表导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody FieldMappingDTO fieldMappingDto, HttpServletResponse response) {
        fieldMappingService.exportData(fieldMappingDto, response);
    }

}
