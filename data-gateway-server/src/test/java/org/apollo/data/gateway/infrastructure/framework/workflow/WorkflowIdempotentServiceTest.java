package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class WorkflowIdempotentServiceTest {

    @Test
    void releaseHeldLockReleasesOnlyNewInstanceHolderAndClearsContextKey() {
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        WorkflowIdempotentService service = new WorkflowIdempotentService(redisTemplate, null);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setNewInstance(true)
                .setLockHolder(true)
                .setIdempotentRedisKey("workflow:idempotent:tenant-1:wf-1");

        String releasedKey = service.releaseHeldLock(context);

        assertThat(releasedKey).isEqualTo("workflow:idempotent:tenant-1:wf-1");
        assertThat(context.getIdempotentRedisKey()).isNull();
        assertThat(context.isLockHolder()).isFalse();
        verify(redisTemplate).delete("workflow:idempotent:tenant-1:wf-1");
    }

    @Test
    void releaseHeldLockSkipsDuplicateContextBecauseCurrentRequestDoesNotOwnLock() {
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        WorkflowIdempotentService service = new WorkflowIdempotentService(redisTemplate, null);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setNewInstance(true)
                .setLockHolder(false)
                .setIdempotentRedisKey("workflow:idempotent:tenant-1:wf-1");

        String releasedKey = service.releaseHeldLock(context);

        assertThat(releasedKey).isNull();
        assertThat(context.getIdempotentRedisKey()).isEqualTo("workflow:idempotent:tenant-1:wf-1");
        verify(redisTemplate, never()).delete("workflow:idempotent:tenant-1:wf-1");
    }
}
