package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.UsersRepository;
import org.apollo.data.gateway.infrastructure.entity.system.Users;
import org.apollo.data.gateway.infrastructure.mapper.UsersMapper;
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
public class UsersRepositoryImpl extends ServiceImpl<UsersMapper, Users> implements UsersRepository {

}
