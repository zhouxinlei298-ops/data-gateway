package org.apollo.data.gateway.interfaces.controller.order;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.phoenix.annotation.response.Response;

import io.swagger.annotations.Api;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskDataVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataDTO;

import org.apollo.data.gateway.application.service.order.OrderInstanceTaskDataService;

/**
 * <p>
 * 订单实例任务数据 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/order-instance-task-data")
@Api(tags = {"订单实例任务数据管理"})
@RequiredArgsConstructor
public class OrderInstanceTaskDataController {

    private final OrderInstanceTaskDataService orderInstanceTaskDataService;

    /**
     * 订单实例任务数据分页查询
     *
     * @param current: 当前页
     * @param size: 分页显示数量
     * @param orderInstanceTaskDataDto: 订单实例任务数据DTO分页查询对象
     * @return Page<OrderInstanceTaskData>
     */
    @ApiOperation(value = "订单实例任务数据分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
        @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
        @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<OrderInstanceTaskDataVO> orderInstanceTaskDataPage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody OrderInstanceTaskDataDTO orderInstanceTaskDataDto) {
        return orderInstanceTaskDataService.page(new Page<>(current, size), orderInstanceTaskDataDto);
    }

}
