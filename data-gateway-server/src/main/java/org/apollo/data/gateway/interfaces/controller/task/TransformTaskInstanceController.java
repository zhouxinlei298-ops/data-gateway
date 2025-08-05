package org.apollo.data.gateway.interfaces.controller.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.task.TransformTaskInstanceService;
import org.apollo.data.gateway.domain.model.dto.task.*;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;
import org.phoenix.annotation.response.IgnoreResponseWrap;
import org.phoenix.annotation.response.Response;
import org.phoenix.core.base.result.R;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 数据转换任务实例 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/transform-task-instance")
@Api(tags = {"数据转换任务实例管理"})
@RequiredArgsConstructor
public class TransformTaskInstanceController {

    private final TransformTaskInstanceService transformTaskInstanceService;

    /**
     * 数据转换任务实例分页查询
     *
     * @param current:                  当前页
     * @param size:                     分页显示数量
     * @param transformTaskInstanceDto: 数据转换任务实例DTO分页查询对象
     * @return Page<TransformTaskInstance>
     */
    @ApiOperation(value = "数据转换任务实例分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<TransformTaskInstanceVO> transformTaskInstancePage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                                   @RequestBody TransformTaskInstanceDTO transformTaskInstanceDto) {
        return transformTaskInstanceService.page(new Page<>(current, size), transformTaskInstanceDto);
    }


    /**
     * 数据转换任务实例列表查询
     *
     * @param transformTaskInstanceDto: 数据转换任务实例DTO列表查询对象
     * @return List<TransformTaskInstanceVO>
     */
    @ApiOperation(value = "数据转换任务实例列表查询", httpMethod = "POST", response = TransformTaskInstanceVO.class)
    @PostMapping("/list")
    public List<TransformTaskInstanceVO> transformTaskInstanceList(@RequestBody TransformTaskInstanceDTO transformTaskInstanceDto) {
        return transformTaskInstanceService.list(transformTaskInstanceDto);
    }

    /**
     * 数据转换任务实例详情查询
     *
     * @param id id
     * @return TransformTaskInstanceVO
     */
    @ApiOperation(value = "数据转换任务实例详情查询", httpMethod = "GET", response = TransformTaskInstanceVO.class)
    @GetMapping("/getById")
    public TransformTaskInstanceVO getTransformTaskInstanceById(
            @RequestParam(value = "id") Long id,
            @RequestParam(value = "month")
            @JsonDeserialize(using = LocalDateDeserializer.class)
            @JsonSerialize(using = LocalDateSerializer.class)
            @DateTimeFormat(pattern = "yyyy-MM-dd")
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "GMT+8")
            LocalDate month) {
        return transformTaskInstanceService.getById(id, month);
    }

    /**
     * 数据转换任务实例新增
     *
     * @param transformTaskInstanceSaveDTO: 数据转换任务实例新增DTO
     * @return boolean
     */
    @ApiOperation(value = "数据转换任务实例新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveTransformTaskInstance(@Validated @RequestBody TransformTaskInstanceSaveDTO transformTaskInstanceSaveDTO) {
        return transformTaskInstanceService.save(transformTaskInstanceSaveDTO);
    }


    /**
     * 数据转换任务实例修改
     *
     * @param transformTaskInstanceUpdateDTO: 数据转换任务实例修改DTO
     * @return boolean
     */
    @ApiOperation(value = "数据转换任务实例修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateTransformTaskInstance(@Validated @RequestBody TransformTaskInstanceUpdateDTO transformTaskInstanceUpdateDTO) {
        return transformTaskInstanceService.updateById(transformTaskInstanceUpdateDTO);
    }

    @ApiOperation(value = "执行任务实例", httpMethod = "POST", response = boolean.class)
    @PostMapping("/executeData")
    @IgnoreResponseWrap
    public R<Boolean> executeData(@Validated @RequestBody TransformTaskInstanceExecuteDataDTO executeDataDto) {
        return transformTaskInstanceService.executeData(executeDataDto);
    }


    /**
     * 数据转换任务实例删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "数据转换任务实例删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id,
                              @RequestParam(value = "month")
                              @JsonDeserialize(using = LocalDateDeserializer.class)
                              @JsonSerialize(using = LocalDateSerializer.class)
                              @DateTimeFormat(pattern = "yyyy-MM-dd")
                              @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "GMT+8")
                              LocalDate month) {
        return transformTaskInstanceService.deleteById(id, month);
    }

    @ApiOperation(value = "清理数据转换任务实例", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/clearTaskInstance")
    public boolean clearTaskInstance(@RequestBody ClearTaskInstanceDTO clearTaskInstanceDto) {
        return transformTaskInstanceService.clearTaskInstance(clearTaskInstanceDto);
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
        return transformTaskInstanceService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param transformTaskInstanceDto 数据转换任务实例导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody TransformTaskInstanceDTO transformTaskInstanceDto, HttpServletResponse response) {
        transformTaskInstanceService.exportData(transformTaskInstanceDto, response);
    }

}
