package org.apollo.data.gateway.infrastructure.framework.service;

import com.github.sparkzxl.alarm.send.AlarmClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.IndexOptions;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link TtlBackfillService} 行为守护：
 * 覆盖回填值优先级、transform 系列 createdAt 回填（expireAt 兜底）、无数据幂等跳过、
 * _id 游标分批、存量概览统计与异步触发进度流转。
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("unchecked")
class TtlBackfillServiceTest {

    private static final List<String> COLLECTIONS = List.of(
            "workflow_instance", "workflow_node_instance", "workflow_node_record",
            "transform_task_instance", "transform_task_log");

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private AlarmClient alarmClient;

    @Mock
    private BulkOperations bulkOperations;

    private TtlBackfillService service;

    @BeforeEach
    void setUp() {
        service = new TtlBackfillService(mongoTemplate, alarmClient);
        // 未显式 stub 的集合默认返回空批，保证扫描快速终止
        lenient().when(mongoTemplate.find(any(Query.class), eq(Document.class), anyString()))
                .thenReturn(List.of());
    }

    @Test
    void backfillPrefersStartedAtOverUpdatedAt() {
        Date startedAt = new Date(1000L);
        Date updatedAt = new Date(2000L);
        stubFind("workflow_instance", List.of(
                List.of(doc(1L, Map.of("startedAt", startedAt, "updatedAt", updatedAt))),
                List.of()));
        stubBulkOps("workflow_instance", 1);

        String summary = service.backfillSync();

        ArgumentCaptor<Update> captor = ArgumentCaptor.forClass(Update.class);
        verify(bulkOperations).updateOne(any(Query.class), captor.capture());
        assertThat(setField(captor.getValue(), "createdAt")).isEqualTo(startedAt);
        assertThat(summary).contains("workflow_instance: 扫描 1 条, 回填 1 条");
        assertThat(service.status().state()).isEqualTo("SUCCESS");
    }

    @Test
    void backfillFallsBackToUpdatedAtWhenStartedAtMissing() {
        Date updatedAt = new Date(2000L);
        stubFind("workflow_node_instance", List.of(
                List.of(doc(2L, Map.of("updatedAt", updatedAt))),
                List.of()));
        stubBulkOps("workflow_node_instance", 1);

        service.backfillSync();

        ArgumentCaptor<Update> captor = ArgumentCaptor.forClass(Update.class);
        verify(bulkOperations).updateOne(any(Query.class), captor.capture());
        assertThat(setField(captor.getValue(), "createdAt")).isEqualTo(updatedAt);
    }

    @Test
    void backfillUsesExecutionTimeWhenAllFallbacksMissing() {
        stubFind("workflow_node_record", List.of(
                List.of(doc(3L, Map.of())),
                List.of()));
        stubBulkOps("workflow_node_record", 1);

        service.backfillSync();

        ArgumentCaptor<Update> captor = ArgumentCaptor.forClass(Update.class);
        verify(bulkOperations).updateOne(any(Query.class), captor.capture());
        assertThat(setField(captor.getValue(), "createdAt")).isInstanceOf(Date.class);
    }

    @Test
    void backfillsCreatedAtForTransformCollections() {
        Date expireAt = new Date(3000L);
        stubFind("transform_task_log", List.of(
                List.of(doc(7L, Map.of("expireAt", expireAt))),
                List.of()));
        stubBulkOps("transform_task_log", 1);

        service.backfillSync();

        ArgumentCaptor<Update> captor = ArgumentCaptor.forClass(Update.class);
        verify(bulkOperations).updateOne(any(Query.class), captor.capture());
        assertThat(setField(captor.getValue(), "createdAt")).isEqualTo(expireAt);
    }

    @Test
    void skipsCollectionsWithoutNullBaselineField() {
        String summary = service.backfillSync();

        verify(mongoTemplate, never()).bulkOps(any(BulkOperations.BulkMode.class), anyString());
        for (String collection : COLLECTIONS) {
            assertThat(summary).contains(collection + ": 扫描 0 条, 回填 0 条（无需处理）");
        }
        assertThat(service.status().state()).isEqualTo("SUCCESS");
    }

