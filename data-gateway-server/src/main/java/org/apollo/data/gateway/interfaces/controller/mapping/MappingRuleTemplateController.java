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
import org.apollo.data.gateway.application.service.mapping.MappingRuleTemplateService;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateQuery;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleTemplateUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingModeVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleTemplateVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 映射规则模板前端控制器。
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/mapping-rule-template")
@Tag(name = "映射规则模板管理")
@RequiredArgsConstructor
public class MappingRuleTemplateController {

    private final MappingRuleTemplateService mappingRuleTemplateService;

    @Operation(summary = "映射规则模板分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "映射规则模板分页查询")
    @PostMapping("/page")
    public Page<MappingRuleTemplateVO> page(@RequestParam(value = "current") Integer current,
                                            @RequestParam(value = "size") Integer size,
                                            @RequestBody MappingRuleTemplateQuery query) {
        return mappingRuleTemplateService.page(new Page<>(current, size), query);
    }

    @Operation(summary = "映射规则模板列表查询", method = "POST")
    @HttpRequestLog(value = "映射规则模板列表查询")
    @PostMapping("/list")
    public List<MappingRuleTemplateVO> list(@RequestBody MappingRuleTemplateQuery query) {
        return mappingRuleTemplateService.list(query);
    }

    @Operation(summary = "根据ID查询映射规则模板", method = "GET")
    @HttpRequestLog(value = "根据ID查询映射规则模板")
    @GetMapping("/getById")
    public MappingRuleTemplateVO getById(@RequestParam(value = "id") Long id) {
        return mappingRuleTemplateService.getById(id);
    }

    @Operation(summary = "根据模板编码查询映射规则模板", method = "GET")
    @HttpRequestLog(value = "根据模板编码查询映射规则模板")
    @GetMapping("/getByTemplateCode")
    public MappingRuleTemplateVO getByTemplateCode(@RequestParam(value = "templateCode") String templateCode) {
        return mappingRuleTemplateService.getByTemplateCode(templateCode);
    }

    @Operation(summary = "查询映射规则骨架", method = "GET")
    @HttpRequestLog(value = "查询映射规则骨架")
    @GetMapping("/skeleton/list")
    public List<MappingRuleSkeletonVO> listSkeletons() {
        return mappingRuleTemplateService.listSkeletons();
    }

    @Operation(summary = "查询字段映射取值模式", method = "GET")
    @HttpRequestLog(value = "查询字段映射取值模式")
    @GetMapping("/mode/list")
    public List<MappingModeVO> listMappingModes() {
        return mappingRuleTemplateService.listMappingModes();
    }

    @Operation(summary = "新增映射规则模板", method = "POST")
    @HttpRequestLog(value = "新增映射规则模板")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody MappingRuleTemplateSaveDTO dto) {
        return mappingRuleTemplateService.save(dto);
    }

    @Operation(summary = "修改映射规则模板", method = "POST")
    @HttpRequestLog(value = "修改映射规则模板")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody MappingRuleTemplateUpdateDTO dto) {
        return mappingRuleTemplateService.updateById(dto);
    }

    @Operation(summary = "更新映射规则模板状态", method = "POST")
    @HttpRequestLog(value = "更新映射规则模板状态")
    @PostMapping("/updateStatus")
    public boolean updateStatus(@RequestParam(value = "id") Long id, @RequestParam(value = "status") Boolean status) {
        return mappingRuleTemplateService.updateStatus(id, status);
    }
}
