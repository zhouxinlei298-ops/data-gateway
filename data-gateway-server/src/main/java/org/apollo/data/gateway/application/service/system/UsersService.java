package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.UserDTO;
import org.apollo.data.gateway.domain.model.dto.system.UserSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.UsersUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.UsersVO;
import org.apollo.data.gateway.infrastructure.entity.system.Users;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 系统用户 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface UsersService {


    /**
     * 系统用户分页条件查询
     *
     * @param page     分页入参
     * @param userDto: 系统用户DTO分页查询对象
     * @return Page<UsersVO>
     */
    Page<UsersVO> page(Page<Users> page, UserDTO userDto);


    /**
     * 系统用户集合条件查询
     *
     * @param userDto: 系统用户DTO查询对象
     * @return List<UsersVO>
     */
    List<UsersVO> list(UserDTO userDto);


    /**
     * 根据id查询系统用户
     *
     * @param id id
     * @return UsersVO
     */
    UsersVO getById(Long id);

    /**
     * 新增系统用户
     *
     * @param userSaveDto 系统用户新增DTO
     * @return boolean
     */
    boolean save(UserSaveDTO userSaveDto);


    /**
     * 修改系统用户
     *
     * @param usersUpdateDto 系统用户修改DTO
     * @return boolean
     */
    boolean updateById(UsersUpdateDTO usersUpdateDto);


    /**
     * 根据id删除系统用户
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);


    /**
     * Excel导入
     *
     * @param multipartFile 文件
     * @return Integer
     */
    Integer importExcel(MultipartFile multipartFile);


    /**
     * Excel导出
     *
     * @param userDto  系统用户导出DTO
     * @param response http response
     */
    void exportData(UserDTO userDto, HttpServletResponse response);
}
