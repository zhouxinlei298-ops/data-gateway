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
import org.apollo.data.gateway.application.service.workflow.WorkflowContextFieldService;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowContextFieldVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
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
 * 工作流上下文字段管理接口。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/workflow-context-field")
@Tag(name = "工作流上下文字段管理")
@RequiredArgsConstructor
public class WorkflowContextFieldController {

    private final WorkflowContextFieldService workflowContextFieldService;

    @Operation(summary = "工作流上下文字段分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "工作流上下文字段分页查询")
    @PostMapping("/page")
    public Page<WorkflowContextFieldVO> page(@RequestParam(value = "current") Integer current,
                                             @RequestParam(value = "size") Integer size,
                                             @RequestBody WorkflowContextFieldDTO dto) {
        return workflowContextFieldService.page(new Page<WorkflowContextField>(current, size), dto);
    }

    @Operation(summary = "工作流上下文字段列表查询", method = "POST")
    @HttpRequestLog(value = "工作流上下文字段列表查询")
    @PostMapping("/list")
    public List<WorkflowContextFieldVO> list(@RequestBody WorkflowContextFieldDTO dto) {
        return workflowContextFieldService.list(dto);
    }

    @Operation(summary = "工作流上下文字段详情查询", method = "GET")
    @HttpRequestLog(value = "工作流上下文字段详情查询")
    @GetMapping("/getById")
    public WorkflowContextFieldVO getById(@RequestParam(value = "id") Long id) {
        return workflowContextFieldService.getById(id);
    }

    @Operation(summary = "工作流上下文字段新增", method = "POST")
    @HttpRequestLog(value = "工作流上下文字段新增")
    @PostMapping("/save")
    public boolean save(@Validated @RequestBody WorkflowContextFieldSaveDTO saveDTO) {
        return workflowContextFieldService.save(saveDTO);
    }

    @Operation(summary = "工作流上下文字段修改", method = "POST")
    @HttpRequestLog(value = "工作流上下文字段修改")
    @PostMapping("/update")
    public boolean update(@Validated @RequestBody WorkflowContextFieldUpdateDTO updateDTO) {
        return workflowContextFieldService.updateById(updateDTO);
    }

    @Operation(summary = "工作流上下文字段删除", method = "DELETE")
    @HttpRequestLog(value = "工作流上下文字段删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return workflowContextFieldService.deleteById(id);
    }
}
