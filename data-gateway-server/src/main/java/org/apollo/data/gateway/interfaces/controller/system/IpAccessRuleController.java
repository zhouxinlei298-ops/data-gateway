package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.IpAccessRuleService;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.IpAccessRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.IpAccessRuleVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * IP访问规则 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/ip-access-rule")
@Tag(name = "IP访问规则管理")
@RequiredArgsConstructor
public class IpAccessRuleController {

    private final IpAccessRuleService ipAccessRuleService;

    /**
     * IP访问规则分页查询
     *
     * @param current:         当前页
     * @param size:            分页显示数量
     * @param ipAccessRuleDto: IP访问规则DTO分页查询对象
     * @return Page<IpAccessRule>
     */
    @Operation(summary = "IP访问规则分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "IP访问规则分页查询")
    @PostMapping("/page")
    public Page<IpAccessRuleVO> ipAccessRulePage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                 @RequestBody IpAccessRuleDTO ipAccessRuleDto) {
        return ipAccessRuleService.page(new Page<>(current, size), ipAccessRuleDto);
    }


    /**
     * IP访问规则列表查询
     *
     * @param ipAccessRuleDto: IP访问规则DTO列表查询对象
     * @return List<IpAccessRuleVO>
     */
    @Operation(summary = "IP访问规则列表查询", method = "POST")
    @HttpRequestLog(value = "IP访问规则列表查询")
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
    @Operation(summary = "IP访问规则详情查询", method = "GET")
    @HttpRequestLog(value = "IP访问规则详情查询")
    @GetMapping("/getById")
    public IpAccessRuleVO getIpAccessRuleById(@RequestParam(value = "id") Long id) {
        return ipAccessRuleService.getById(id);
    }

    /**
     * IP访问规则新增
     *
     * @param ipAccessRuleSaveDTO: IP访问规则新增DTO
     * @return boolean
     */
    @Operation(summary = "IP访问规则新增", method = "POST")
    @HttpRequestLog(value = "IP访问规则新增")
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
    @Operation(summary = "IP访问规则修改", method = "POST")
    @HttpRequestLog(value = "IP访问规则修改")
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
    @Operation(summary = "IP访问规则删除", method = "DELETE")
    @HttpRequestLog(value = "IP访问规则删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return ipAccessRuleService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @Operation(summary = "Excel导入", method = "POST")
    @HttpRequestLog(value = "Excel导入")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return ipAccessRuleService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param ipAccessRuleDto IP访问规则导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody IpAccessRuleDTO ipAccessRuleDto, HttpServletResponse response) {
        ipAccessRuleService.exportData(ipAccessRuleDto, response);
    }

}
