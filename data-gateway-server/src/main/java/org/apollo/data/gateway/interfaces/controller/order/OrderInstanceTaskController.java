package org.apollo.data.gateway.interfaces.controller.order;


import com.github.sparkzxl.web.annotation.ResponseResult;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.order.OrderInstanceTaskService;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDTO;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p>
 * 订单实例任务 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/order-instance-task")
@Tag(name = "订单实例任务管理")
@RequiredArgsConstructor
public class OrderInstanceTaskController {

    private final OrderInstanceTaskService orderInstanceTaskService;

    /**
     * 订单实例任务列表查询
     *
     * @param orderInstanceTaskDto: 订单实例任务DTO列表查询对象
     * @return List<OrderInstanceTaskVO>
     */
    @Operation(summary = "订单实例任务列表查询", method= "POST")
    @HttpRequestLog(value = "订单实例任务列表查询")
    @PostMapping("/list")
    public List<OrderInstanceTaskVO> orderInstanceTaskList(@RequestBody OrderInstanceTaskDTO orderInstanceTaskDto) {
        return orderInstanceTaskService.list(orderInstanceTaskDto);
    }

}
