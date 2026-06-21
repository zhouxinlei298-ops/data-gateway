package org.apollo.data.gateway.interfaces.controller.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.DataMappingService;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.DataMappingVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
@ResponseResult
@RestController
@RequestMapping("/admin/data-mapping")
@Tag(name = "数据映射规则管理")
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
    @Operation(summary = "数据映射规则分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "数据映射规则分页查询")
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
    @Operation(summary = "数据映射规则列表查询", method = "POST")
    @HttpRequestLog(value = "数据映射规则列表查询")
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
    @Operation(summary = "数据映射规则详情查询", method = "GET")
    @HttpRequestLog(value = "数据映射规则详情查询")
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
    @Operation(summary = "数据映射规则新增", method = "POST")
    @HttpRequestLog(value = "数据映射规则新增")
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
    @Operation(summary = "数据映射规则修改", method = "POST")
    @HttpRequestLog(value = "数据映射规则修改")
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
    @Operation(summary = "数据映射规则删除", method = "DELETE")
    @HttpRequestLog(value = "数据映射规则删除")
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
    @Operation(summary = "Excel导入", method = "POST")
    @HttpRequestLog(value = "Excel导入")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return dataMappingService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param dataMappingDto 数据映射规则导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody DataMappingDTO dataMappingDto, HttpServletResponse response) {
        dataMappingService.exportData(dataMappingDto, response);
    }

}
