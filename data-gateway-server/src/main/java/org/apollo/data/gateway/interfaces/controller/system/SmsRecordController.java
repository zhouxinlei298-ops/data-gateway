package org.apollo.data.gateway.interfaces.controller.system;

import cn.hutool.core.util.IdUtil;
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
import org.apollo.data.gateway.domain.model.vo.system.SmsRecordVO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO;

import org.apollo.data.gateway.application.service.system.SmsRecordService;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 短信消息记录 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 */
@Slf4j
@Response
@RestController
@RequestMapping("/sms-record")
@Api(tags = {"短信消息记录管理"})
@RequiredArgsConstructor
public class SmsRecordController {

    private final SmsRecordService smsRecordService;

    /**
     * 短信消息记录分页查询
     *
     * @param current: 当前页
     * @param size: 分页显示数量
     * @param smsRecordDto: 短信消息记录DTO分页查询对象
     * @return Page<SmsRecord>
     */
    @ApiOperation(value = "短信消息记录分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
        @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
        @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<SmsRecordVO> smsRecordPage(@RequestParam(value="current") Integer current,@RequestParam(value="size") Integer size,
                                                    @RequestBody SmsRecordDTO smsRecordDto) {
        return smsRecordService.page(new Page<>(current, size), smsRecordDto);
    }


    /**
     * 短信消息记录列表查询
     *
     * @param smsRecordDto: 短信消息记录DTO列表查询对象
     * @return List<SmsRecordVO>
     */
    @ApiOperation(value = "短信消息记录列表查询", httpMethod = "POST", response = SmsRecordVO.class)
    @PostMapping("/list")
    public List<SmsRecordVO> smsRecordList(@RequestBody SmsRecordDTO smsRecordDto) {
        return smsRecordService.list(smsRecordDto);
    }

    /**
     * 短信消息记录详情查询
     *
     * @param id id
     * @return SmsRecordVO
     */
    @ApiOperation(value = "短信消息记录详情查询", httpMethod = "GET", response = SmsRecordVO.class)
    @GetMapping("/getById")
    public SmsRecordVO getSmsRecordById(@RequestParam(value="id") Long id) {
        return smsRecordService.getById(id);
    }

    /**
     * 短信消息记录新增
     *
     * @param smsRecordSaveDTO: 短信消息记录新增DTO
     * @return boolean
     */
    @ApiOperation(value = "短信消息记录新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveSmsRecord(@Validated @RequestBody SmsRecordSaveDTO smsRecordSaveDTO) {
        return smsRecordService.save(smsRecordSaveDTO);
    }


    /**
     * 短信消息记录修改
     *
     * @param smsRecordUpdateDTO: 短信消息记录修改DTO
     * @return boolean
     */
    @ApiOperation(value = "短信消息记录修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateSmsRecord(@Validated @RequestBody SmsRecordUpdateDTO smsRecordUpdateDTO) {
        return smsRecordService.updateById(smsRecordUpdateDTO);
    }


    /**
     * 短信消息记录删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "短信消息记录删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value="id") Long id) {
        return smsRecordService.deleteById(id);
    }

    /**
     * Excel导入
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return smsRecordService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     * @param smsRecordDto 短信消息记录导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody SmsRecordDTO smsRecordDto, HttpServletResponse response) {
        smsRecordService.exportData(smsRecordDto,response);
    }
}
