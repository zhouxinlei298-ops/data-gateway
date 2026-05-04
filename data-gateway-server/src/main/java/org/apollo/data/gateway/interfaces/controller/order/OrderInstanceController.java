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
import org.apollo.data.gateway.application.service.order.OrderInstanceService;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceDTO;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceVO;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 订单实例 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/order-instance")
@Tag(name = "订单实例管理")
@RequiredArgsConstructor
public class OrderInstanceController {

    private final OrderInstanceService orderInstanceService;

    /**
     * 订单实例分页查询
     *
     * @param current:          当前页
     * @param size:             分页显示数量
     * @param orderInstanceDto: 订单实例DTO分页查询对象
     * @return Page<OrderInstance>
     */
    @Operation(summary = "订单实例分页查询", method="POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "订单实例分页查询")
    @PostMapping("/page")
    public Page<OrderInstanceVO> orderInstancePage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                   @RequestBody OrderInstanceDTO orderInstanceDto) {
        return orderInstanceService.page(new Page<>(current, size), orderInstanceDto);
    }

    /**
     * 订单实例详情查询
     *
     * @param id id
     * @return OrderInstanceVO
     */
    @Operation(summary = "订单实例详情查询", method="GET")
    @HttpRequestLog(value = "订单实例详情查询")
    @GetMapping("/getById")
    public OrderInstanceVO getOrderInstanceById(@RequestParam(value = "id") Long id) {
        return orderInstanceService.getById(id);
    }

    /**
     * 订单实例删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "订单实例删除", method="DELETE")
    @HttpRequestLog(value = "订单实例删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return orderInstanceService.deleteById(id);
    }

    /**
     * Excel导出
     *
     * @param orderInstanceDto 订单实例导出DTO
     */
    @Operation(summary = "Excel导出", method="POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody OrderInstanceDTO orderInstanceDto, HttpServletResponse response) {
        orderInstanceService.exportData(orderInstanceDto, response);
    }

}
