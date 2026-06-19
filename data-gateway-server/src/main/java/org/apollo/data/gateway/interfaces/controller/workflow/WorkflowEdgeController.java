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
import org.apollo.data.gateway.application.service.workflow.WorkflowEdgeService;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowEdgeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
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
 * 工作流节点连线管理接口。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/workflow-edge")
@Tag(name = "工作流节点连线管理")
@RequiredArgsConstructor
public class WorkflowEdgeController {

    private final WorkflowEdgeService workflowEdgeService;

    @Operation(summary = "工作流节点连线分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "工作流节点连线分页查询")
    @PostMapping("/page")
    public Page<WorkflowEdgeVO> page(@RequestParam(value = "current") Integer current,
                                     @RequestParam(value = "size") Integer size,
                                     @RequestBody WorkflowEdgeDTO dto) {
        return workflowEdgeService.page(new Page<WorkflowEdge>(current, size), dto);
    }

    @Operation(summary = "工作流节点连线列表查询", method = "POST")
    @HttpRequestLog(value = "工作流节点连线列表查询")
    @PostMapping("/list")
    public List<WorkflowEdgeVO> list(@RequestBody WorkflowEdgeDTO dto) {
        return workflowEdgeService.list(dto);
    }

    @Operation(summary = "工作流节点连线详情查询", method = "GET")
    @HttpRequestLog(value = "工作流节点连线详情查询")
    @GetMapping("/getById")
    public WorkflowEdgeVO getById(@RequestParam(value = "id") Long id) {
        return workflowEdgeService.getById(id);
    }

    @Operation(summary = "工作流节点连线新增", method = "POST")
    @HttpRequestLog(value = "工作流节点连线新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody WorkflowEdgeSaveDTO saveDTO) {
        return workflowEdgeService.save(saveDTO);
    }

    @Operation(summary = "工作流节点连线修改", method = "POST")
    @HttpRequestLog(value = "工作流节点连线修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody WorkflowEdgeUpdateDTO updateDTO) {
        return workflowEdgeService.updateById(updateDTO);
    }

    @Operation(summary = "工作流节点连线删除", method = "DELETE")
    @HttpRequestLog(value = "工作流节点连线删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return workflowEdgeService.deleteById(id);
    }
}
