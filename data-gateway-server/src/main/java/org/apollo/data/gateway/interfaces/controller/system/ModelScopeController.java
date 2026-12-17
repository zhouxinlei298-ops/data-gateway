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
import org.apollo.data.gateway.application.service.api.ModelScopeService;
import org.apollo.data.gateway.domain.model.dto.api.ModelScopeDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelScopeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ModelScopeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ModelScopeVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 模型租户范围 接口管理
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-07-03 09:20:31
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/model-scope")
@Tag(name = "模型租户范围管理")
@RequiredArgsConstructor
public class ModelScopeController {

    private final ModelScopeService modelScopeService;

    @Operation(summary = "模型租户范围分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "模型租户范围分页查询")
    @PostMapping("/page")
    public Page<ModelScopeVO> modelScopePage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                             @RequestBody ModelScopeDTO modelScopeDto) {
        return modelScopeService.page(new Page<>(current, size), modelScopeDto);
    }

    @Operation(summary = "模型租户范围列表查询", method = "POST")
    @HttpRequestLog(value = "模型租户范围列表查询")
    @PostMapping("/list")
    public List<ModelScopeVO> modelScopeList(@RequestBody ModelScopeDTO modelScopeDto) {
        return modelScopeService.list(modelScopeDto);
    }

    @Operation(summary = "模型租户范围详情查询", method = "GET")
    @HttpRequestLog(value = "模型租户范围详情查询")
    @GetMapping("/getById")
    public ModelScopeVO getModelScopeById(@RequestParam(value = "id") Long id) {
        return modelScopeService.getById(id);
    }

    @Operation(summary = "模型租户范围新增", method = "POST")
    @HttpRequestLog(value = "模型租户范围新增")
    @PostMapping("/save")
    public boolean saveModelScope(@Validated @RequestBody ModelScopeSaveDTO modelScopeSaveDTO) {
        return modelScopeService.save(modelScopeSaveDTO);
    }


    @Operation(summary = "模型租户范围修改", method = "POST")
    @HttpRequestLog(value = "模型租户范围修改")
    @PostMapping("/update")
    public boolean updateModelScope(@Validated @RequestBody ModelScopeUpdateDTO modelScopeUpdateDTO) {
        return modelScopeService.updateById(modelScopeUpdateDTO);
    }

    @Operation(summary = "模型租户范围删除", method = "DELETE")
    @HttpRequestLog(value = "模型租户范围删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return modelScopeService.deleteById(id);
    }

    @Operation(summary = "模型租户范围Excel导入", method = "POST")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return modelScopeService.importExcel(multipartFile);
    }

    @Operation(summary = "模型租户范围Excel导出", method = "POST")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody ModelScopeDTO modelScopeDto, HttpServletResponse response) {
        modelScopeService.exportData(modelScopeDto, response);
    }

}
