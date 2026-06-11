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
import org.apollo.data.gateway.application.service.mapping.MappingRuleService;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 映射通用规则前端控制器。
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/mapping-rule")
@Tag(name = "映射通用规则管理")
@RequiredArgsConstructor
public class MappingRuleController {

    private final MappingRuleService mappingRuleService;

    @Operation(summary = "映射通用规则分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "映射通用规则分页查询")
    @PostMapping("/page")
    public Page<MappingRuleVO> page(@RequestParam(value = "current") Integer current,
                                    @RequestParam(value = "size") Integer size,
                                    @RequestBody MappingRuleDTO dto) {
        return mappingRuleService.page(new Page<MappingRule>(current, size), dto);
    }

    @Operation(summary = "映射通用规则列表查询", method = "POST")
    @HttpRequestLog(value = "映射通用规则列表查询")
    @PostMapping("/list")
    public List<MappingRuleVO> list(@RequestBody MappingRuleDTO dto) {
        return mappingRuleService.list(dto);
    }

    @Operation(summary = "映射通用规则详情查询", method = "GET")
    @HttpRequestLog(value = "映射通用规则详情查询")
    @GetMapping("/getById")
    public MappingRuleVO getById(@RequestParam(value = "id") Long id) {
        return mappingRuleService.getById(id);
    }

    @Operation(summary = "映射通用规则新增", method = "POST")
    @HttpRequestLog(value = "映射通用规则新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody MappingRuleSaveDTO dto) {
        return mappingRuleService.save(dto);
    }

    @Operation(summary = "映射通用规则修改", method = "POST")
    @HttpRequestLog(value = "映射通用规则修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody MappingRuleUpdateDTO dto) {
        return mappingRuleService.updateById(dto);
    }

    @Operation(summary = "映射通用规则删除", method = "DELETE")
    @HttpRequestLog(value = "映射通用规则删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return mappingRuleService.deleteById(id);
    }
}
