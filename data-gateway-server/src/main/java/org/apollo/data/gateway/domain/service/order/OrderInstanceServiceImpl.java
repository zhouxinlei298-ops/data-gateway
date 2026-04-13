package org.apollo.data.gateway.domain.service.order;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.order.OrderInstanceService;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceDTO;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceVO;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceDocument;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 订单实例 服务实现类（MongoDB）
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderInstanceServiceImpl implements OrderInstanceService {

    private final OrderInstanceRepository orderInstanceRepository;
    private final OrderInstanceTaskRepository orderInstanceTaskRepository;
    private final MongoTemplate mongoTemplate;

    @Override
    public Page<OrderInstanceVO> page(Page<?> page, OrderInstanceDTO orderInstanceDto) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        Criteria criteria = Criteria.where("tenantId").is(tenantId);

        // 精确匹配
        if (orderInstanceDto.getOrderStatus() != null) {
            criteria.and("orderStatus").is(orderInstanceDto.getOrderStatus());
        }
        // 模糊匹配
        if (StringUtils.isNotBlank(orderInstanceDto.getOrderNo())) {
            criteria.and("orderNo").regex(orderInstanceDto.getOrderNo(), "i");
        }
        if (StringUtils.isNotBlank(orderInstanceDto.getOrderName())) {
            criteria.and("orderName").regex(orderInstanceDto.getOrderName(), "i");
        }

        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .with(PageRequest.of((int) page.getCurrent() - 1, (int) page.getSize()));

        // 只返回需要的字段
        query.fields().include("id", "orderNo", "orderName", "orderStatus", "status",
                "workflowDefinitionKey", "workflowName", "createdAt", "updatedAt");

        List<OrderInstanceDocument> list = mongoTemplate.find(query, OrderInstanceDocument.class);
        long total = mongoTemplate.count(Query.of(query).limit(-1).skip(-1), OrderInstanceDocument.class);

        List<OrderInstanceVO> voList = list.stream().map(this::convertToVO).collect(Collectors.toList());
        Page<OrderInstanceVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        result.setRecords(voList);
        return result;
    }

    @Override
    public OrderInstanceVO getById(Long id) {
        OrderInstanceDocument doc = orderInstanceRepository.findById(id).orElse(null);
        return doc != null ? convertToVO(doc) : null;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        orderInstanceTaskRepository.deleteByOrderInstanceId(id);
        return orderInstanceRepository.deleteOrderInstance(id);
    }

    @Override
    public void exportData(OrderInstanceDTO orderInstanceDto, HttpServletResponse response) {
        // 保留空实现
    }

    private OrderInstanceVO convertToVO(OrderInstanceDocument doc) {
        OrderInstanceVO vo = new OrderInstanceVO();
        vo.setId(doc.getId());
        vo.setTenantId(doc.getTenantId());
        vo.setOrderNo(doc.getOrderNo());
        vo.setOrderName(doc.getOrderName());
        vo.setWorkflowDefinitionKey(doc.getWorkflowDefinitionKey());
        vo.setWorkflowName(doc.getWorkflowName());
        vo.setOrderStatus(doc.getOrderStatus());
        vo.setStatus(doc.getStatus());
        vo.setCreatedAt(doc.getCreatedAt());
        vo.setUpdatedAt(doc.getUpdatedAt());
        return vo;
    }
}
