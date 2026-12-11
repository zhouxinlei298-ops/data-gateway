package org.apollo.data.gateway.infrastructure.framework.config;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.ListIndexesIterable;
import org.assertj.core.api.Assertions;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import com.mongodb.client.MongoCursor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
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
}
