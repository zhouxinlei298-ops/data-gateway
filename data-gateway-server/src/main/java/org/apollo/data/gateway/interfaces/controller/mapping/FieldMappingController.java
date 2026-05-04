package org.apollo.data.gateway.interfaces.controller.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.web.annotation.ResponseResult;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.FieldMappingService;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.FieldMappingVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
@ResponseResult
@RestController
@RequestMapping("/admin/field-mapping")
@Tag(name = "字段映射关系表管理")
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
    @Operation(summary = "字段映射关系表分页查询", method="POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "字段映射关系表分页查询")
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
    @Operation(summary = "字段映射关系表列表查询", method="POST")
    @HttpRequestLog(value = "字段映射关系表列表查询")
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
    @Operation(summary = "字段映射关系表详情查询", method="GET")
    @HttpRequestLog(value = "字段映射关系表详情查询")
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
    @Operation(summary = "字段映射关系表新增", method="POST")
    @HttpRequestLog(value = "字段映射关系表新增")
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
    @Operation(summary = "字段映射关系表修改", method="POST")
    @HttpRequestLog(value = "字段映射关系表修改")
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
    @Operation(summary = "字段映射关系表删除", method="DELETE")
    @HttpRequestLog(value = "字段映射关系表删除")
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
    @Operation(summary = "Excel导入", method="POST")
    @HttpRequestLog(value = "Excel导入")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return fieldMappingService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param fieldMappingDto 字段映射关系表导出DTO
     */
    @Operation(summary = "Excel导出", method="POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody FieldMappingDTO fieldMappingDto, HttpServletResponse response) {
        fieldMappingService.exportData(fieldMappingDto, response);
    }

}
