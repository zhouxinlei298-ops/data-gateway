package org.apollo.data.gateway.domain.service.system;

import org.apollo.data.gateway.domain.repository.system.DictRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DictServiceImplTest {

    @Test
    void refreshCacheDelegatesToRepositoryAndReturnsItsResult() {
        DictRepository repository = mock(DictRepository.class);
        DictServiceImpl service = new DictServiceImpl(repository);

        assertThat(service.refreshCache()).isTrue();
        verify(repository).refreshCache();
    }
}
