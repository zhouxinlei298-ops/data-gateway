package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.UsersService;
import org.apollo.data.gateway.domain.convert.system.UsersConvert;
import org.apollo.data.gateway.domain.model.dto.system.UserDTO;
import org.apollo.data.gateway.domain.model.dto.system.UserSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.UsersUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.UsersVO;
import org.apollo.data.gateway.domain.repository.system.UsersRepository;
import org.apollo.data.gateway.infrastructure.entity.system.Users;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 系统用户 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UsersServiceImpl implements UsersService {

    private final UsersRepository usersRepository;

    /**
     * 分页条件查询
     *
     * @param userDto: 系统用户DTO对象
     * @param page:    分页入参
     * @return Page<UsersVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<UsersVO> page(Page<Users> page, UserDTO userDto) {
        queryPageCheck(userDto);
        Users users = convertPageQueryUsers(userDto);
        QueryWrapper<Users> queryWrapper = new QueryWrapper<>(users);
        buildPageQueryWrapper(users, queryWrapper);
        Page<Users> usersPage = usersRepository.page(page, queryWrapper);
        return assignment(convertUsersVoPage(usersPage));
    }

    /**
     * 分页条件检查
     *
     * @param userDto: 系统用户DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(UserDTO userDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param userDto: 系统用户DTO对象
     * @return Users
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Users convertPageQueryUsers(UserDTO userDto) {
        return UsersConvert.INSTANCE.convertUsers(userDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param users:        系统用户
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(Users users, QueryWrapper<Users> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param usersVOPage: 分页显示VO
     * @return Page<Users>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<UsersVO> assignment(Page<UsersVO> usersVOPage) {
        usersVOPage.getRecords().forEach(usersVO -> {
        });
        return usersVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<Users>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<UsersVO> convertUsersVoPage(Page<Users> page) {
        return UsersConvert.INSTANCE.convertUsersVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param userDto: 系统用户DTO对象
     * @return List<UsersVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<UsersVO> list(UserDTO userDto) {
        queryListCheck(userDto);
        Users users = convertUsersListQuery(userDto);
        QueryWrapper<Users> queryWrapper = new QueryWrapper<>(users);
        buildListQueryWrapper(users, queryWrapper);
        List<Users> usersList = usersRepository.list(queryWrapper);
        List<UsersVO> usersVoList = convertUsersVoList(usersList);
        return assignment(usersVoList);
    }

    /**
     * 集合条件检查
     *
     * @param userDto: 系统用户DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(UserDTO userDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param userDto: 系统用户DTO对象
     * @return Page<Users>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Users convertUsersListQuery(UserDTO userDto) {
        return UsersConvert.INSTANCE.convertUsers(userDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param users:        系统用户
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(Users users, QueryWrapper<Users> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param usersList: 系统用户列表
     * @return List<UsersVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<UsersVO> convertUsersVoList(List<Users> usersList) {
        return UsersConvert.INSTANCE.convertUsersVoList(usersList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param usersVoList: 系统用户VO列表
     * @return List<Users>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<UsersVO> assignment(List<UsersVO> usersVoList) {
        usersVoList.forEach(usersVO -> {
        });
        return usersVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return UsersVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public UsersVO getById(Long id) {
        Users users = usersRepository.getById(id);
        UsersVO usersVo = convertUsersVo(users);
        return assignment(usersVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param users: 系统用户
     * @return UsersVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private UsersVO convertUsersVo(Users users) {
        return UsersConvert.INSTANCE.convertUsersVo(users);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param usersVO: 系统用户VO
     * @return Users
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private UsersVO assignment(UsersVO usersVO) {
        return usersVO;
    }

    /**
     * 新增系统用户
     *
     * @param userSaveDto 系统用户新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(UserSaveDTO userSaveDto) {
        saveCheck(userSaveDto);
        Users users = convertUsersSaveModel(userSaveDto);
        return usersRepository.save(users);
    }

    /**
     * 保存检查
     *
     * @param userSaveDto: 系统用户保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(UserSaveDTO userSaveDto) {

    }

    /**
     * 新增模型转换
     *
     * @param userSaveDto: 系统用户保存Dto
     * @return Users
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Users convertUsersSaveModel(UserSaveDTO userSaveDto) {
        return UsersConvert.INSTANCE.convertUsers(userSaveDto);
    }

    /**
     * 修改系统用户
     *
     * @param usersUpdateDto 系统用户修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(UsersUpdateDTO usersUpdateDto) {
        updateCheck(usersUpdateDto);
        Users users = convertUpdateUsersModel(usersUpdateDto);
        LambdaUpdateWrapper<Users> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(users, lambdaUpdateWrapper);
        return usersRepository.update(users, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param usersUpdateDto: 系统用户更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(UsersUpdateDTO usersUpdateDto) {

    }

    /**
     * 构建修改条件
     *
     * @param users:         系统用户
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(Users users, LambdaUpdateWrapper<Users> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(Users::getId, users.getId());
    }

    /**
     * 修改模型转换
     *
     * @param usersUpdateDto: 系统用户更新对象
     * @return Users
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public Users convertUpdateUsersModel(UsersUpdateDTO usersUpdateDto) {
        ArgumentAssert.notNull(usersUpdateDto.getId(), "id不能为空");
        return UsersConvert.INSTANCE.convertUsers(usersUpdateDto);
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        return usersRepository.removeById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Integer importExcel(MultipartFile multipartFile) {
        return 0;
    }

    /**
     * Excel导出
     *
     * @param userDto  系统用户导出DTO
     * @param response http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(UserDTO userDto, HttpServletResponse response) {

    }
}

