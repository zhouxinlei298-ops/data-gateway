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
import org.apollo.data.gateway.application.service.order.OrderModelMatchService;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.order.OrderModelMatchVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 订单模型匹配 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/order-model-match")
@Tag(name = "订单模型匹配管理")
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
    @Operation(summary = "订单模型匹配分页查询", method="POST")
    @Parameters({
        @Parameter(name = "current", description = "当前页", example = "1"),
        @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "订单模型匹配分页查询")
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
    @Operation(summary = "订单模型匹配列表查询", method="POST")
    @HttpRequestLog(value = "订单模型匹配列表查询")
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
    @Operation(summary = "订单模型匹配详情查询", method="GET")
    @HttpRequestLog(value = "订单模型匹配详情查询")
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
    @Operation(summary = "订单模型匹配新增", method="POST")
    @HttpRequestLog(value = "订单模型匹配新增")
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
    @Operation(summary = "订单模型匹配修改", method="POST")
    @HttpRequestLog(value = "订单模型匹配修改")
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
    @Operation(summary = "订单模型匹配删除", method="DELETE")
    @HttpRequestLog(value = "订单模型匹配删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return orderModelMatchService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @Operation(summary = "Excel导入", method="POST")
    @HttpRequestLog(value = "Excel导入")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return orderModelMatchService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param orderModelMatchDto 订单模型匹配导出DTO
     */
    @Operation(summary = "Excel导出", method="POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody OrderModelMatchDTO orderModelMatchDto, HttpServletResponse response) {
        orderModelMatchService.exportData(orderModelMatchDto,response);
    }

}
