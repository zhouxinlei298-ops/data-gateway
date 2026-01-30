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
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDTO;

import org.apollo.data.gateway.application.service.order.OrderInstanceTaskService;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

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
     * 订单实例任务分页查询
     *
     * @param current: 当前页
     * @param size: 分页显示数量
     * @param orderInstanceTaskDto: 订单实例任务DTO分页查询对象
     * @return Page<OrderInstanceTask>
     */
    @ApiOperation(value = "订单实例任务分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
        @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
        @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<OrderInstanceTaskVO> orderInstanceTaskPage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody OrderInstanceTaskDTO orderInstanceTaskDto) {
        return orderInstanceTaskService.page(new Page<>(current, size), orderInstanceTaskDto);
    }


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

    /**
     * 订单实例任务详情查询
     *
     * @param id id
     * @return OrderInstanceTaskVO
     */
    @ApiOperation(value = "订单实例任务详情查询", httpMethod = "GET", response = OrderInstanceTaskVO.class)
    @GetMapping("/getById")
    public OrderInstanceTaskVO getOrderInstanceTaskById(@RequestParam(value="id") Long id) {
        return orderInstanceTaskService.getById(id);
    }

    /**
     * 订单实例任务新增
     *
     * @param orderInstanceTaskSaveDTO: 订单实例任务新增DTO
     * @return boolean
     */
    @ApiOperation(value = "订单实例任务新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveOrderInstanceTask(@Validated @RequestBody OrderInstanceTaskSaveDTO orderInstanceTaskSaveDTO) {
        return orderInstanceTaskService.save(orderInstanceTaskSaveDTO);
    }


    /**
     * 订单实例任务修改
     *
     * @param orderInstanceTaskUpdateDTO: 订单实例任务修改DTO
     * @return boolean
     */
    @ApiOperation(value = "订单实例任务修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateOrderInstanceTask(@Validated @RequestBody OrderInstanceTaskUpdateDTO orderInstanceTaskUpdateDTO) {
        return orderInstanceTaskService.updateById(orderInstanceTaskUpdateDTO);
    }


    /**
     * 订单实例任务删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "订单实例任务删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return orderInstanceTaskService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return orderInstanceTaskService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param orderInstanceTaskDto 订单实例任务导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody OrderInstanceTaskDTO orderInstanceTaskDto, HttpServletResponse response) {
        orderInstanceTaskService.exportData(orderInstanceTaskDto,response);
    }

}
