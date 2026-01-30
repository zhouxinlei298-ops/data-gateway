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
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceDTO;

import org.apollo.data.gateway.application.service.order.OrderInstanceService;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单实例 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/order-instance")
@Api(tags = {"订单实例管理"})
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
    @ApiOperation(value = "订单实例分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<OrderInstanceVO> orderInstancePage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                   @RequestBody OrderInstanceDTO orderInstanceDto) {
        return orderInstanceService.page(new Page<>(current, size), orderInstanceDto);
    }


    /**
     * 订单实例列表查询
     *
     * @param orderInstanceDto: 订单实例DTO列表查询对象
     * @return List<OrderInstanceVO>
     */
    @ApiOperation(value = "订单实例列表查询", httpMethod = "POST", response = OrderInstanceVO.class)
    @PostMapping("/list")
    public List<OrderInstanceVO> orderInstanceList(@RequestBody OrderInstanceDTO orderInstanceDto) {
        return orderInstanceService.list(orderInstanceDto);
    }

    /**
     * 订单实例详情查询
     *
     * @param id id
     * @return OrderInstanceVO
     */
    @ApiOperation(value = "订单实例详情查询", httpMethod = "GET", response = OrderInstanceVO.class)
    @GetMapping("/getById")
    public OrderInstanceVO getOrderInstanceById(@RequestParam(value = "id") Long id) {
        return orderInstanceService.getById(id);
    }

    /**
     * 订单实例新增
     *
     * @param orderInstanceSaveDTO: 订单实例新增DTO
     * @return boolean
     */
    @ApiOperation(value = "订单实例新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveOrderInstance(@Validated @RequestBody OrderInstanceSaveDTO orderInstanceSaveDTO) {
        return orderInstanceService.save(orderInstanceSaveDTO);
    }


    /**
     * 订单实例修改
     *
     * @param orderInstanceUpdateDTO: 订单实例修改DTO
     * @return boolean
     */
    @ApiOperation(value = "订单实例修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateOrderInstance(@Validated @RequestBody OrderInstanceUpdateDTO orderInstanceUpdateDTO) {
        return orderInstanceService.updateById(orderInstanceUpdateDTO);
    }


    /**
     * 订单实例删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "订单实例删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return orderInstanceService.deleteById(id);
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
        return orderInstanceService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param orderInstanceDto 订单实例导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody OrderInstanceDTO orderInstanceDto, HttpServletResponse response) {
        orderInstanceService.exportData(orderInstanceDto, response);
    }

}
