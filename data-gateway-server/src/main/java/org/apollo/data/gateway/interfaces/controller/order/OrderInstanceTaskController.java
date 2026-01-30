package org.apollo.data.gateway.interfaces.controller.order;

import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.phoenix.annotation.response.Response;

import io.swagger.annotations.Api;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDTO;

import org.apollo.data.gateway.application.service.order.OrderInstanceTaskService;

/**
 * <p>
 * 订单实例任务 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/order-instance-task")
@Api(tags = {"订单实例任务管理"})
@RequiredArgsConstructor
public class OrderInstanceTaskController {

    private final OrderInstanceTaskService orderInstanceTaskService;

    /**
     * 订单实例任务列表查询
     *
     * @param orderInstanceTaskDto: 订单实例任务DTO列表查询对象
     * @return List<OrderInstanceTaskVO>
     */
    @ApiOperation(value = "订单实例任务列表查询", httpMethod = "POST", response = OrderInstanceTaskVO.class)
    @PostMapping("/list")
    public List<OrderInstanceTaskVO> orderInstanceTaskList(@RequestBody OrderInstanceTaskDTO orderInstanceTaskDto) {
        return orderInstanceTaskService.list(orderInstanceTaskDto);
    }

}
