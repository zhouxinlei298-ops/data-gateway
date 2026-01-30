package org.apollo.data.gateway.interfaces.controller.order;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.phoenix.annotation.response.Response;

import org.springframework.validation.annotation.Validated;
import io.swagger.annotations.Api;
import org.apollo.data.gateway.domain.model.vo.order.OrderWorkflowTaskVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowTaskDTO;

import org.apollo.data.gateway.application.service.order.OrderWorkflowTaskService;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单工作流任务 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/order-workflow-task")
@Api(tags = {"订单工作流任务管理"})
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
    @ApiOperation(value = "订单工作流任务分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
        @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
        @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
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
    @ApiOperation(value = "订单工作流任务列表查询", httpMethod = "POST", response = OrderWorkflowTaskVO.class)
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
    @ApiOperation(value = "订单工作流任务详情查询", httpMethod = "GET", response = OrderWorkflowTaskVO.class)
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
    @ApiOperation(value = "订单工作流任务新增", httpMethod = "POST", response = Boolean.class)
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
    @ApiOperation(value = "订单工作流任务修改", httpMethod = "POST", response = boolean.class)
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
    @ApiOperation(value = "订单工作流任务删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return orderWorkflowTaskService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return orderWorkflowTaskService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param orderWorkflowTaskDto 订单工作流任务导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody OrderWorkflowTaskDTO orderWorkflowTaskDto, HttpServletResponse response) {
        orderWorkflowTaskService.exportData(orderWorkflowTaskDto,response);
    }

}
