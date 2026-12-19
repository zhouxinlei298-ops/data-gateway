package org.apollo.data.gateway.infrastructure.framework.config;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.ListIndexesIterable;
import org.assertj.core.api.Assertions;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import com.mongodb.client.MongoCursor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link MongoIndexAutoConfig#indexExists} 拆分后的行为等价守护：
 * 覆盖 TTL 匹配、秒数不匹配、非 TTL、类型异常传播与检查失败五条路径。
 */
@ExtendWith(MockitoExtension.class)
class MongoIndexAutoConfigTest {

    private static final String COLLECTION = "transform_task_instance";
    private static final String INDEX_NAME = "transform_task_instance_expireAt_ttl_idx";

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private MongoCollection<Document> mongoCollection;

    @Mock
    private ListIndexesIterable<Document> listIndexesIterable;

    @Mock
    private IndexOperations indexOperations;

    @InjectMocks
    private MongoIndexAutoConfig config;

    @BeforeEach
    void setUp() {
        lenient().when(mongoTemplate.getCollection(COLLECTION)).thenReturn(mongoCollection);
        lenient().when(mongoCollection.listIndexes()).thenReturn(listIndexesIterable);
        lenient().when(mongoTemplate.indexOps(anyString())).thenReturn(indexOperations);
    }

    private void givenIndexes(Document... indexes) {
        AtomicInteger position = new AtomicInteger();
        com.mongodb.client.MongoCursor<Document> cursor = org.mockito.Mockito.mock(com.mongodb.client.MongoCursor.class);
        lenient().when(listIndexesIterable.iterator()).thenReturn(cursor);
        lenient().when(cursor.hasNext()).thenAnswer(invocation -> position.get() < indexes.length);
        lenient().when(cursor.next()).thenAnswer(invocation -> indexes[position.getAndIncrement()]);
    }

    private boolean indexExists(long expireTime, TimeUnit timeUnit) {
        Boolean result = ReflectionTestUtils.invokeMethod(config, "indexExists",
                COLLECTION, INDEX_NAME, expireTime, timeUnit);
        return Boolean.TRUE.equals(result);
    }

    @Test
    void ttlIndexWithMatchingSecondsReturnsTrueWithoutDrop() {
        givenIndexes(new Document("name", INDEX_NAME).append("expireAfterSeconds", 60L));

        boolean exists = indexExists(1, TimeUnit.MINUTES);

        assertThat(exists).isTrue();
        verify(mongoTemplate, never()).indexOps(anyString());
    }

    @Test
    void ttlIndexWithMismatchedSecondsDropsExistingIndexAndReturnsFalse() {
        givenIndexes(new Document("name", INDEX_NAME).append("expireAfterSeconds", 60L));

        boolean exists = indexExists(2, TimeUnit.MINUTES);

        assertThat(exists).isFalse();
        verify(indexOperations).dropIndex(INDEX_NAME);
    }

    @Test
    void nonTtlIndexDropsExistingIndexAndReturnsFalse() {
        givenIndexes(new Document("name", INDEX_NAME));

        boolean exists = indexExists(45, TimeUnit.DAYS);

        assertThat(exists).isFalse();
        verify(indexOperations).dropIndex(INDEX_NAME);
    }

    @Test
    void malformedTtlValuePropagatesToOuterFailureWithoutDrop() {
        // expireAfterSeconds 类型异常须由外层 catch 统一兜底，且不得触发删除索引
        givenIndexes(new Document("name", INDEX_NAME).append("expireAfterSeconds", "not-a-number"));

        boolean exists = indexExists(45, TimeUnit.DAYS);

        Assertions.assertThat(exists).isFalse();
        verify(mongoTemplate, never()).indexOps(anyString());
    }

    @Test
    void collectionAccessFailureReturnsFalse() {
        when(mongoTemplate.getCollection(COLLECTION)).thenThrow(new IllegalStateException("mongo down"));

        boolean exists = indexExists(45, TimeUnit.DAYS);

        assertThat(exists).isFalse();
        verify(mongoTemplate, never()).indexOps(anyString());
    }

    @Test
    void createTtlIndexesAppliesUniform365DayRetentionToAllRuntimeCollections() {
        lenient().when(mongoTemplate.indexOps(any(Class.class))).thenReturn(indexOperations);
        lenient().when(mongoTemplate.getCollectionName(any(Class.class))).thenReturn(COLLECTION);
        @SuppressWarnings("unchecked")
        MongoCursor<Document> emptyCursor = org.mockito.Mockito.mock(MongoCursor.class);
        lenient().when(emptyCursor.hasNext()).thenReturn(false);
        lenient().when(listIndexesIterable.iterator()).thenReturn(emptyCursor);

        config.createTtlIndexes();

        ArgumentCaptor<Index> captor = ArgumentCaptor.forClass(Index.class);
        verify(indexOperations, atLeast(5)).createIndex(captor.capture());

        Map<String, Long> ttlByName = new HashMap<>();
        for (Index index : captor.getAllValues()) {
            Document options = index.getIndexOptions();
            Long expireAfter = options.getLong("expireAfterSeconds");
            if (expireAfter != null) {
                ttlByName.put(options.getString("name"), expireAfter);
            }
        }
        long expectedSeconds = 365L * 24 * 3600;
        assertThat(ttlByName).containsOnly(
                entry("transform_task_instance_createdAt_ttl_idx", expectedSeconds),
                entry("transform_task_log_createdAt_ttl_idx", expectedSeconds),
                entry("workflow_instance_createdAt_ttl_idx", expectedSeconds),
                entry("workflow_node_instance_createdAt_ttl_idx", expectedSeconds),
                entry("workflow_node_record_createdAt_ttl_idx", expectedSeconds));

        // transform 系列基准迁移后，旧的 expireAt TTL 索引必须被退役
        verify(indexOperations).dropIndex("transform_task_instance_expireAt_ttl_idx");
        verify(indexOperations).dropIndex("transform_task_log_expireAt_ttl_idx");
    }
}
