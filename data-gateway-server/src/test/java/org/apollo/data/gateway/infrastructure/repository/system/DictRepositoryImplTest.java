package org.apollo.data.gateway.infrastructure.repository.system;

import com.github.sparkzxl.core.entity.cache.CacheKey;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;
import org.apollo.data.gateway.infrastructure.repository.cache.DictCacheKeyBuilder;
import org.apollo.data.gateway.infrastructure.repository.cache.DictDataTypeCacheKeyBuilder;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DictRepositoryImplTest {

    @Test
    void refreshCacheInvalidatesEveryItemKeyAndEachDistinctTypeKey() {
        RecordingDictRepository repository = new RecordingDictRepository(List.of(
                dict(101L, "apiRole"),
                dict(102L, "apiRole"),
                dict(203L, "workflowTriggerType")
        ));

        repository.refreshCache();

        assertThat(repository.deletedKeys)
                .containsExactlyInAnyOrder(
                        new DictCacheKeyBuilder().key(101L),
                        new DictCacheKeyBuilder().key(102L),
                        new DictCacheKeyBuilder().key(203L),
                        new DictDataTypeCacheKeyBuilder().key("apiRole"),
                        new DictDataTypeCacheKeyBuilder().key("workflowTriggerType")
                );
    }

    private static Dict dict(Long id, String dataType) {
        Dict dict = new Dict();
        dict.setId(id);
        dict.setDataType(dataType);
        return dict;
    }

    private static final class RecordingDictRepository extends DictRepositoryImpl {
        private final List<Dict> dictionaries;
        private final List<CacheKey> deletedKeys = new ArrayList<>();

        private RecordingDictRepository(List<Dict> dictionaries) {
            this.dictionaries = dictionaries;
        }

        @Override
        public List<Dict> list() {
            return dictionaries;
        }

        @Override
        public void delCache(CacheKey cacheKey) {
            deletedKeys.add(cacheKey);
        }
    }
}