    @Test
    void batchesByCursorUntilExhausted() {
        List<Document> firstBatch = IntStream.range(0, 500)
                .mapToObj(i -> doc((long) i, Map.of("startedAt", new Date(i))))
                .toList();
        stubFind("transform_task_instance", List.of(
                firstBatch,
                List.of(doc(999L, Map.of())),
                List.of()));
        stubBulkOps("transform_task_instance", 1);

        service.backfillSync();

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate, times(2)).find(queryCaptor.capture(), eq(Document.class), eq("transform_task_instance"));
        List<Query> queries = queryCaptor.getAllValues();
        assertThat(queries.get(0).getQueryObject()).containsEntry("createdAt", null);
        assertThat((Document) queries.get(1).getQueryObject().get("_id"))
                .containsEntry("$gt", 499L);
        verify(bulkOperations, times(501)).updateOne(any(Query.class), any(Update.class));
    }

    @Test
    void overviewAggregatesPerCollectionCounts() throws Exception {
        stubCollectionStats("workflow_instance", 100L, 5L);
        stubCollectionStats("workflow_node_instance", 200L, 6L);
        stubCollectionStats("workflow_node_record", 300L, 7L);
        stubCollectionStats("transform_task_instance", 400L, 8L);
        stubCollectionStats("transform_task_log", 500L, 9L);

        List<TtlBackfillService.TtlCollectionStat> stats = service.overview();

        assertThat(stats).hasSize(5);
        assertThat(stats.get(0).collectionName()).isEqualTo("workflow_instance");
        assertThat(stats.get(0).total()).isEqualTo(100L);
        assertThat(stats.get(0).missingBaseline()).isEqualTo(5L);
        assertThat(stats.get(4).collectionName()).isEqualTo("transform_task_log");
        assertThat(stats.get(4).baselineField()).isEqualTo("createdAt");
    }

    @Test
    void triggerAsyncRunsToSuccessAndPublishesOutcomes() throws Exception {
        // 每批查询注入 120ms 延迟，给"运行中"状态留出观察窗口
        lenient().when(mongoTemplate.find(any(Query.class), eq(Document.class), anyString()))
                .thenAnswer(invocation -> {
                    Thread.sleep(120);
                    return List.of();
                });

        assertThat(service.triggerAsync()).isTrue();
        assertThat(service.status().state()).isEqualTo("RUNNING");

        long deadline = System.currentTimeMillis() + 5_000L;
        while (!"SUCCESS".equals(service.status().state()) && System.currentTimeMillis() < deadline) {
            TimeUnit.MILLISECONDS.sleep(50);
        }
        assertThat(service.status().state()).isEqualTo("SUCCESS");
        assertThat(service.status().outcomes()).hasSize(5);
        // 任务结束后允许再次触发（新的一轮回填）
        assertThat(service.triggerAsync()).isTrue();
    }

    @Test
    void triggerAsyncRejectsWhilePreviousTaskStillRunning() throws Exception {
        CountDownLatch gate = new CountDownLatch(1);
        lenient().when(mongoTemplate.find(any(Query.class), eq(Document.class), anyString()))
                .thenAnswer(invocation -> {
                    gate.await(3, TimeUnit.SECONDS);
                    return List.of();
                });

        assertThat(service.triggerAsync()).isTrue();
        // 第一个集合被 gate 挂起期间，重复触发必须被拒绝
        assertThat(service.triggerAsync()).isFalse();
        assertThat(service.status().state()).isEqualTo("RUNNING");
        gate.countDown();

        long deadline = System.currentTimeMillis() + 5_000L;
        while (!"SUCCESS".equals(service.status().state()) && System.currentTimeMillis() < deadline) {
            TimeUnit.MILLISECONDS.sleep(50);
        }
        assertThat(service.status().state()).isEqualTo("SUCCESS");
    }

    private void stubFind(String collection, List<List<Document>> batches) {
        java.util.concurrent.atomic.AtomicInteger call = new java.util.concurrent.atomic.AtomicInteger();
        lenient().when(mongoTemplate.find(any(Query.class), eq(Document.class), eq(collection)))
                .thenAnswer(invocation -> {
                    int index = call.getAndIncrement();
                    return index < batches.size() ? batches.get(index) : List.of();
                });
    }

    private void stubBulkOps(String collection, int modifiedCount) {
        lenient().when(mongoTemplate.bulkOps(any(BulkOperations.BulkMode.class), eq(collection)))
                .thenReturn(bulkOperations);
        lenient().when(bulkOperations.updateOne(any(Query.class), any(Update.class)))
                .thenReturn(bulkOperations);
        com.mongodb.bulk.BulkWriteResult writeResult = mock(com.mongodb.bulk.BulkWriteResult.class);
        lenient().when(writeResult.getModifiedCount()).thenReturn(modifiedCount);
        lenient().when(bulkOperations.execute()).thenReturn(writeResult);
    }

    private void stubCollectionStats(String collection, long total, long missing) {
        MongoCollection<Document> mongoCollection = mock(MongoCollection.class);
        lenient().when(mongoCollection.estimatedDocumentCount()).thenReturn(total);
        lenient().when(mongoCollection.countDocuments(any(org.bson.conversions.Bson.class))).thenReturn(missing);
        lenient().when(mongoTemplate.getCollection(collection)).thenReturn(mongoCollection);
    }

    private Object setField(Update update, String field) {
        return ((Document) update.getUpdateObject().get("$set")).get(field);
    }

    private Document doc(Object id, Map<String, Date> fields) {
        Document document = new Document("_id", id);
        fields.forEach(document::append);
        return document;
    }
}
