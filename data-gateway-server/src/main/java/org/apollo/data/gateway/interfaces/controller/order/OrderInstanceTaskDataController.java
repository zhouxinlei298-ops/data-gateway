package org.apollo.data.gateway.interfaces.controller.order;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.web.annotation.ResponseResult;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.order.OrderInstanceTaskDataService;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataDTO;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskDataVO;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 订单实例任务数据 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/order-instance-task-data")
@Tag(name = "订单实例任务数据管理")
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
    @Operation(summary = "订单实例任务数据分页查询", method="POST")
    @Parameters({
        @Parameter(name = "current", description = "当前页", example = "1"),
        @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "订单实例任务数据分页查询")
    @PostMapping("/page")
    public Page<OrderInstanceTaskDataVO> orderInstanceTaskDataPage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody OrderInstanceTaskDataDTO orderInstanceTaskDataDto) {
        return orderInstanceTaskDataService.page(new Page<>(current, size), orderInstanceTaskDataDto);
    }

}
