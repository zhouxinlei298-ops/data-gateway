package org.apollo.data.gateway.domain.service.task;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.mongodb.client.result.DeleteResult;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskLogVO;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * TransformTaskLogServiceImpl 租户越权防护单元测试（CR-1）。
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
class TransformTaskLogServiceImplTest {

    private MongoTemplate mongoTemplate;
    private TransformTaskLogServiceImpl service;

    @BeforeEach
    void setUp() {
        mongoTemplate = mock(MongoTemplate.class);
        service = new TransformTaskLogServiceImpl(mongoTemplate);
        // getById/deleteById 的租户校验依赖管理面租户上下文，测试统一以 tenant-1 发起
        RequestLocalContextHolder.setTenantId("tenant-1");
    }

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    @Test
    void getByIdReturnsLogWithinCurrentTenant() {
        TransformTaskLogDocument doc = new TransformTaskLogDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-1")
                .setInstanceId(1002L)
                .setRequestUrl("https://target.example/project/confirm");
        doc.setId(3001L);
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskLogDocument.class))).thenReturn(doc);

        TransformTaskLogVO vo = service.getById(3001L);

        assertThat(vo).isNotNull();
        assertThat(vo.getId()).isEqualTo(3001L);
        assertThat(vo.getTenantId()).isEqualTo("tenant-1");
    }

    @Test
    void getByIdReturnsNullForForeignTenantLog() {
        // tenant-1 上下文按 id+tenantId 查询不命中（模拟用其他租户日志 ID 越权探测），跨租户日志一律不可见
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskLogDocument.class))).thenReturn(null);

        assertThat(service.getById(3001L)).isNull();
    }

    @Test
    void deleteByIdReturnsFalseForForeignTenantLog() {
        // tenant-1 上下文删除条件不命中，删除结果与不存在一致（false）防探测
        when(mongoTemplate.remove(any(Query.class), eq(TransformTaskLogDocument.class)))
                .thenReturn(DeleteResult.acknowledged(0L));

        assertThat(service.deleteById(3001L)).isFalse();
    }

    @Test
    void deleteByIdRemovesLogWithinCurrentTenant() {
        when(mongoTemplate.remove(any(Query.class), eq(TransformTaskLogDocument.class)))
                .thenReturn(DeleteResult.acknowledged(1L));

        assertThat(service.deleteById(3001L)).isTrue();
    }
}