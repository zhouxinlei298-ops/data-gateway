package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.UserRepository;
import org.apollo.data.gateway.infrastructure.entity.system.User;
import org.apollo.data.gateway.infrastructure.mapper.UserMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 系统用户 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class UserRepositoryImpl extends ServiceImpl<UserMapper, User> implements UserRepository {


    @Override
    public User getByUsername(String username) {
        return getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username).last("limit 1"));
    }
}
