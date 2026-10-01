package org.apollo.data.gateway.interfaces.controller.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.ValueMappingItemService;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemBatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingItemVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 值映射项 前端控制器
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/value-mapping-item")
@Tag(name = "值映射项管理")
@RequiredArgsConstructor
public class ValueMappingItemController {

    private final ValueMappingItemService valueMappingItemService;

    @Operation(summary = "值映射项分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "值映射项分页查询")
    @PostMapping("/page")
    public Page<ValueMappingItemVO> page(@RequestParam(value = "current") Integer current,
                                         @RequestParam(value = "size") Integer size,
                                         @RequestBody ValueMappingItemDTO dto) {
        return valueMappingItemService.page(new Page<>(current, size), dto);
    }

    @Operation(summary = "根据规则ID查询映射项列表", method = "GET")
    @HttpRequestLog(value = "根据规则ID查询映射项列表")
    @GetMapping("/listByValueMappingId")
    public List<ValueMappingItemVO> listByValueMappingId(@RequestParam(value = "valueMappingId") Long valueMappingId) {
        return valueMappingItemService.listByValueMappingId(valueMappingId);
    }

    @Operation(summary = "值映射项详情查询", method = "GET")
    @HttpRequestLog(value = "值映射项详情查询")
    @GetMapping("/getById")
    public ValueMappingItemVO getById(@RequestParam(value = "id") Long id) {
        return valueMappingItemService.getById(id);
    }

    @Operation(summary = "值映射项新增", method = "POST")
    @HttpRequestLog(value = "值映射项新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody ValueMappingItemSaveDTO dto) {
        return valueMappingItemService.save(dto);
    }

    @Operation(summary = "值映射项批量新增", method = "POST")
    @HttpRequestLog(value = "值映射项批量新增")
    @PostMapping("/batch-save")
    public boolean batchSave(@Validated @RequestBody ValueMappingItemBatchSaveDTO dto) {
        return valueMappingItemService.batchSave(dto);
    }

    @Operation(summary = "值映射项修改", method = "POST")
    @HttpRequestLog(value = "值映射项修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody ValueMappingItemUpdateDTO dto) {
        return valueMappingItemService.updateById(dto);
    }

    @Operation(summary = "值映射项删除", method = "DELETE")
    @HttpRequestLog(value = "值映射项删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return valueMappingItemService.deleteById(id);
    }
}
