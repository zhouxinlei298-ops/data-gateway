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
import org.apollo.data.gateway.domain.model.vo.order.OrderModelMatchVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchDTO;

import org.apollo.data.gateway.application.service.order.OrderModelMatchService;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 订单模型匹配 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/order-model-match")
@Api(tags = {"订单模型匹配管理"})
@RequiredArgsConstructor
public class OrderModelMatchController {

    private final OrderModelMatchService orderModelMatchService;

    /**
     * 订单模型匹配分页查询
     *
     * @param current: 当前页
     * @param size: 分页显示数量
     * @param orderModelMatchDto: 订单模型匹配DTO分页查询对象
     * @return Page<OrderModelMatch>
     */
    @ApiOperation(value = "订单模型匹配分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
        @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
        @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<OrderModelMatchVO> orderModelMatchPage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody OrderModelMatchDTO orderModelMatchDto) {
        return orderModelMatchService.page(new Page<>(current, size), orderModelMatchDto);
    }


    /**
     * 订单模型匹配列表查询
     *
     * @param orderModelMatchDto: 订单模型匹配DTO列表查询对象
     * @return List<OrderModelMatchVO>
     */
    @ApiOperation(value = "订单模型匹配列表查询", httpMethod = "POST", response = OrderModelMatchVO.class)
    @PostMapping("/list")
    public List<OrderModelMatchVO> orderModelMatchList(@RequestBody OrderModelMatchDTO orderModelMatchDto) {
        return orderModelMatchService.list(orderModelMatchDto);
    }

    /**
     * 订单模型匹配详情查询
     *
     * @param id id
     * @return OrderModelMatchVO
     */
    @ApiOperation(value = "订单模型匹配详情查询", httpMethod = "GET", response = OrderModelMatchVO.class)
    @GetMapping("/getById")
    public OrderModelMatchVO getOrderModelMatchById(@RequestParam(value="id") Long id) {
        return orderModelMatchService.getById(id);
    }

    /**
     * 订单模型匹配新增
     *
     * @param orderModelMatchSaveDTO: 订单模型匹配新增DTO
     * @return boolean
     */
    @ApiOperation(value = "订单模型匹配新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveOrderModelMatch(@Validated @RequestBody OrderModelMatchSaveDTO orderModelMatchSaveDTO) {
        return orderModelMatchService.save(orderModelMatchSaveDTO);
    }


    /**
     * 订单模型匹配修改
     *
     * @param orderModelMatchUpdateDTO: 订单模型匹配修改DTO
     * @return boolean
     */
    @ApiOperation(value = "订单模型匹配修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateOrderModelMatch(@Validated @RequestBody OrderModelMatchUpdateDTO orderModelMatchUpdateDTO) {
        return orderModelMatchService.updateById(orderModelMatchUpdateDTO);
    }


    /**
     * 订单模型匹配删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "订单模型匹配删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return orderModelMatchService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return orderModelMatchService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param orderModelMatchDto 订单模型匹配导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody OrderModelMatchDTO orderModelMatchDto, HttpServletResponse response) {
        orderModelMatchService.exportData(orderModelMatchDto,response);
    }

}
