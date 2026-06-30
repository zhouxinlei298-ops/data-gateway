package org.apollo.data.gateway.interfaces.controller.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.workflow.WorkflowDefinitionService;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowConfigValidateVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowDefinitionVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 工作流定义管理接口。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/workflow-definition")
@Tag(name = "工作流定义管理")
@RequiredArgsConstructor
public class WorkflowDefinitionController {

    private final WorkflowDefinitionService workflowDefinitionService;
    private final org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService workflowRuntimeRouteService;

    @Operation(summary = "工作流定义分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "工作流定义分页查询")
    @PostMapping("/page")
    public Page<WorkflowDefinitionVO> page(@RequestParam(value = "current") Integer current,
                                           @RequestParam(value = "size") Integer size,
                                           @RequestBody WorkflowDefinitionDTO dto) {
        return workflowDefinitionService.page(new Page<>(current, size), dto);
    }

    @Operation(summary = "工作流定义列表查询", method = "POST")
    @HttpRequestLog(value = "工作流定义列表查询")
    @PostMapping("/list")
    public List<WorkflowDefinitionVO> list(@RequestBody WorkflowDefinitionDTO dto) {
        return workflowDefinitionService.list(dto);
    }

    @Operation(summary = "工作流定义详情查询", method = "GET")
    @HttpRequestLog(value = "工作流定义详情查询")
    @GetMapping("/getById")
    public WorkflowDefinitionVO getById(@RequestParam(value = "id") Long id) {
        return workflowDefinitionService.getById(id);
    }

    @Operation(summary = "工作流定义新增", method = "POST")
    @HttpRequestLog(value = "工作流定义新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody WorkflowDefinitionSaveDTO saveDTO) {
        return workflowDefinitionService.save(saveDTO);
    }

    @Operation(summary = "工作流定义修改", method = "POST")
    @HttpRequestLog(value = "工作流定义修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody WorkflowDefinitionUpdateDTO updateDTO) {
        return workflowDefinitionService.updateById(updateDTO);
    }

    @Operation(summary = "更新工作流定义状态", method = "POST")
    @HttpRequestLog(value = "更新工作流定义状态")
    @PostMapping("/updateStatus")
    public WorkflowConfigValidateVO updateStatus(@RequestParam(value = "id") Long id,
                                                 @RequestParam(value = "status") Boolean status) {
        return workflowDefinitionService.updateStatus(id, status);
    }

    @Operation(summary = "工作流定义删除", method = "DELETE")
    @HttpRequestLog(value = "工作流定义删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return workflowDefinitionService.deleteById(id);
    }

    @Operation(summary = "工作流配置校验", method = "GET")
    @HttpRequestLog(value = "工作流配置校验")
    @GetMapping("/validateConfig")
    public WorkflowConfigValidateVO validateConfig(@RequestParam(value = "id") Long id) {
        return workflowDefinitionService.validateConfig(id);
    }

    @Operation(summary = "创建工作流新版本", method = "POST")
    @HttpRequestLog(value = "创建工作流新版本")
    @PostMapping("/createNewVersion")
    public Long createNewVersion(@RequestParam(value = "id") Long id) {
        return workflowDefinitionService.createNewVersion(id);
    }

    @Operation(summary = "清除全部工作流路由缓存", method = "DELETE")
    @HttpRequestLog(value = "清除工作流路由缓存")
    @DeleteMapping("/clearRouteCache")
    public boolean clearRouteCache() {
        workflowRuntimeRouteService.clearAllRouteCache();
        return true;
    }

    @Operation(summary = "预热指定工作流路由缓存", method = "POST")
    @HttpRequestLog(value = "预热工作流路由缓存")
    @PostMapping("/warmUpRouteCache")
    public boolean warmUpRouteCache(@RequestParam(value = "id") Long id) {
        workflowRuntimeRouteService.warmUpWorkflowRoute(id);
        return true;
    }
}
