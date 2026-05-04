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
import org.apollo.data.gateway.application.service.order.OrderWorkflowService;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.order.OrderWorkflowVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 订单工作流 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/order-workflow")
@Tag(name = "订单工作流管理")
@RequiredArgsConstructor
public class OrderWorkflowController {

    private final OrderWorkflowService orderWorkflowService;

    /**
     * 订单工作流分页查询
     *
     * @param current:          当前页
     * @param size:             分页显示数量
     * @param orderWorkflowDto: 订单工作流DTO分页查询对象
     * @return Page<OrderWorkflow>
     */
    @Operation(summary = "订单工作流分页查询", method="POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "订单工作流分页查询")
    @PostMapping("/page")
    public Page<OrderWorkflowVO> orderWorkflowPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                   @RequestBody OrderWorkflowDTO orderWorkflowDto) {
        return orderWorkflowService.page(new Page<>(current, size), orderWorkflowDto);
    }


    /**
     * 订单工作流列表查询
     *
     * @param orderWorkflowDto: 订单工作流DTO列表查询对象
     * @return List<OrderWorkflowVO>
     */
    @Operation(summary = "订单工作流列表查询", method="POST")
    @HttpRequestLog(value = "订单工作流列表查询")
    @PostMapping("/list")
    public List<OrderWorkflowVO> orderWorkflowList(@RequestBody OrderWorkflowDTO orderWorkflowDto) {
        return orderWorkflowService.list(orderWorkflowDto);
    }

    /**
     * 订单工作流详情查询
     *
     * @param id id
     * @return OrderWorkflowVO
     */
    @Operation(summary = "订单工作流详情查询", method="GET")
    @HttpRequestLog(value = "订单工作流详情查询")
    @GetMapping("/getById")
    public OrderWorkflowVO getOrderWorkflowById(@RequestParam(value = "id") Long id) {
        return orderWorkflowService.getById(id);
    }

    /**
     * 订单工作流新增
     *
     * @param orderWorkflowSaveDTO: 订单工作流新增DTO
     * @return boolean
     */
    @Operation(summary = "订单工作流新增", method="POST")
    @HttpRequestLog(value = "订单工作流新增")
    @PostMapping("/save")
    public boolean saveOrderWorkflow(@Validated @RequestBody OrderWorkflowSaveDTO orderWorkflowSaveDTO) {
        return orderWorkflowService.save(orderWorkflowSaveDTO);
    }


    /**
     * 订单工作流修改
     *
     * @param orderWorkflowUpdateDTO: 订单工作流修改DTO
     * @return boolean
     */
    @Operation(summary = "订单工作流修改", method="POST")
    @HttpRequestLog(value = "订单工作流修改")
    @PostMapping("/update")
    public boolean updateOrderWorkflow(@Validated @RequestBody OrderWorkflowUpdateDTO orderWorkflowUpdateDTO) {
        return orderWorkflowService.updateById(orderWorkflowUpdateDTO);
    }


    /**
     * 订单工作流删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "订单工作流删除", method="DELETE")
    @HttpRequestLog(value = "订单工作流删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return orderWorkflowService.deleteById(id);
    }

}
