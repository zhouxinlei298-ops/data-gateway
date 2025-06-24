package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.DictService;
import org.apollo.data.gateway.domain.model.dto.system.DictDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictVO;
import org.phoenix.annotation.response.Response;
import org.phoenix.log.annotation.HttpRequestLog;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 数据词典 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/dict")
@Api(tags = {"数据词典管理"})
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @ApiOperation(value = "数据词典分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<DictVO> dictPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                 @RequestBody DictDTO dictDto) {
        return dictService.page(new Page<>(current, size), dictDto);
    }

    @ApiOperation(value = "数据词典列表查询", httpMethod = "POST", response = DictVO.class)
    @PostMapping("/list")
    public List<DictVO> dictList(@RequestBody DictDTO dictDto) {
        return dictService.list(dictDto);
    }

    @ApiOperation(value = "字典项列表查询", httpMethod = "GET", response = DictVO.class)
    @HttpRequestLog(value = "字典项列表查询")
    @GetMapping("/listByDataType")
    public List<DictVO> listByDataType(@RequestParam(value = "dataType") String dataType) {
        return dictService.listByDataType(dataType);
    }

    @ApiOperation(value = "数据词典详情查询", httpMethod = "GET", response = DictVO.class)
    @GetMapping("/getById")
    public DictVO getDictById(@RequestParam(value = "id") Long id) {
        return dictService.getById(id);
    }


    @ApiOperation(value = "数据词典新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveDict(@Validated @RequestBody DictSaveDTO dictSaveDTO) {
        return dictService.save(dictSaveDTO);
    }


    @ApiOperation(value = "数据词典修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateDict(@Validated @RequestBody DictUpdateDTO dictUpdateDTO) {
        return dictService.updateById(dictUpdateDTO);
    }

    @ApiOperation(value = "数据词典删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return dictService.deleteById(id);
    }

    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return dictService.importExcel(multipartFile);
    }

    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody DictDTO dictDto, HttpServletResponse response) {
        dictService.exportData(dictDto, response);
    }

}
