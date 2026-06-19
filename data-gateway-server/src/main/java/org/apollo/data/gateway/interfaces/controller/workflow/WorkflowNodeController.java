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
import org.apollo.data.gateway.application.service.workflow.WorkflowNodeService;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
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
 * 工作流节点管理接口。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/workflow-node")
@Tag(name = "工作流节点管理")
@RequiredArgsConstructor
public class WorkflowNodeController {

    private final WorkflowNodeService workflowNodeService;

    @Operation(summary = "工作流节点分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "工作流节点分页查询")
    @PostMapping("/page")
    public Page<WorkflowNodeVO> page(@RequestParam(value = "current") Integer current,
                                     @RequestParam(value = "size") Integer size,
                                     @RequestBody WorkflowNodeDTO dto) {
        return workflowNodeService.page(new Page<WorkflowNode>(current, size), dto);
    }

    @Operation(summary = "工作流节点列表查询", method = "POST")
    @HttpRequestLog(value = "工作流节点列表查询")
    @PostMapping("/list")
    public List<WorkflowNodeVO> list(@RequestBody WorkflowNodeDTO dto) {
        return workflowNodeService.list(dto);
    }

    @Operation(summary = "工作流节点详情查询", method = "GET")
    @HttpRequestLog(value = "工作流节点详情查询")
    @GetMapping("/getById")
    public WorkflowNodeVO getById(@RequestParam(value = "id") Long id) {
        return workflowNodeService.getById(id);
    }

    @Operation(summary = "工作流节点新增", method = "POST")
    @HttpRequestLog(value = "工作流节点新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody WorkflowNodeSaveDTO saveDTO) {
        return workflowNodeService.save(saveDTO);
    }

    @Operation(summary = "工作流节点修改", method = "POST")
    @HttpRequestLog(value = "工作流节点修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody WorkflowNodeUpdateDTO updateDTO) {
        return workflowNodeService.updateById(updateDTO);
    }

    @Operation(summary = "工作流节点删除", method = "DELETE")
    @HttpRequestLog(value = "工作流节点删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return workflowNodeService.deleteById(id);
    }
}
