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
import org.apollo.data.gateway.application.service.workflow.WorkflowTaskNodeService;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTaskNodeVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 工作流任务节点管理接口。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/workflow-task-node")
@Tag(name = "工作流任务节点管理")
@RequiredArgsConstructor
public class WorkflowTaskNodeController {

    private final WorkflowTaskNodeService workflowTaskNodeService;

    @Operation(summary = "工作流任务节点分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "工作流任务节点分页查询")
    @PostMapping("/page")
    public Page<WorkflowTaskNodeVO> page(@RequestParam(value = "current") Integer current,
                                         @RequestParam(value = "size") Integer size,
                                         @RequestBody WorkflowTaskNodeDTO dto) {
        return workflowTaskNodeService.page(new Page<>(current, size), dto);
    }

    @Operation(summary = "工作流任务节点列表查询", method = "POST")
    @HttpRequestLog(value = "工作流任务节点列表查询")
    @PostMapping("/list")
    public List<WorkflowTaskNodeVO> list(@RequestBody WorkflowTaskNodeDTO dto) {
        return workflowTaskNodeService.list(dto);
    }

    @Operation(summary = "工作流任务节点详情查询", method = "GET")
    @HttpRequestLog(value = "工作流任务节点详情查询")
    @GetMapping("/getById")
    public WorkflowTaskNodeVO getById(@RequestParam(value = "id") Long id) {
        return workflowTaskNodeService.getById(id);
    }

    @Operation(summary = "工作流任务节点新增", method = "POST")
    @HttpRequestLog(value = "工作流任务节点新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody WorkflowTaskNodeSaveDTO saveDTO) {
        return workflowTaskNodeService.save(saveDTO);
    }

    @Operation(summary = "工作流任务节点修改", method = "POST")
    @HttpRequestLog(value = "工作流任务节点修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody WorkflowTaskNodeUpdateDTO updateDTO) {
        return workflowTaskNodeService.updateById(updateDTO);
    }

    @Operation(summary = "工作流任务节点删除", method = "DELETE")
    @HttpRequestLog(value = "工作流任务节点删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return workflowTaskNodeService.deleteById(id);
    }
}
