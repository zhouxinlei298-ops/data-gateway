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
import org.apollo.data.gateway.domain.model.vo.order.OrderWorkflowVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowDTO;

import org.apollo.data.gateway.application.service.order.OrderWorkflowService;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单工作流 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/order-workflow")
@Api(tags = {"订单工作流管理"})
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
    @ApiOperation(value = "订单工作流分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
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
    @ApiOperation(value = "订单工作流列表查询", httpMethod = "POST", response = OrderWorkflowVO.class)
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
    @ApiOperation(value = "订单工作流详情查询", httpMethod = "GET", response = OrderWorkflowVO.class)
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
    @ApiOperation(value = "订单工作流新增", httpMethod = "POST", response = Boolean.class)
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
    @ApiOperation(value = "订单工作流修改", httpMethod = "POST", response = boolean.class)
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
    @ApiOperation(value = "订单工作流删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return orderWorkflowService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return orderWorkflowService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param orderWorkflowDto 订单工作流导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody OrderWorkflowDTO orderWorkflowDto, HttpServletResponse response) {
        orderWorkflowService.exportData(orderWorkflowDto, response);
    }

}
