package org.apollo.data.gateway.infrastructure.framework.context;

import java.nio.charset.StandardCharsets;

import com.github.sparkzxl.cache.serializer.RedisObjectSerializer;
import com.github.sparkzxl.core.support.LoginExpireException;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 使用生产缓存序列化器验证原子租户更新适配器，不连接外部 Redis。
 *
 * <p>
 * Redis 命令由替身模拟过期、退出和竞争；真实 Redis Lua 并发仍需集成验收。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see RedisLoginTenantStore
 */
class RedisLoginTenantStoreTest {

    private RedisTemplate<String, Object> template;

    private RedisConnection connection;

    private RedisLoginTenantStore store;

    private final RedisObjectSerializer serializer = new RedisObjectSerializer();

    private byte[] original;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        template = mock(RedisTemplate.class);
        connection = mock(RedisConnection.class, RETURNS_DEEP_STUBS);
        when(template.getStringSerializer()).thenReturn(new StringRedisSerializer());
        doReturn(serializer).when(template).getValueSerializer();
        when(template.execute(any(RedisCallback.class)))
            .thenAnswer(invocation -> ((RedisCallback<?>) invocation.getArgument(0)).doInRedis(connection));
        LoginUserInfo user = user();
        original = serializer.serialize(user);
        when(connection.stringCommands().get(any())).thenReturn(original);
        scriptResult(1L);
        store = new RedisLoginTenantStore(template);
    }

    /**
     * CAS 比较原始字节且使用现有序列化器，只修改 tenantId，不改用户身份。
     */
    @Test
    void preservesIdentityAndUsesOriginalBytesAndRemainingTtl() {
        store.changeTenant("test-token", "other");
        ArgumentCaptor<byte[]> script = ArgumentCaptor.forClass(byte[].class);
        ArgumentCaptor<byte[]> key = ArgumentCaptor.forClass(byte[].class);
        ArgumentCaptor<byte[]> old = ArgumentCaptor.forClass(byte[].class);
        ArgumentCaptor<byte[]> updated = ArgumentCaptor.forClass(byte[].class);
        verify(connection.scriptingCommands()).eval(script.capture(), eq(ReturnType.INTEGER), eq(1), key.capture(),
                old.capture(), updated.capture());
        assertThat(new String(key.getValue(), StandardCharsets.UTF_8))
            .isEqualTo("data-gateway:login_user_token:test-token");
        assertThat(old.getValue()).isEqualTo(original);
        LoginUserInfo selected = (LoginUserInfo) serializer.deserialize(updated.getValue());
        assertThat(selected.getTenantId()).isEqualTo("other");
        assertThat(selected.getId()).isEqualTo(7L);
        assertThat(selected.getUsername()).isEqualTo("manager");
        assertThat(selected.getStatus()).isTrue();
        String lua = new String(script.getValue(), StandardCharsets.UTF_8);
        assertThat(lua).contains("old ~= ARGV[1]", "PTTL", "ttl <= 0", "'PX', ttl");
    }

    /**
     * 读取前已经过期的会话不能重新创建。
     */
    @Test
    void missingSessionCannotBeRecreated() {
        when(connection.stringCommands().get(any())).thenReturn(null);
        assertThatThrownBy(() -> store.changeTenant("test-token", "other")).isInstanceOf(LoginExpireException.class);
        verify(connection.scriptingCommands(), never()).eval(any(), any(), anyInt(), any(byte[][].class));
    }

    /**
     * 读取后退出、过期或无 TTL 的会话由原子命令拒绝，不执行无条件写回。
     */
    @Test
    void rejectsSessionDeletedOrExpiredBetweenReadAndUpdate() {
        scriptResult(0L);
        assertThatThrownBy(() -> store.changeTenant("test-token", "other")).isInstanceOf(LoginExpireException.class);
    }

    /**
     * 缓存记录无有效身份或租户时拒绝切换。
     *
     * @param state 无效登录记录状态
     */
    @ParameterizedTest
    @ValueSource(strings = { "missing-id", "disabled", "missing-status", "missing-tenant" })
    void rejectsInvalidSession(String state) {
        LoginUserInfo user = user();
        switch (state) {
            case "missing-id" -> user.setId(null);
            case "disabled" -> user.setStatus(false);
            case "missing-status" -> user.setStatus(null);
            case "missing-tenant" -> user.setTenantId(null);
            default -> throw new IllegalArgumentException(state);
        }
        when(connection.stringCommands().get(any())).thenReturn(serializer.serialize(user));
        assertThatThrownBy(() -> store.changeTenant("test-token", "other")).isInstanceOf(LoginExpireException.class);
    }

    /**
     * 并发切换覆盖旧字节时，重新读取后有限重试。
     */
    @Test
    void retriesConcurrentChangeWithoutBlindOverwrite() {
        when(connection.scriptingCommands().eval(any(), eq(ReturnType.INTEGER), eq(1),
                any(byte[].class), any(byte[].class), any(byte[].class))).thenReturn(-1L, 1L);
        store.changeTenant("test-token", "other");
        verify(connection.stringCommands(), times(2)).get(any());
    }

    /**
     * 持续竞争有界失败，不循环等待也不绕过 CAS。
     */
    @Test
    void boundsConcurrentChangeRetries() {
        scriptResult(-1L);
        assertThatThrownBy(() -> store.changeTenant("test-token", "other")).isInstanceOf(IllegalStateException.class);
        verify(connection.stringCommands(), times(3)).get(any());
    }

    /**
     * Redis 不可用时直接传播，不降级为本地或无状态租户。
     */
    @Test
    void propagatesCacheFailure() {
        when(connection.stringCommands().get(any())).thenThrow(new IllegalStateException("test-redis-unavailable"));
        assertThatThrownBy(() -> store.changeTenant("test-token", "other"))
            .isInstanceOf(IllegalStateException.class).hasMessage("test-redis-unavailable");
    }

    private void scriptResult(long result) {
        when(connection.scriptingCommands().eval(any(), eq(ReturnType.INTEGER), eq(1),
                any(byte[].class), any(byte[].class), any(byte[].class))).thenReturn(result);
    }

    private LoginUserInfo user() {
        LoginUserInfo user = new LoginUserInfo();
        user.setId(7L);
        user.setUsername("manager");
        user.setStatus(true);
        user.setTenantId("master");
        return user;
    }

}
