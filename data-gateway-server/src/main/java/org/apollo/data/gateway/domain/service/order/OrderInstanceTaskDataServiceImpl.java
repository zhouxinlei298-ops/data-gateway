package org.apollo.data.gateway.domain.service.order;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.order.OrderInstanceTaskDataService;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDataDTO;
import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskDataVO;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDataDocument;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 订单实例任务数据 服务实现类（MongoDB）
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderInstanceTaskDataServiceImpl implements OrderInstanceTaskDataService {

    private final OrderInstanceTaskDataRepository orderInstanceTaskDataRepository;
    private final MongoTemplate mongoTemplate;

    @Override
    public Page<OrderInstanceTaskDataVO> page(Page<?> page, OrderInstanceTaskDataDTO orderInstanceTaskDataDto) {
        Long orderInstanceTaskId = orderInstanceTaskDataDto.getOrderInstanceTaskId();
        ArgumentAssert.notNull(orderInstanceTaskId, "订单实例任务ID不能为空");

        String tenantId = RequestLocalContextHolder.getTenantId();
        Criteria criteria = Criteria.where("tenantId").is(tenantId)
                .and("orderInstanceTaskId").is(orderInstanceTaskId);

        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .with(PageRequest.of((int) page.getCurrent() - 1, (int) page.getSize()));

        List<OrderInstanceTaskDataDocument> list = mongoTemplate.find(query, OrderInstanceTaskDataDocument.class);
        long total = mongoTemplate.count(Query.of(query).limit(-1).skip(-1), OrderInstanceTaskDataDocument.class);

        List<OrderInstanceTaskDataVO> voList = list.stream().map(this::convertToVO).collect(Collectors.toList());
        Page<OrderInstanceTaskDataVO> result = new Page<>(page.getCurrent(), page.getSize(), total);
        result.setRecords(voList);
        return result;
    }

    private OrderInstanceTaskDataVO convertToVO(OrderInstanceTaskDataDocument doc) {
        OrderInstanceTaskDataVO vo = new OrderInstanceTaskDataVO();
        vo.setId(doc.getId());
        vo.setTenantId(doc.getTenantId());
        vo.setOrderInstanceTaskId(doc.getOrderInstanceTaskId());
        vo.setTaskInstanceId(doc.getTaskInstanceId());
        vo.setCreatedAt(doc.getCreatedAt());
        return vo;
    }
}
