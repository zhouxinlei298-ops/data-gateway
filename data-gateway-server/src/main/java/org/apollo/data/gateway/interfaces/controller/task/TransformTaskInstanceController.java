package org.apollo.data.gateway.interfaces.controller.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.web.annotation.ResponseResult;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.task.TaskInstanceExecuteService;
import org.apollo.data.gateway.application.service.task.TransformTaskDailyStatsService;
import org.apollo.data.gateway.application.service.task.TransformTaskInstanceService;
import org.apollo.data.gateway.domain.model.dto.task.TaskInstanceExecuteDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceQueryDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 数据转换任务实例 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/transform-task-instance")
@Tag(name = "数据转换任务实例管理")
@RequiredArgsConstructor
public class TransformTaskInstanceController {

    private final TransformTaskInstanceService transformTaskInstanceService;
    private final TaskInstanceExecuteService taskInstanceExecuteService;
    private final TransformTaskDailyStatsService transformTaskDailyStatsService;

    /**
     * 数据转换任务实例分页查询
     *
     * @param current:                  当前页
     * @param size:                     分页显示数量
     * @param instanceQueryDto: 数据转换任务实例DTO分页查询对象
     * @return Page<TransformTaskInstance>
     */
    @Operation(summary = "数据转换任务实例分页查询", method="POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "数据转换任务实例分页查询")
    @PostMapping("/page")
    public Page<TransformTaskInstanceVO> transformTaskInstancePage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                                   @RequestBody TransformTaskInstanceQueryDTO instanceQueryDto) {
        return transformTaskInstanceService.page(new Page<>(current, size), instanceQueryDto);
    }

    /**
     * 数据转换任务实例详情查询
     *
     * @param id id
     * @return TransformTaskInstanceVO
     */
    @Operation(summary = "数据转换任务实例详情查询", method="GET")
    @HttpRequestLog(value = "数据转换任务实例详情查询")
    @GetMapping("/getById")
    public TransformTaskInstanceVO getTransformTaskInstanceById(@RequestParam(value = "id") Long id) {
        return transformTaskInstanceService.getById(id);
    }

    /**
     * 数据转换任务实例新增
     *
     * @param transformTaskInstanceSaveDTO: 数据转换任务实例新增DTO
     * @return boolean
     */
    @Operation(summary = "数据转换任务实例新增", method="POST")
    @HttpRequestLog(value = "数据转换任务实例新增")
    @PostMapping("/save")
    public boolean saveTransformTaskInstance(@Validated @RequestBody TransformTaskInstanceSaveDTO transformTaskInstanceSaveDTO) {
        return transformTaskInstanceService.save(transformTaskInstanceSaveDTO);
    }


    /**
     * 数据转换任务实例修改
     *
     * @param transformTaskInstanceUpdateDTO: 数据转换任务实例修改DTO
     * @return boolean
     */
    @Operation(summary = "数据转换任务实例修改", method="POST")
    @HttpRequestLog(value = "数据转换任务实例修改")
    @PostMapping("/update")
    public boolean updateTransformTaskInstance(@Validated @RequestBody TransformTaskInstanceUpdateDTO transformTaskInstanceUpdateDTO) {
        return transformTaskInstanceService.updateById(transformTaskInstanceUpdateDTO);
    }


    /**
     * 数据转换任务实例删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "数据转换任务实例删除", method="DELETE")
    @HttpRequestLog(value = "数据转换任务实例删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return transformTaskInstanceService.deleteById(id);
    }

    @Operation(summary = "执行任务实例", method="POST")
    @HttpRequestLog(value = "执行任务实例")
    @PostMapping("/executeData")
        public R<Boolean> executeData(@Validated @RequestBody TaskInstanceExecuteDTO executeDataDto) {
        return taskInstanceExecuteService.executeData(executeDataDto);
    }

    @Operation(summary = "查询存在任务统计数据的日期集合", method="GET")
    @HttpRequestLog(value = "查询存在任务统计数据的日期集合")
    @GetMapping("/statDates")
    public List<LocalDate> listStatDates() {
        return transformTaskDailyStatsService.listDistinctStatDates();
    }

}
