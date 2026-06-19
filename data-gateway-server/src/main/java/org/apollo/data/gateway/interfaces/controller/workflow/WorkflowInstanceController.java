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
import org.apollo.data.gateway.application.service.workflow.WorkflowInstanceService;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowInstanceQueryDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeInstanceQueryDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowInstanceDetailVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowInstanceVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeInstanceVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 工作流实例查询接口。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/workflow-instance")
@Tag(name = "工作流实例管理")
@RequiredArgsConstructor
public class WorkflowInstanceController {

    private final WorkflowInstanceService workflowInstanceService;

    @Operation(summary = "工作流实例分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "工作流实例分页查询")
    @PostMapping("/page")
    public Page<WorkflowInstanceVO> workflowInstancePage(@RequestParam(value = "current") Integer current,
                                                         @RequestParam(value = "size") Integer size,
                                                         @RequestBody WorkflowInstanceQueryDTO queryDTO) {
        return workflowInstanceService.page(new Page<>(current, size), queryDTO);
    }

    @Operation(summary = "工作流实例详情查询", method = "GET")
    @HttpRequestLog(value = "工作流实例详情查询")
    @GetMapping("/detail")
    public WorkflowInstanceDetailVO detail(@RequestParam(value = "workflowInstanceId") String workflowInstanceId) {
        return workflowInstanceService.detail(workflowInstanceId);
    }

    @Operation(summary = "工作流节点实例列表查询", method = "POST")
    @HttpRequestLog(value = "工作流节点实例列表查询")
    @PostMapping("/nodeList")
    public List<WorkflowNodeInstanceVO> nodeList(@RequestBody WorkflowNodeInstanceQueryDTO queryDTO) {
        return workflowInstanceService.nodeList(queryDTO);
    }
}
