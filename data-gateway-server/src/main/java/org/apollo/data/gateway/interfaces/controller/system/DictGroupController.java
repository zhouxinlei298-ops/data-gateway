package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.DictGroupService;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictGroupVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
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
@Response
@RestController
@RequestMapping("/admin/dict-group")
@Api(tags = {"字典类型分组管理"})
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
    @ApiOperation(value = "字典类型分组分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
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
    @ApiOperation(value = "字典类型分组列表查询", httpMethod = "POST", response = DictGroupVO.class)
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
    @ApiOperation(value = "字典类型分组详情查询", httpMethod = "GET", response = DictGroupVO.class)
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
    @ApiOperation(value = "字典类型分组新增", httpMethod = "POST", response = Boolean.class)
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
    @ApiOperation(value = "字典类型分组修改", httpMethod = "POST", response = boolean.class)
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
    @ApiOperation(value = "字典类型分组删除", httpMethod = "DELETE", response = boolean.class)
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
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return dictGroupService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param dictGroupDto 字典类型分组导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody DictGroupDTO dictGroupDto, HttpServletResponse response) {
        dictGroupService.exportData(dictGroupDto, response);
    }

}
