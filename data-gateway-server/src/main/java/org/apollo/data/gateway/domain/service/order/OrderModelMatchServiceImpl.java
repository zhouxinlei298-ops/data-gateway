package org.apollo.data.gateway.domain.service.order;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.order.OrderModelMatch;
import org.apollo.data.gateway.domain.repository.order.OrderModelMatchRepository;
import org.apollo.data.gateway.application.service.order.OrderModelMatchService;
import org.apollo.data.gateway.domain.convert.OrderModelMatchConvert;
import org.apollo.data.gateway.domain.model.vo.order.OrderModelMatchVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.order.OrderModelMatchDTO;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflow;
import com.github.sparkzxl.core.util.ArgumentAssert;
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

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 订单模型匹配 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderModelMatchServiceImpl implements OrderModelMatchService {

    private final OrderModelMatchRepository orderModelMatchRepository;
    private final ApiModelRepository apiModelRepository;

    /**
     * 分页条件查询
     *
     * @param orderModelMatchDto: 订单模型匹配DTO对象
     * @param page:               分页入参
     * @return Page<OrderModelMatchVO>
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    @Override
    public Page<OrderModelMatchVO> page(Page<OrderModelMatch> page, OrderModelMatchDTO orderModelMatchDto) {
        queryPageCheck(orderModelMatchDto);
        OrderModelMatch orderModelMatch = convertPageQueryOrderModelMatch(orderModelMatchDto);
        QueryWrapper<OrderModelMatch> queryWrapper = new QueryWrapper<>(orderModelMatch);
        buildPageQueryWrapper(orderModelMatch, queryWrapper);
        Page<OrderModelMatch> orderModelMatchPage = orderModelMatchRepository.page(page, queryWrapper);
        return assignment(convertOrderModelMatchVoPage(orderModelMatchPage));
    }

    /**
     * 分页条件检查
     *
     * @param orderModelMatchDto: 订单模型匹配DTO对象
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private void queryPageCheck(OrderModelMatchDTO orderModelMatchDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param orderModelMatchDto: 订单模型匹配DTO对象
     * @return OrderModelMatch
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private OrderModelMatch convertPageQueryOrderModelMatch(OrderModelMatchDTO orderModelMatchDto) {
        return OrderModelMatchConvert.INSTANCE.convertOrderModelMatch(orderModelMatchDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param orderModelMatch: 订单模型匹配
     * @param queryWrapper:    查询Wrapper
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private void buildPageQueryWrapper(OrderModelMatch orderModelMatch, QueryWrapper<OrderModelMatch> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param orderModelMatchVOPage: 分页显示VO
     * @return Page<OrderModelMatch>
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private Page<OrderModelMatchVO> assignment(Page<OrderModelMatchVO> orderModelMatchVOPage) {
        orderModelMatchVOPage.getRecords().forEach(orderModelMatchVO -> {
        });
        return orderModelMatchVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<OrderModelMatch>
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private Page<OrderModelMatchVO> convertOrderModelMatchVoPage(Page<OrderModelMatch> page) {
        return OrderModelMatchConvert.INSTANCE.convertOrderModelMatchVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param orderModelMatchDto: 订单模型匹配DTO对象
     * @return List<OrderModelMatchVO>
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    @Override
    public List<OrderModelMatchVO> list(OrderModelMatchDTO orderModelMatchDto) {
        queryListCheck(orderModelMatchDto);
        OrderModelMatch orderModelMatch = convertOrderModelMatchListQuery(orderModelMatchDto);
        QueryWrapper<OrderModelMatch> queryWrapper = new QueryWrapper<>(orderModelMatch);
        buildListQueryWrapper(orderModelMatch, queryWrapper);
        List<OrderModelMatch> orderModelMatchList = orderModelMatchRepository.list(queryWrapper);
        List<OrderModelMatchVO> orderModelMatchVoList = convertOrderModelMatchVoList(orderModelMatchList);
        return assignment(orderModelMatchVoList);
    }

    /**
     * 集合条件检查
     *
     * @param orderModelMatchDto: 订单模型匹配DTO对象
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private void queryListCheck(OrderModelMatchDTO orderModelMatchDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param orderModelMatchDto: 订单模型匹配DTO对象
     * @return Page<OrderModelMatch>
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private OrderModelMatch convertOrderModelMatchListQuery(OrderModelMatchDTO orderModelMatchDto) {
        return OrderModelMatchConvert.INSTANCE.convertOrderModelMatch(orderModelMatchDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param orderModelMatch: 订单模型匹配
     * @param queryWrapper:    查询Wrapper
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private void buildListQueryWrapper(OrderModelMatch orderModelMatch, QueryWrapper<OrderModelMatch> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param orderModelMatchList: 订单模型匹配列表
     * @return List<OrderModelMatchVO>
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    public List<OrderModelMatchVO> convertOrderModelMatchVoList(List<OrderModelMatch> orderModelMatchList) {
        return OrderModelMatchConvert.INSTANCE.convertOrderModelMatchVoList(orderModelMatchList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param orderModelMatchVoList: 订单模型匹配VO列表
     * @return List<OrderModelMatch>
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private List<OrderModelMatchVO> assignment(List<OrderModelMatchVO> orderModelMatchVoList) {
        orderModelMatchVoList.forEach(orderModelMatchVO -> {
        });
        return orderModelMatchVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return OrderModelMatchVO
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    @Override
    public OrderModelMatchVO getById(Long id) {
        OrderModelMatch orderModelMatch = orderModelMatchRepository.getById(id);
        OrderModelMatchVO orderModelMatchVo = convertOrderModelMatchVo(orderModelMatch);
        return assignment(orderModelMatchVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param orderModelMatch: 订单模型匹配
     * @return OrderModelMatchVO
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private OrderModelMatchVO convertOrderModelMatchVo(OrderModelMatch orderModelMatch) {
        return OrderModelMatchConvert.INSTANCE.convertOrderModelMatchVo(orderModelMatch);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param orderModelMatchVO: 订单模型匹配VO
     * @return OrderModelMatch
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private OrderModelMatchVO assignment(OrderModelMatchVO orderModelMatchVO) {
        return orderModelMatchVO;
    }

    /**
     * 新增订单模型匹配
     *
     * @param orderModelMatchSaveDto 订单模型匹配新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(OrderModelMatchSaveDTO orderModelMatchSaveDto) {
        saveCheck(orderModelMatchSaveDto);
        OrderModelMatch orderModelMatch = convertOrderModelMatchSaveModel(orderModelMatchSaveDto);
        return orderModelMatchRepository.save(orderModelMatch);
    }

    /**
     * 保存检查
     *
     * @param orderModelMatchSaveDto: 订单模型匹配保存Dto
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private void saveCheck(OrderModelMatchSaveDTO orderModelMatchSaveDto) {
        String modelCode = orderModelMatchSaveDto.getModelCode();
        long count = orderModelMatchRepository.count(new LambdaQueryWrapper<OrderModelMatch>()
                .eq(OrderModelMatch::getModelCode, modelCode));
        ArgumentAssert.isFalse(count > 0, "订单模型匹配不能重复");
        ApiModelInfo apiModelInfo = apiModelRepository.getOne(new LambdaQueryWrapper<ApiModelInfo>()
                .eq(ApiModelInfo::getCode, modelCode).last("limit 1"));
        ArgumentAssert.notNull(apiModelInfo, "API模型为空");
        orderModelMatchSaveDto.setModelName(apiModelInfo.getName());
    }

    /**
     * 新增模型转换
     *
     * @param orderModelMatchSaveDto: 订单模型匹配保存Dto
     * @return OrderModelMatch
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private OrderModelMatch convertOrderModelMatchSaveModel(OrderModelMatchSaveDTO orderModelMatchSaveDto) {
        return OrderModelMatchConvert.INSTANCE.convertOrderModelMatch(orderModelMatchSaveDto);
    }

    /**
     * 修改订单模型匹配
     *
     * @param orderModelMatchUpdateDto 订单模型匹配修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(OrderModelMatchUpdateDTO orderModelMatchUpdateDto) {
        updateCheck(orderModelMatchUpdateDto);
        OrderModelMatch orderModelMatch = convertUpdateOrderModelMatchModel(orderModelMatchUpdateDto);
        LambdaUpdateWrapper<OrderModelMatch> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(orderModelMatch, lambdaUpdateWrapper);
        OrderModelMatch originalOrderModelMatch = orderModelMatchRepository.getById(orderModelMatchUpdateDto.getId());
        orderModelMatchRepository.clearOrderModelMatchCache(originalOrderModelMatch.getModelCode());
        return orderModelMatchRepository.update(orderModelMatch, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param orderModelMatchUpdateDto: 订单模型匹配更新对象
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private void updateCheck(OrderModelMatchUpdateDTO orderModelMatchUpdateDto) {
        // 不允许变更模型
        orderModelMatchUpdateDto.setModelCode(null);
        orderModelMatchUpdateDto.setModelName(null);
    }

    /**
     * 构建修改条件
     *
     * @param orderModelMatch: 订单模型匹配
     * @param updateWrapper:   更新Wrapper
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    private void buildUpdateWrapper(OrderModelMatch orderModelMatch, LambdaUpdateWrapper<OrderModelMatch> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(OrderModelMatch::getId, orderModelMatch.getId());
    }

    /**
     * 修改模型转换
     *
     * @param orderModelMatchUpdateDto: 订单模型匹配更新对象
     * @return OrderModelMatch
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    public OrderModelMatch convertUpdateOrderModelMatchModel(OrderModelMatchUpdateDTO orderModelMatchUpdateDto) {
        ArgumentAssert.notNull(orderModelMatchUpdateDto.getId(), "id不能为空");
        return OrderModelMatchConvert.INSTANCE.convertOrderModelMatch(orderModelMatchUpdateDto);
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        OrderModelMatch originalOrderModelMatch = orderModelMatchRepository.getById(id);
        orderModelMatchRepository.clearOrderModelMatchCache(originalOrderModelMatch.getModelCode());
        return orderModelMatchRepository.removeById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    @Override
    public Integer importExcel(MultipartFile multipartFile) {
        return 0;
    }

    /**
     * Excel导出
     *
     * @param orderModelMatchDto 订单模型匹配导出DTO
     * @param response           http response
     * @author zhouxinlei
     * @since 2026-01-30 15:54:53
     */
    @Override
    public void exportData(OrderModelMatchDTO orderModelMatchDto, HttpServletResponse response) {

    }
}

