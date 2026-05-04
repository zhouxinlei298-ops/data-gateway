package org.apollo.data.gateway.interfaces.controller.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.web.annotation.ResponseResult;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.ValueMappingService;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMapping;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 值映射规则组 前端控制器
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/value-mapping")
@Tag(name = "值映射规则组管理")
@RequiredArgsConstructor
public class ValueMappingController {

    private final ValueMappingService valueMappingService;

    @Operation(summary = "值映射规则组分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "值映射规则组分页查询")
    @PostMapping("/page")
    public Page<ValueMappingVO> page(@RequestParam(value = "current") Integer current,
                                     @RequestParam(value = "size") Integer size,
                                     @RequestBody ValueMappingDTO dto) {
        return valueMappingService.page(new Page<>(current, size), dto);
    }

    @Operation(summary = "值映射规则组列表查询", method = "POST")
    @HttpRequestLog(value = "值映射规则组列表查询")
    @PostMapping("/list")
    public List<ValueMappingVO> list(@RequestBody ValueMappingDTO dto) {
        return valueMappingService.list(dto);
    }

    @Operation(summary = "值映射规则组详情查询", method = "GET")
    @HttpRequestLog(value = "值映射规则组详情查询")
    @GetMapping("/getById")
    public ValueMappingVO getById(@RequestParam(value = "id") Long id) {
        return valueMappingService.getById(id);
    }

    @Operation(summary = "值映射规则组新增", method = "POST")
    @HttpRequestLog(value = "值映射规则组新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody ValueMappingSaveDTO dto) {
        return valueMappingService.save(dto);
    }

    @Operation(summary = "值映射规则组修改", method = "POST")
    @HttpRequestLog(value = "值映射规则组修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody ValueMappingUpdateDTO dto) {
        return valueMappingService.updateById(dto);
    }

    @Operation(summary = "值映射规则组删除", method = "DELETE")
    @HttpRequestLog(value = "值映射规则组删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return valueMappingService.deleteById(id);
    }
}
