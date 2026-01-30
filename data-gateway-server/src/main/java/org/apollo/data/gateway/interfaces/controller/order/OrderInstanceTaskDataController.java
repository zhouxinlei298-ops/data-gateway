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
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskDataVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataDTO;

import org.apollo.data.gateway.application.service.order.OrderInstanceTaskDataService;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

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


    /**
     * 订单实例任务数据列表查询
     *
     * @param orderInstanceTaskDataDto: 订单实例任务数据DTO列表查询对象
     * @return List<OrderInstanceTaskDataVO>
     */
    @ApiOperation(value = "订单实例任务数据列表查询", httpMethod = "POST", response = OrderInstanceTaskDataVO.class)
    @PostMapping("/list")
    public List<OrderInstanceTaskDataVO> orderInstanceTaskDataList(@RequestBody OrderInstanceTaskDataDTO orderInstanceTaskDataDto) {
        return orderInstanceTaskDataService.list(orderInstanceTaskDataDto);
    }

    /**
     * 订单实例任务数据详情查询
     *
     * @param id id
     * @return OrderInstanceTaskDataVO
     */
    @ApiOperation(value = "订单实例任务数据详情查询", httpMethod = "GET", response = OrderInstanceTaskDataVO.class)
    @GetMapping("/getById")
    public OrderInstanceTaskDataVO getOrderInstanceTaskDataById(@RequestParam(value="id") Long id) {
        return orderInstanceTaskDataService.getById(id);
    }

    /**
     * 订单实例任务数据新增
     *
     * @param orderInstanceTaskDataSaveDTO: 订单实例任务数据新增DTO
     * @return boolean
     */
    @ApiOperation(value = "订单实例任务数据新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveOrderInstanceTaskData(@Validated @RequestBody OrderInstanceTaskDataSaveDTO orderInstanceTaskDataSaveDTO) {
        return orderInstanceTaskDataService.save(orderInstanceTaskDataSaveDTO);
    }


    /**
     * 订单实例任务数据修改
     *
     * @param orderInstanceTaskDataUpdateDTO: 订单实例任务数据修改DTO
     * @return boolean
     */
    @ApiOperation(value = "订单实例任务数据修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateOrderInstanceTaskData(@Validated @RequestBody OrderInstanceTaskDataUpdateDTO orderInstanceTaskDataUpdateDTO) {
        return orderInstanceTaskDataService.updateById(orderInstanceTaskDataUpdateDTO);
    }


    /**
     * 订单实例任务数据删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "订单实例任务数据删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return orderInstanceTaskDataService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return orderInstanceTaskDataService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param orderInstanceTaskDataDto 订单实例任务数据导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody OrderInstanceTaskDataDTO orderInstanceTaskDataDto, HttpServletResponse response) {
        orderInstanceTaskDataService.exportData(orderInstanceTaskDataDto,response);
    }

}
