package org.apollo.data.gateway.domain.service.openapi;

import com.alibaba.ttl.threadpool.TtlExecutors;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.concurrent.BasicThreadFactory;
import org.apollo.data.gateway.application.service.openapi.ApplicationCacheService;
import org.phoenix.cache.redis.RedisOps;
import org.phoenix.core.entity.cache.CacheExpireKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.DataType;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.*;

/**
 * description: 应用缓存 服务实现类
 *
 * @author zhouxinlei
 * @since 2025-01-07 11:28:24
 */
@Slf4j
@Service
public class ApplicationCacheServiceImpl implements ApplicationCacheService {

    @Autowired
    private RedisOps redisOps;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final Executor threadPoolExecutor = TtlExecutors.getTtlExecutor(new ThreadPoolExecutor(1,
            2,
            10,
            TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(30),
            new BasicThreadFactory.Builder().namingPattern("cache").build()));


    @Override
    public Page<CacheExpireKey> findKeyPage(Integer current, Integer size,
                                            String key) {
        Page<CacheExpireKey> page = new Page<>(current, size);
        if (StringUtils.isBlank(key)) {
            key = "*";
        }
        String finalKey = key;
        CompletableFuture<List<String>> keyListCompletableFuture = CompletableFuture.supplyAsync(() -> redisTemplate.execute((RedisCallback<List<String>>) connection -> {
            List<String> keys = Lists.newArrayList();
            ScanOptions options = ScanOptions.scanOptions().match(finalKey).count(100).build();
            Cursor<byte[]> cursor = connection.scan(options);
            while (cursor.hasNext()) {
                keys.add(new String(cursor.next()));
            }
            try {
                cursor.close();
            } catch (Exception e) {
                log.error(e.getMessage());
            }
            return keys;
        }));
        CompletableFuture<Long> totalCompletableFuture = CompletableFuture.supplyAsync(() -> getTotalKeyCount(finalKey), threadPoolExecutor);
        List<String> keyList;
        try {
            keyList = keyListCompletableFuture.get();
            Long total = totalCompletableFuture.get();
            page.setTotal(total);
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        }
        int startIndex = (current - 1) * size;
        int endIndex = Math.min(startIndex + size, keyList.size());
        if (startIndex < keyList.size()) {
            List<String> subKeyList = keyList.subList(startIndex, endIndex);
            List<CacheExpireKey> cacheExpireKeys = Lists.newArrayList();
            for (String data : subKeyList) {
                Long expire = redisTemplate.getExpire(data, TimeUnit.SECONDS);
                DataType type = redisTemplate.type(data);
                if (ObjectUtils.isEmpty(type)) {
                    type = DataType.NONE;
                }
                cacheExpireKeys.add(new CacheExpireKey(data, type.code(), expire));
            }
            page.setRecords(cacheExpireKeys);
        }
        return page;
    }

    public long getTotalKeyCount(String key) {
        Long result = redisTemplate.execute((RedisCallback<Long>) connection -> {
            ScanOptions options = ScanOptions.scanOptions().match(key).count(100).build();
            Cursor<byte[]> cursor = connection.scan(options);
            long count = 0;
            while (cursor.hasNext()) {
                cursor.next();
                count++;
            }
            try {
                cursor.close();
            } catch (Exception e) {
                log.error(e.getMessage());
            }
            return count;
        });
        return result == null ? 0 : result;
    }

    @Override
    public boolean delKey(String key) {
        return redisOps.del(key) > 0;
    }

    @Override
    public boolean flushDb() {
        return redisOps.flushDb();
    }
}
