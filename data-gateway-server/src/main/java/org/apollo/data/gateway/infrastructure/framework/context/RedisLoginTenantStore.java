package org.apollo.data.gateway.infrastructure.framework.context;

import cn.hutool.core.util.StrUtil;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.support.LoginExpireException;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;

/**
 * 使用登录缓存原始字节进行 CAS 更新，避免序列化格式差异及并发退出后的会话复活。
 *
 * <p>
 * Lua 只替换仍存在且具有有效期的相同记录，保留执行时剩余 TTL；不会续期或创建会话。
 *
 * @author zhouxinlei
 * @see LoginUserInfo
 * @since 2026-10-20
 */
@Component
public class RedisLoginTenantStore {

    private static final byte[] CHANGE_TENANT_SCRIPT = ("local old = redis.call('GET', KEYS[1]); "
            + "if not old then return 0 end; " + "if old ~= ARGV[1] then return -1 end; "
            + "local ttl = redis.call('PTTL', KEYS[1]); " + "if ttl <= 0 then return 0 end; "
            + "redis.call('SET', KEYS[1], ARGV[2], 'PX', ttl); return 1;")
            .getBytes(StandardCharsets.UTF_8);

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 创建与现有登录缓存使用相同序列化器的租户存储。
     *
     * @param redisTemplate 现有登录缓存 Redis 模板
     */
    public RedisLoginTenantStore(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 更新当前 token 的选中租户，竞争时有限重试；过期、无效或缓存异常均失败关闭。
     *
     * @param token    已认证的登录 token
     * @param tenantId 已校验的目标租户 ID
     */
    public void changeTenant(String token, String tenantId) {
        Assert.hasText(token, "登录凭据不能为空");
        Assert.hasText(tenantId, "租户ID不能为空");
        byte[] key = redisTemplate.getStringSerializer().serialize(StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, token));
        @SuppressWarnings("unchecked")
        RedisSerializer<Object> serializer = (RedisSerializer<Object>) redisTemplate.getValueSerializer();
        for (int attempt = 0; attempt < 3; attempt++) {
            Long result = redisTemplate.execute((RedisCallback<Long>) connection -> {
                byte[] original = null;
                if (key != null) {
                    original = connection.stringCommands().get(key);
                }
                if (original == null) {
                    throw new LoginExpireException();
                }
                LoginUserInfo user = JsonUtils.getJson()
                        .toJavaObject(serializer.deserialize(original), LoginUserInfo.class);
                if (user == null || user.getId() == null || !Boolean.TRUE.equals(user.getStatus())
                        || !StringUtils.hasText(user.getTenantId())) {
                    throw new LoginExpireException();
                }
                user.setTenantId(tenantId);
                byte[] updated = serializer.serialize(user);
                return connection.scriptingCommands()
                        .eval(CHANGE_TENANT_SCRIPT, ReturnType.INTEGER, 1, key, original, updated);
            });
            if (Long.valueOf(1).equals(result)) {
                return;
            }
            if (!Long.valueOf(-1).equals(result)) {
                throw new LoginExpireException();
            }
        }
        throw new IllegalStateException("租户上下文正在变更，请重试");
    }

}
