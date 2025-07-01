package org.apollo.data.gateway.interfaces.controller.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.task.TransformTaskService;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * <p>
 * 数据转换任务表 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/transform-task")
@Api(tags = {"数据转换任务表管理"})
@RequiredArgsConstructor
public class TransformTaskController {

    private final TransformTaskService transformTaskService;

    /**
     * 数据转换任务表分页查询
     *
     * @param current:          当前页
     * @param size:             分页显示数量
     * @param transformTaskDto: 数据转换任务表DTO分页查询对象
     * @return Page<TransformTask>
     */
    @ApiOperation(value = "数据转换任务表分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<TransformTaskVO> transformTaskPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                   @RequestBody TransformTaskDTO transformTaskDto) {
        return transformTaskService.page(new Page<>(current, size), transformTaskDto);
    }


    /**
     * 数据转换任务表列表查询
     *
     * @param transformTaskDto: 数据转换任务表DTO列表查询对象
     * @return List<TransformTaskVO>
     */
    @ApiOperation(value = "数据转换任务表列表查询", httpMethod = "POST", response = TransformTaskVO.class)
    @PostMapping("/list")
    public List<TransformTaskVO> transformTaskList(@RequestBody TransformTaskDTO transformTaskDto) {
        return transformTaskService.list(transformTaskDto);
    }

    /**
     * 数据转换任务表详情查询
     *
     * @param id id
     * @return TransformTaskVO
     */
    @ApiOperation(value = "数据转换任务表详情查询", httpMethod = "GET", response = TransformTaskVO.class)
    @GetMapping("/getById")
    public TransformTaskVO getTransformTaskById(@RequestParam(value = "id") Long id) {
        return transformTaskService.getById(id);
    }

    /**
     * 数据转换任务表新增
     *
     * @param transformTaskSaveDTO: 数据转换任务表新增DTO
     * @return boolean
     */
    @ApiOperation(value = "数据转换任务表新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveTransformTask(@Validated @RequestBody TransformTaskSaveDTO transformTaskSaveDTO) {
        return transformTaskService.save(transformTaskSaveDTO);
    }


    /**
     * 数据转换任务表修改
     *
     * @param transformTaskUpdateDTO: 数据转换任务表修改DTO
     * @return boolean
     */
    @ApiOperation(value = "数据转换任务表修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateTransformTask(@Validated @RequestBody TransformTaskUpdateDTO transformTaskUpdateDTO) {
        return transformTaskService.updateById(transformTaskUpdateDTO);
    }


    /**
     * 数据转换任务表删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "数据转换任务表删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return transformTaskService.deleteById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     */
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Boolean importData(@RequestParam("file") MultipartFile multipartFile) throws IOException {
        return transformTaskService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param transformTaskDto 数据转换任务表导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody TransformTaskDTO transformTaskDto, HttpServletResponse response) {
        transformTaskService.exportData(transformTaskDto, response);
    }

}
