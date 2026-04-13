package org.apollo.data.gateway.domain.service.order;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.order.OrderInstanceTaskService;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDTO;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskVO;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDocument;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 订单实例任务 服务实现类（MongoDB）
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderInstanceTaskServiceImpl implements OrderInstanceTaskService {

    private final OrderInstanceTaskRepository orderInstanceTaskRepository;
    private final MongoTemplate mongoTemplate;

    @Override
    public List<OrderInstanceTaskVO> list(OrderInstanceTaskDTO orderInstanceTaskDto) {
        Long orderInstanceId = orderInstanceTaskDto.getOrderInstanceId();
        ArgumentAssert.notNull(orderInstanceId, "订单实例ID不能为空");

        String tenantId = RequestLocalContextHolder.getTenantId();
        Criteria criteria = Criteria.where("tenantId").is(tenantId)
                .and("orderInstanceId").is(orderInstanceId);

        Query query = new Query(criteria).with(Sort.by(Sort.Direction.ASC, "sort"));
        List<OrderInstanceTaskDocument> list = mongoTemplate.find(query, OrderInstanceTaskDocument.class);
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    private OrderInstanceTaskVO convertToVO(OrderInstanceTaskDocument doc) {
        OrderInstanceTaskVO vo = new OrderInstanceTaskVO();
        vo.setId(doc.getId());
        vo.setTenantId(doc.getTenantId());
        vo.setOrderInstanceId(doc.getOrderInstanceId());
        vo.setTaskType(doc.getTaskType());
        vo.setTaskCode(doc.getTaskCode());
        vo.setTaskName(doc.getTaskName());
        vo.setSort(doc.getSort());
        vo.setTaskComment(doc.getTaskComment());
        vo.setFinishTime(doc.getFinishTime());
        vo.setTaskStatus(doc.getTaskStatus());
        vo.setCreatedAt(doc.getCreatedAt());
        vo.setUpdatedAt(doc.getUpdatedAt());
        return vo;
    }
}
