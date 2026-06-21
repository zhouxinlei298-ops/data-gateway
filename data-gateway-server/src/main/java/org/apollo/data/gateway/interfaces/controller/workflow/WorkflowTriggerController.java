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
import org.apollo.data.gateway.application.service.workflow.WorkflowTriggerService;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTriggerVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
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
 * 工作流触发规则管理接口。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/workflow-trigger")
@Tag(name = "工作流触发规则管理")
@RequiredArgsConstructor
public class WorkflowTriggerController {

    private final WorkflowTriggerService workflowTriggerService;

    @Operation(summary = "工作流触发规则分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "工作流触发规则分页查询")
    @PostMapping("/page")
    public Page<WorkflowTriggerVO> page(@RequestParam(value = "current") Integer current,
                                        @RequestParam(value = "size") Integer size,
                                        @RequestBody WorkflowTriggerDTO dto) {
        return workflowTriggerService.page(new Page<WorkflowTrigger>(current, size), dto);
    }

    @Operation(summary = "工作流触发规则列表查询", method = "POST")
    @HttpRequestLog(value = "工作流触发规则列表查询")
    @PostMapping("/list")
    public List<WorkflowTriggerVO> list(@RequestBody WorkflowTriggerDTO dto) {
        return workflowTriggerService.list(dto);
    }

    @Operation(summary = "工作流触发规则详情查询", method = "GET")
    @HttpRequestLog(value = "工作流触发规则详情查询")
    @GetMapping("/getById")
    public WorkflowTriggerVO getById(@RequestParam(value = "id") Long id) {
        return workflowTriggerService.getById(id);
    }

    @Operation(summary = "按工作流查询触发规则", method = "GET")
    @HttpRequestLog(value = "按工作流查询触发规则")
    @GetMapping("/getByWorkflowId")
    public WorkflowTriggerVO getByWorkflowId(@RequestParam(value = "workflowId") Long workflowId) {
        return workflowTriggerService.getByWorkflowId(workflowId);
    }

    @Operation(summary = "工作流触发规则新增", method = "POST")
    @HttpRequestLog(value = "工作流触发规则新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody WorkflowTriggerSaveDTO saveDTO) {
        return workflowTriggerService.save(saveDTO);
    }

    @Operation(summary = "工作流触发规则修改", method = "POST")
    @HttpRequestLog(value = "工作流触发规则修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody WorkflowTriggerUpdateDTO updateDTO) {
        return workflowTriggerService.updateById(updateDTO);
    }

    @Operation(summary = "工作流触发规则删除", method = "DELETE")
    @HttpRequestLog(value = "工作流触发规则删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return workflowTriggerService.deleteById(id);
    }
}
