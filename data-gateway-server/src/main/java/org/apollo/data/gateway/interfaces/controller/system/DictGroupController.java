package org.apollo.data.gateway.interfaces.controller.system;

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
import org.apollo.data.gateway.application.service.system.DictGroupService;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictGroupVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 字典类型分组 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/dict-group")
@Tag(name = "字典类型分组管理")
@RequiredArgsConstructor
public class DictGroupController {

    private final DictGroupService dictGroupService;

    /**
     * 字典类型分组分页查询
     *
     * @param current:      当前页
     * @param size:         分页显示数量
     * @param dictGroupDto: 字典类型分组DTO分页查询对象
     * @return Page<DictGroup>
     */
    @Operation(summary = "字典类型分组分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "字典类型分组分页查询")
    @PostMapping("/page")
    public Page<DictGroupVO> dictGroupPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                           @RequestBody DictGroupDTO dictGroupDto) {
        return dictGroupService.page(new Page<>(current, size), dictGroupDto);
    }


    /**
     * 字典类型分组列表查询
     *
     * @param dictGroupDto: 字典类型分组DTO列表查询对象
     * @return List<DictGroupVO>
     */
    @Operation(summary = "字典类型分组列表查询", method = "POST")
    @HttpRequestLog(value = "字典类型分组列表查询")
    @PostMapping("/list")
    public List<DictGroupVO> dictGroupList(@RequestBody DictGroupDTO dictGroupDto) {
        return dictGroupService.list(dictGroupDto);
    }

    /**
     * 字典类型分组详情查询
     *
     * @param id id
     * @return DictGroupVO
     */
    @Operation(summary = "字典类型分组详情查询", method = "GET")
    @HttpRequestLog(value = "字典类型分组详情查询")
    @GetMapping("/getById")
    public DictGroupVO getDictGroupById(@RequestParam(value = "id") Long id) {
        return dictGroupService.getById(id);
    }

    /**
     * 字典类型分组新增
     *
     * @param dictGroupSaveDTO: 字典类型分组新增DTO
     * @return boolean
     */
    @Operation(summary = "字典类型分组新增", method = "POST")
    @HttpRequestLog(value = "字典类型分组新增")
    @PostMapping("/save")
    public boolean saveDictGroup(@Validated @RequestBody DictGroupSaveDTO dictGroupSaveDTO) {
        return dictGroupService.save(dictGroupSaveDTO);
    }


    /**
     * 字典类型分组修改
     *
     * @param dictGroupUpdateDTO: 字典类型分组修改DTO
     * @return boolean
     */
    @Operation(summary = "字典类型分组修改", method = "POST")
    @HttpRequestLog(value = "字典类型分组修改")
    @PostMapping("/update")
    public boolean updateDictGroup(@Validated @RequestBody DictGroupUpdateDTO dictGroupUpdateDTO) {
        return dictGroupService.updateById(dictGroupUpdateDTO);
    }


    /**
     * 字典类型分组删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "字典类型分组删除", method = "DELETE")
    @HttpRequestLog(value = "字典类型分组删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return dictGroupService.deleteById(id);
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
        return dictGroupService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param dictGroupDto 字典类型分组导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody DictGroupDTO dictGroupDto, HttpServletResponse response) {
        dictGroupService.exportData(dictGroupDto, response);
    }

}
