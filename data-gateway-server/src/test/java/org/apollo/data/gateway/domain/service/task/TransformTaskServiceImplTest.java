package org.apollo.data.gateway.domain.service.task;

import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonProvider;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class TransformTaskServiceImplTest {

    @Test
    void refreshCacheClearsReferencedFieldMappingCachesBeforeRebuildingTaskCaches() {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        TransformTaskServiceImpl service = service(transformTaskRepository, fieldMappingRepository);
        when(transformTaskRepository.list()).thenReturn(List.of(
                new TransformTask()
                        .setSourceAppId("source-app")
                        .setSourceModelCode("source-model")
                        .setRequestMappingId(101L)
                        .setResponseMappingId(202L),
                new TransformTask()
                        .setSourceAppId("source-app")
                        .setSourceModelCode("source-model")
                        .setRequestMappingId(101L)));

        boolean refreshed = service.refreshCache(null);

        assertThat(refreshed).isTrue();
        verify(fieldMappingRepository).clearFieldMappingCache(101L);
        verify(fieldMappingRepository).clearFieldMappingCache(202L);
        verify(fieldMappingRepository, times(2)).clearFieldMappingCache(anyLong());
        verify(transformTaskRepository).clearTransformTaskListCache("source-app", "source-model");
        verify(transformTaskRepository).listByAppIdAndModelCode("source-app", "source-model");
    }

    private TransformTaskServiceImpl service(TransformTaskRepository transformTaskRepository,
                                             FieldMappingRepository fieldMappingRepository) {
        return new TransformTaskServiceImpl(
                transformTaskRepository,
                mock(DataMappingRepository.class),
                fieldMappingRepository,
                mock(ApiRequestFieldRepository.class),
                mock(ApiResponseFieldRepository.class),
                mock(ApiRepository.class),
                mock(ApplicationRepository.class),
                mock(ModelRepository.class),
                mock(MappingRuleRepository.class),
                mock(MappingRuleConfigParser.class),
                mock(MappingRuleSkeletonProvider.class),
                mock(MappingModePluginRegistry.class));
    }
}
