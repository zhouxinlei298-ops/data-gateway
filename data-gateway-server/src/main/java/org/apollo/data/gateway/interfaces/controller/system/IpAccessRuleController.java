package org.apollo.data.gateway.interfaces.controller.system;

import cn.hutool.core.net.NetUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.phoenix.annotation.response.Response;

import org.springframework.validation.annotation.Validated;
import io.swagger.annotations.Api;
import org.apollo.data.gateway.domain.model.vo.system.IpAccessRuleVO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleDTO;

import org.apollo.data.gateway.application.service.system.IpAccessRuleService;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * IP访问规则 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/ip-access-rule")
@Api(tags = {"IP访问规则管理"})
@RequiredArgsConstructor
public class IpAccessRuleController {

    private final IpAccessRuleService ipAccessRuleService;

    /**
     * IP访问规则分页查询
     *
     * @param current: 当前页
     * @param size: 分页显示数量
     * @param ipAccessRuleDto: IP访问规则DTO分页查询对象
     * @return Page<IpAccessRule>
     */
    @ApiOperation(value = "IP访问规则分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
        @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
        @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<IpAccessRuleVO> ipAccessRulePage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody IpAccessRuleDTO ipAccessRuleDto) {
        return ipAccessRuleService.page(new Page<>(current, size), ipAccessRuleDto);
    }


    /**
     * IP访问规则列表查询
     *
     * @param ipAccessRuleDto: IP访问规则DTO列表查询对象
     * @return List<IpAccessRuleVO>
     */
    @ApiOperation(value = "IP访问规则列表查询", httpMethod = "POST", response = IpAccessRuleVO.class)
    @PostMapping("/list")
    public List<IpAccessRuleVO> ipAccessRuleList(@RequestBody IpAccessRuleDTO ipAccessRuleDto) {
        return ipAccessRuleService.list(ipAccessRuleDto);
    }

    /**
     * IP访问规则详情查询
     *
     * @param id id
     * @return IpAccessRuleVO
     */
    @ApiOperation(value = "IP访问规则详情查询", httpMethod = "GET", response = IpAccessRuleVO.class)
    @GetMapping("/getById")
    public IpAccessRuleVO getIpAccessRuleById(@RequestParam(value="id") Long id) {
        return ipAccessRuleService.getById(id);
    }

    /**
     * IP访问规则新增
     *
     * @param ipAccessRuleSaveDTO: IP访问规则新增DTO
     * @return boolean
     */
    @ApiOperation(value = "IP访问规则新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveIpAccessRule(@Validated @RequestBody IpAccessRuleSaveDTO ipAccessRuleSaveDTO) {
        return ipAccessRuleService.save(ipAccessRuleSaveDTO);
    }


    /**
     * IP访问规则修改
     *
     * @param ipAccessRuleUpdateDTO: IP访问规则修改DTO
     * @return boolean
     */
    @ApiOperation(value = "IP访问规则修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateIpAccessRule(@Validated @RequestBody IpAccessRuleUpdateDTO ipAccessRuleUpdateDTO) {
        return ipAccessRuleService.updateById(ipAccessRuleUpdateDTO);
    }


    /**
     * IP访问规则删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "IP访问规则删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return ipAccessRuleService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return ipAccessRuleService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param ipAccessRuleDto IP访问规则导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody IpAccessRuleDTO ipAccessRuleDto, HttpServletResponse response) {
        ipAccessRuleService.exportData(ipAccessRuleDto,response);
    }

    public static void main(String[] args) {
        System.out.println(NetUtil.isInRange("172.16.0.1", "172.16.0.0/12"));
    }

}
