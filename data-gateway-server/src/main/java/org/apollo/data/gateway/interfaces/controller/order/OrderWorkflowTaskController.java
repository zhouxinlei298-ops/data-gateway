package org.apollo.data.gateway.interfaces.controller.order;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.web.annotation.ResponseResult;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.order.OrderWorkflowTaskService;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.order.OrderWorkflowTaskVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 订单工作流任务 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/order-workflow-task")
@Tag(name = "订单工作流任务管理")
@RequiredArgsConstructor
public class OrderWorkflowTaskController {

    private final OrderWorkflowTaskService orderWorkflowTaskService;

    /**
     * 订单工作流任务分页查询
     *
     * @param current: 当前页
     * @param size: 分页显示数量
     * @param orderWorkflowTaskDto: 订单工作流任务DTO分页查询对象
     * @return Page<OrderWorkflowTask>
     */
    @Operation(summary = "订单工作流任务分页查询", method="POST")
    @Parameters({
        @Parameter(name = "current", description = "当前页", example = "1"),
        @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "订单工作流任务分页查询")
    @PostMapping("/page")
    public Page<OrderWorkflowTaskVO> orderWorkflowTaskPage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody OrderWorkflowTaskDTO orderWorkflowTaskDto) {
        return orderWorkflowTaskService.page(new Page<>(current, size), orderWorkflowTaskDto);
    }


    /**
     * 订单工作流任务列表查询
     *
     * @param orderWorkflowTaskDto: 订单工作流任务DTO列表查询对象
     * @return List<OrderWorkflowTaskVO>
     */
    @Operation(summary = "订单工作流任务列表查询", method="POST")
    @HttpRequestLog(value = "订单工作流任务列表查询")
    @PostMapping("/list")
    public List<OrderWorkflowTaskVO> orderWorkflowTaskList(@RequestBody OrderWorkflowTaskDTO orderWorkflowTaskDto) {
        return orderWorkflowTaskService.list(orderWorkflowTaskDto);
    }

    /**
     * 订单工作流任务详情查询
     *
     * @param id id
     * @return OrderWorkflowTaskVO
     */
    @Operation(summary = "订单工作流任务详情查询", method="GET")
    @HttpRequestLog(value = "订单工作流任务详情查询")
    @GetMapping("/getById")
    public OrderWorkflowTaskVO getOrderWorkflowTaskById(@RequestParam(value="id") Long id) {
        return orderWorkflowTaskService.getById(id);
    }

    /**
     * 订单工作流任务新增
     *
     * @param orderWorkflowTaskSaveDTO: 订单工作流任务新增DTO
     * @return boolean
     */
    @Operation(summary = "订单工作流任务新增", method="POST")
    @HttpRequestLog(value = "订单工作流任务新增")
    @PostMapping("/save")
    public boolean saveOrderWorkflowTask(@Validated @RequestBody OrderWorkflowTaskSaveDTO orderWorkflowTaskSaveDTO) {
        return orderWorkflowTaskService.save(orderWorkflowTaskSaveDTO);
    }


    /**
     * 订单工作流任务修改
     *
     * @param orderWorkflowTaskUpdateDTO: 订单工作流任务修改DTO
     * @return boolean
     */
    @Operation(summary = "订单工作流任务修改", method="POST")
    @HttpRequestLog(value = "订单工作流任务修改")
    @PostMapping("/update")
    public boolean updateOrderWorkflowTask(@Validated @RequestBody OrderWorkflowTaskUpdateDTO orderWorkflowTaskUpdateDTO) {
        return orderWorkflowTaskService.updateById(orderWorkflowTaskUpdateDTO);
    }


    /**
     * 订单工作流任务删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "订单工作流任务删除", method="DELETE")
    @HttpRequestLog(value = "订单工作流任务删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return orderWorkflowTaskService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @Operation(summary = "Excel导入", method="POST")
    @HttpRequestLog(value = "Excel导入")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return orderWorkflowTaskService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param orderWorkflowTaskDto 订单工作流任务导出DTO
     */
    @Operation(summary = "Excel导出", method="POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody OrderWorkflowTaskDTO orderWorkflowTaskDto, HttpServletResponse response) {
        orderWorkflowTaskService.exportData(orderWorkflowTaskDto,response);
    }

}
