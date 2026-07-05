package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.DictService;
import org.apollo.data.gateway.domain.model.dto.system.DictBatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictTypeDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 数据词典 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/dict")
@Tag(name = "数据词典管理")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @Operation(summary = "数据词典分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "数据词典分页查询")
    @PostMapping("/page")
    public Page<DictVO> dictPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                 @RequestBody DictDTO dictDto) {
        return dictService.page(new Page<>(current, size), dictDto);
    }

    @Operation(summary = "数据词典列表查询", method = "POST")
    @HttpRequestLog(value = "数据词典列表查询")
    @PostMapping("/list")
    public List<DictVO> dictList(@RequestBody DictDTO dictDto) {
        return dictService.list(dictDto);
    }

    @Operation(summary = "字典项列表查询", method = "GET")
    @HttpRequestLog(value = "字典项列表查询")
    @GetMapping("/listByDataType")
    public List<DictVO> listByDataType(@RequestParam(value = "dataType") String dataType) {
        return dictService.listByDataType(dataType);
    }

    @Operation(summary = "按字典类型分组查询字典项", method = "POST")
    @HttpRequestLog(value = "按字典类型分组查询字典项")
    @PostMapping("/listByDataTypes")
    public Map<String, List<DictVO>> listByDataTypes(@Validated @RequestBody DictTypeDTO dictTypeDto) {
        return dictService.listByDataTypes(dictTypeDto.getDataTypes());
    }

    @Operation(summary = "数据词典详情查询", method = "GET")
    @HttpRequestLog(value = "数据词典详情查询")
    @GetMapping("/getById")
    public DictVO getDictById(@RequestParam(value = "id") Long id) {
        return dictService.getById(id);
    }


    @Operation(summary = "数据词典新增", method = "POST")
    @HttpRequestLog(value = "数据词典新增")
    @PostMapping("/save")
    public boolean saveDict(@Validated @RequestBody DictSaveDTO dictSaveDTO) {
        return dictService.save(dictSaveDTO);
    }


    @Operation(summary = "字典项批量新增", method = "POST")
    @HttpRequestLog(value = "字典项批量新增")
    @PostMapping("/batch-save")
    public boolean batchSaveDict(@Validated @RequestBody DictBatchSaveDTO batchSaveDTO) {
        return dictService.batchSave(batchSaveDTO);
    }


    @Operation(summary = "数据词典修改", method = "POST")
    @HttpRequestLog(value = "数据词典修改")
    @PostMapping("/update")
    public boolean updateDict(@Validated @RequestBody DictUpdateDTO dictUpdateDTO) {
        return dictService.updateById(dictUpdateDTO);
    }

    @Operation(summary = "数据词典删除", method = "DELETE")
    @HttpRequestLog(value = "数据词典删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return dictService.deleteById(id);
    }

    @Operation(summary = "Excel导入", method = "POST")
    @HttpRequestLog(value = "Excel导入")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return dictService.importExcel(multipartFile);
    }

    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody DictDTO dictDto, HttpServletResponse response) {
        dictService.exportData(dictDto, response);
    }

}
