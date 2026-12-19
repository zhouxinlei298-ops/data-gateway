package org.apollo.data.gateway.domain.service.task;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.support.ArgumentException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mongodb.client.result.DeleteResult;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskInstanceQueryDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * TransformTaskInstanceServiceImpl 租户越权防护单元测试（CR-1）。
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
class TransformTaskInstanceServiceImplTest {

    private TransformTaskLogRepository transformTaskLogRepository;
    private MongoTemplate mongoTemplate;
    private TransformTaskInstanceServiceImpl service;

    @BeforeEach
    void setUp() {
        transformTaskLogRepository = mock(TransformTaskLogRepository.class);
        mongoTemplate = mock(MongoTemplate.class);
        service = new TransformTaskInstanceServiceImpl(transformTaskLogRepository, mongoTemplate);
        // getById/deleteById 的租户校验依赖管理面租户上下文，测试统一以 tenant-1 发起
        RequestLocalContextHolder.setTenantId("tenant-1");
    }

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    @Test
    void getByIdReturnsInstanceWithinCurrentTenant() {
        TransformTaskInstanceDocument doc = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-1")
                .setTaskName("保函查询")
                .setRpcType("http")
                .setStatus(3);
        doc.setId(1002L);
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(doc);

        TransformTaskInstanceVO vo = service.getById(1002L);

        assertThat(vo).isNotNull();
        assertThat(vo.getId()).isEqualTo(1002L);
        assertThat(vo.getTenantId()).isEqualTo("tenant-1");
    }

    @Test
    void getByIdThrowsTaskInstanceNotFoundForForeignTenantId() {
        // tenant-1 上下文按 id+tenantId 查询不命中（模拟用其他租户实例 ID 越权探测），与不存在统一口径防探测
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(null);

        assertThatThrownBy(() -> service.getById(1002L))
                .isInstanceOf(ArgumentException.class)
                .hasMessage("任务实例不存在");
    }

    @Test
    void deleteByIdReturnsFalseAndKeepsLogsForForeignTenantInstance() {
        when(mongoTemplate.count(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(0L);

        boolean deleted = service.deleteById(1002L);

        assertThat(deleted).isFalse();
        // 越权删除被拒绝时，不得级联删除该实例日志，也不得删除实例本体
        verify(mongoTemplate, never()).remove(any(Query.class), eq(TransformTaskLogDocument.class));
        verify(mongoTemplate, never()).remove(any(Query.class), eq(TransformTaskInstanceDocument.class));
    }

    @Test
    void deleteByIdCascadesLogsWithinCurrentTenant() {
        when(mongoTemplate.count(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(1L);
        when(mongoTemplate.remove(any(Query.class), eq(TransformTaskLogDocument.class)))
                .thenReturn(DeleteResult.acknowledged(2L));
        when(mongoTemplate.remove(any(Query.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(DeleteResult.acknowledged(1L));

        boolean deleted = service.deleteById(1002L);

        assertThat(deleted).isTrue();
        verify(mongoTemplate).remove(any(Query.class), eq(TransformTaskLogDocument.class));
        verify(mongoTemplate).remove(any(Query.class), eq(TransformTaskInstanceDocument.class));
    }

    @Test
    void pageQuotesRegexMetaCharactersInFuzzyFilters() {
        // 3-4 ME-6：模糊查询输入含正则元字符（乃至非法正则）时不得抛异常，且按字面量转义后匹配
        TransformTaskInstanceQueryDTO queryDto = new TransformTaskInstanceQueryDTO()
                .setSourceDecryptData("[unclosed")
                .setRequestUrl("/api/v1?x=1[a]");
        when(mongoTemplate.find(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(List.of());
        when(mongoTemplate.count(any(Query.class), eq(TransformTaskInstanceDocument.class))).thenReturn(0L);

        Page<TransformTaskInstanceVO> result = service.page(new Page<>(1, 10), queryDto);

        assertThat(result.getRecords()).isEmpty();
        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(queryCaptor.capture(), eq(TransformTaskInstanceDocument.class));
        // Spring Data 在 Criteria 层编译 Pattern：非法正则 "[unclosed" 被字面量引用后不再抛 PatternSyntaxException
        Pattern sourceDecryptDataPattern = (Pattern) queryCaptor.getValue().getQueryObject().get("sourceDecryptData");
        assertThat(sourceDecryptDataPattern.pattern()).isEqualTo(Pattern.quote("[unclosed"));
        assertThat(sourceDecryptDataPattern.flags() & Pattern.CASE_INSENSITIVE).isNotZero();
        Pattern requestUrlPattern = (Pattern) queryCaptor.getValue().getQueryObject().get("requestUrl");
        assertThat(requestUrlPattern.pattern()).isEqualTo(Pattern.quote("/api/v1?x=1[a]"));
        assertThat(requestUrlPattern.flags() & Pattern.CASE_INSENSITIVE).isNotZero();
    }
}
