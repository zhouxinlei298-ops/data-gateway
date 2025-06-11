package org.apollo.data.gateway.domain.repository.system;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.system.User;

/**
 * <p>
 * 系统用户 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface UserRepository extends IService<User> {

    /**
     * 根据账户查询用户
     *
     * @param username 账户
     * @return User
     */
    User getByUsername(String username);
}
