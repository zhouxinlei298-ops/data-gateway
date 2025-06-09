package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.UsersService;
import org.apollo.data.gateway.domain.model.dto.system.UserDTO;
import org.apollo.data.gateway.domain.model.dto.system.UserSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.UsersUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.UsersVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 系统用户 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/users")
@Api(tags = {"系统用户管理"})
@RequiredArgsConstructor
public class UsersController {

    private final UsersService usersService;

    /**
     * 系统用户分页查询
     *
     * @param current: 当前页
     * @param size:    分页显示数量
     * @param userDto: 系统用户DTO分页查询对象
     * @return Page<Users>
     */
    @ApiOperation(value = "系统用户分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<UsersVO> usersPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                   @RequestBody UserDTO userDto) {
        return usersService.page(new Page<>(current, size), userDto);
    }


    /**
     * 系统用户列表查询
     *
     * @param userDto: 系统用户DTO列表查询对象
     * @return List<UsersVO>
     */
    @ApiOperation(value = "系统用户列表查询", httpMethod = "POST", response = UsersVO.class)
    @PostMapping("/list")
    public List<UsersVO> usersList(@RequestBody UserDTO userDto) {
        return usersService.list(userDto);
    }

    /**
     * 系统用户详情查询
     *
     * @param id id
     * @return UsersVO
     */
    @ApiOperation(value = "系统用户详情查询", httpMethod = "GET", response = UsersVO.class)
    @GetMapping("/getById")
    public UsersVO getUsersById(@RequestParam(value = "id") Long id) {
        return usersService.getById(id);
    }

    /**
     * 系统用户新增
     *
     * @param userSaveDto: 系统用户新增DTO
     * @return boolean
     */
    @ApiOperation(value = "系统用户新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveUsers(@Validated @RequestBody UserSaveDTO userSaveDto) {
        return usersService.save(userSaveDto);
    }


    /**
     * 系统用户修改
     *
     * @param usersUpdateDTO: 系统用户修改DTO
     * @return boolean
     */
    @ApiOperation(value = "系统用户修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateUsers(@Validated @RequestBody UsersUpdateDTO usersUpdateDTO) {
        return usersService.updateById(usersUpdateDTO);
    }


    /**
     * 系统用户删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "系统用户删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return usersService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return usersService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param userDto 系统用户导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody UserDTO userDto, HttpServletResponse response) {
        usersService.exportData(userDto, response);
    }

}
