package org.apollo.data.gateway.domain.service.order;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflow;
import org.apollo.data.gateway.domain.repository.order.OrderWorkflowRepository;
import org.apollo.data.gateway.application.service.order.OrderWorkflowService;
import org.apollo.data.gateway.domain.convert.OrderWorkflowConvert;
import org.apollo.data.gateway.domain.model.vo.order.OrderWorkflowVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderWorkflowDTO;
import org.apache.commons.lang3.ObjectUtils;
import org.phoenix.core.support.ArgumentAssert;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 订单工作流 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderWorkflowServiceImpl implements OrderWorkflowService {

    private final OrderWorkflowRepository orderWorkflowRepository;
    private final ApiModelRepository apiModelRepository;

    /**
     * 分页条件查询
     *
     * @param orderWorkflowDto: 订单工作流DTO对象
     * @param page:             分页入参
     * @return Page<OrderWorkflowVO>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    @Override
    public Page<OrderWorkflowVO> page(Page<OrderWorkflow> page, OrderWorkflowDTO orderWorkflowDto) {
        queryPageCheck(orderWorkflowDto);
        OrderWorkflow orderWorkflow = convertPageQueryOrderWorkflow(orderWorkflowDto);
        QueryWrapper<OrderWorkflow> queryWrapper = new QueryWrapper<>(orderWorkflow);
        buildPageQueryWrapper(orderWorkflow, queryWrapper);
        Page<OrderWorkflow> orderWorkflowPage = orderWorkflowRepository.page(page, queryWrapper);
        return assignment(convertOrderWorkflowVoPage(orderWorkflowPage));
    }

    /**
     * 分页条件检查
     *
     * @param orderWorkflowDto: 订单工作流DTO对象
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private void queryPageCheck(OrderWorkflowDTO orderWorkflowDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param orderWorkflowDto: 订单工作流DTO对象
     * @return OrderWorkflow
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private OrderWorkflow convertPageQueryOrderWorkflow(OrderWorkflowDTO orderWorkflowDto) {
        return OrderWorkflowConvert.INSTANCE.convertOrderWorkflow(orderWorkflowDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param orderWorkflow: 订单工作流
     * @param queryWrapper:  查询Wrapper
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private void buildPageQueryWrapper(OrderWorkflow orderWorkflow, QueryWrapper<OrderWorkflow> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param orderWorkflowVOPage: 分页显示VO
     * @return Page<OrderWorkflow>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private Page<OrderWorkflowVO> assignment(Page<OrderWorkflowVO> orderWorkflowVOPage) {
        orderWorkflowVOPage.getRecords().forEach(orderWorkflowVO -> {
        });
        return orderWorkflowVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<OrderWorkflow>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private Page<OrderWorkflowVO> convertOrderWorkflowVoPage(Page<OrderWorkflow> page) {
        return OrderWorkflowConvert.INSTANCE.convertOrderWorkflowVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param orderWorkflowDto: 订单工作流DTO对象
     * @return List<OrderWorkflowVO>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    @Override
    public List<OrderWorkflowVO> list(OrderWorkflowDTO orderWorkflowDto) {
        queryListCheck(orderWorkflowDto);
        OrderWorkflow orderWorkflow = convertOrderWorkflowListQuery(orderWorkflowDto);
        QueryWrapper<OrderWorkflow> queryWrapper = new QueryWrapper<>(orderWorkflow);
        buildListQueryWrapper(orderWorkflow, queryWrapper);
        List<OrderWorkflow> orderWorkflowList = orderWorkflowRepository.list(queryWrapper);
        List<OrderWorkflowVO> orderWorkflowVoList = convertOrderWorkflowVoList(orderWorkflowList);
        return assignment(orderWorkflowVoList);
    }

    /**
     * 集合条件检查
     *
     * @param orderWorkflowDto: 订单工作流DTO对象
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private void queryListCheck(OrderWorkflowDTO orderWorkflowDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param orderWorkflowDto: 订单工作流DTO对象
     * @return Page<OrderWorkflow>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private OrderWorkflow convertOrderWorkflowListQuery(OrderWorkflowDTO orderWorkflowDto) {
        return OrderWorkflowConvert.INSTANCE.convertOrderWorkflow(orderWorkflowDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param orderWorkflow: 订单工作流
     * @param queryWrapper:  查询Wrapper
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private void buildListQueryWrapper(OrderWorkflow orderWorkflow, QueryWrapper<OrderWorkflow> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param orderWorkflowList: 订单工作流列表
     * @return List<OrderWorkflowVO>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    public List<OrderWorkflowVO> convertOrderWorkflowVoList(List<OrderWorkflow> orderWorkflowList) {
        return OrderWorkflowConvert.INSTANCE.convertOrderWorkflowVoList(orderWorkflowList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param orderWorkflowVoList: 订单工作流VO列表
     * @return List<OrderWorkflow>
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private List<OrderWorkflowVO> assignment(List<OrderWorkflowVO> orderWorkflowVoList) {
        orderWorkflowVoList.forEach(orderWorkflowVO -> {
        });
        return orderWorkflowVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return OrderWorkflowVO
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    @Override
    public OrderWorkflowVO getById(Long id) {
        OrderWorkflow orderWorkflow = orderWorkflowRepository.getById(id);
        OrderWorkflowVO orderWorkflowVo = convertOrderWorkflowVo(orderWorkflow);
        return assignment(orderWorkflowVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param orderWorkflow: 订单工作流
     * @return OrderWorkflowVO
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private OrderWorkflowVO convertOrderWorkflowVo(OrderWorkflow orderWorkflow) {
        return OrderWorkflowConvert.INSTANCE.convertOrderWorkflowVo(orderWorkflow);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param orderWorkflowVO: 订单工作流VO
     * @return OrderWorkflow
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private OrderWorkflowVO assignment(OrderWorkflowVO orderWorkflowVO) {
        return orderWorkflowVO;
    }

    /**
     * 新增订单工作流
     *
     * @param orderWorkflowSaveDto 订单工作流新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(OrderWorkflowSaveDTO orderWorkflowSaveDto) {
        saveCheck(orderWorkflowSaveDto);
        OrderWorkflow orderWorkflow = convertOrderWorkflowSaveModel(orderWorkflowSaveDto);
        return orderWorkflowRepository.save(orderWorkflow);
    }

    /**
     * 保存检查
     *
     * @param orderWorkflowSaveDto: 订单工作流保存Dto
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private void saveCheck(OrderWorkflowSaveDTO orderWorkflowSaveDto) {
        String subjectModelCode = orderWorkflowSaveDto.getSubjectModelCode();
        long count = orderWorkflowRepository.count(new LambdaQueryWrapper<OrderWorkflow>()
                .eq(OrderWorkflow::getSubjectModelCode, subjectModelCode));
        ArgumentAssert.isFalse(count > 0, "工作流主模型编码不能重复");
        ApiModelInfo apiModelInfo = apiModelRepository.getOne(new LambdaQueryWrapper<ApiModelInfo>()
                .eq(ApiModelInfo::getCode, subjectModelCode)
                .last("limit 1"));
        ArgumentAssert.notNull(apiModelInfo, "API模型为空");
        orderWorkflowSaveDto.setSubjectModelName(apiModelInfo.getName());
    }

    /**
     * 新增模型转换
     *
     * @param orderWorkflowSaveDto: 订单工作流保存Dto
     * @return OrderWorkflow
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private OrderWorkflow convertOrderWorkflowSaveModel(OrderWorkflowSaveDTO orderWorkflowSaveDto) {
        return OrderWorkflowConvert.INSTANCE.convertOrderWorkflow(orderWorkflowSaveDto);
    }

    /**
     * 修改订单工作流
     *
     * @param orderWorkflowUpdateDto 订单工作流修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(OrderWorkflowUpdateDTO orderWorkflowUpdateDto) {
        updateCheck(orderWorkflowUpdateDto);
        OrderWorkflow orderWorkflow = convertUpdateOrderWorkflowModel(orderWorkflowUpdateDto);
        LambdaUpdateWrapper<OrderWorkflow> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(orderWorkflow, lambdaUpdateWrapper);
        OrderWorkflow originalOrderWorkflow = orderWorkflowRepository.getById(orderWorkflowUpdateDto.getId());
        orderWorkflowRepository.clearOrderWorkflowCache(originalOrderWorkflow.getSubjectModelCode());
        return orderWorkflowRepository.update(orderWorkflow, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param orderWorkflowUpdateDto: 订单工作流更新对象
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private void updateCheck(OrderWorkflowUpdateDTO orderWorkflowUpdateDto) {
        String subjectModelCode = orderWorkflowUpdateDto.getSubjectModelCode();
        long count = orderWorkflowRepository.count(new LambdaQueryWrapper<OrderWorkflow>()
                .eq(OrderWorkflow::getSubjectModelCode, subjectModelCode)
                .ne(OrderWorkflow::getId, orderWorkflowUpdateDto.getId()));
        ArgumentAssert.isFalse(count > 0, "工作流主模型编码不能重复");
        ApiModelInfo apiModelInfo = apiModelRepository.getOne(new LambdaQueryWrapper<ApiModelInfo>()
                .eq(ApiModelInfo::getCode, subjectModelCode)
                .last("limit 1"));
        ArgumentAssert.notNull(apiModelInfo, "API模型为空");
        orderWorkflowUpdateDto.setSubjectModelName(apiModelInfo.getName());
    }

    /**
     * 构建修改条件
     *
     * @param orderWorkflow: 订单工作流
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    private void buildUpdateWrapper(OrderWorkflow orderWorkflow, LambdaUpdateWrapper<OrderWorkflow> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(OrderWorkflow::getId, orderWorkflow.getId());
    }

    /**
     * 修改模型转换
     *
     * @param orderWorkflowUpdateDto: 订单工作流更新对象
     * @return OrderWorkflow
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    public OrderWorkflow convertUpdateOrderWorkflowModel(OrderWorkflowUpdateDTO orderWorkflowUpdateDto) {
        ArgumentAssert.notNull(orderWorkflowUpdateDto.getId(), "id不能为空");
        return OrderWorkflowConvert.INSTANCE.convertOrderWorkflow(orderWorkflowUpdateDto);
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2026-01-28 15:35:16
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        OrderWorkflow orderWorkflow = orderWorkflowRepository.getById(id);
        orderWorkflowRepository.clearOrderWorkflowCache(orderWorkflow.getSubjectModelCode());
        return orderWorkflowRepository.removeById(id);
    }

}

