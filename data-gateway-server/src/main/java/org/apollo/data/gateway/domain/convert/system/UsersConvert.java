package org.apollo.data.gateway.domain.convert.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.UserDTO;
import org.apollo.data.gateway.domain.model.dto.system.UserSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.UsersUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.UsersVO;
import org.apollo.data.gateway.infrastructure.entity.system.Users;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 系统用户 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface UsersConvert {

    UsersConvert INSTANCE = Mappers.getMapper(UsersConvert.class);

    /**
     * usersDto转换为Users
     *
     * @param userDto 系统用户DTO对象
     * @return Users
     */
    Users convertUsers(UserDTO userDto);

    /**
     * usersSaveDto转换为Users
     *
     * @param userSaveDto 系统用户保存对象
     * @return Users
     */
    Users convertUsers(UserSaveDTO userSaveDto);

    /**
     * usersUpdateDto转换为Users
     *
     * @param usersUpdateDto 系统用户更新对象
     * @return Users
     */
    Users convertUsers(UsersUpdateDTO usersUpdateDto);

    /**
     * Users转换为UsersVO
     *
     * @param users 系统用户DTO对象
     * @return UsersVO
     */
    UsersVO convertUsersVo(Users users);

    /**
     * users列表转换为UsersVO列表
     *
     * @param usersList 系统用户列表
     * @return List<UsersVO>
     */
    List<UsersVO> convertUsersVoList(List<Users> usersList);

    /**
     * 系统用户分页对象转换为UsersVO分页对象
     *
     * @param usersPage 系统用户分页对象
     * @return Page<UsersVO>
     */
    Page<UsersVO> convertUsersVoPage(Page<Users> usersPage);
}
