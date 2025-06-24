package org.apollo.data.gateway.interfaces.controller.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.task.TransformTaskLogService;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskLogVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 任务调用日志 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/transform-task-log")
@Api(tags = {"任务调用日志管理"})
@RequiredArgsConstructor
public class TransformTaskLogController {

    private final TransformTaskLogService transformTaskLogService;

    /**
     * 任务调用日志分页查询
     *
     * @param current:             当前页
     * @param size:                分页显示数量
     * @param transformTaskLogDto: 任务调用日志DTO分页查询对象
     * @return Page<TransformTaskLog>
     */
    @ApiOperation(value = "任务调用日志分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
    @PostMapping("/page")
    public Page<TransformTaskLogVO> transformTaskLogPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                         @RequestBody TransformTaskLogDTO transformTaskLogDto) {
        return transformTaskLogService.page(new Page<>(current, size), transformTaskLogDto);
    }


    /**
     * 任务调用日志列表查询
     *
     * @param transformTaskLogDto: 任务调用日志DTO列表查询对象
     * @return List<TransformTaskLogVO>
     */
    @ApiOperation(value = "任务调用日志列表查询", httpMethod = "POST", response = TransformTaskLogVO.class)
    @PostMapping("/list")
    public List<TransformTaskLogVO> transformTaskLogList(@RequestBody TransformTaskLogDTO transformTaskLogDto) {
        return transformTaskLogService.list(transformTaskLogDto);
    }

    /**
     * 任务调用日志详情查询
     *
     * @param id id
     * @return TransformTaskLogVO
     */
    @ApiOperation(value = "任务调用日志详情查询", httpMethod = "GET", response = TransformTaskLogVO.class)
    @GetMapping("/getById")
    public TransformTaskLogVO getTransformTaskLogById(@RequestParam(value = "id") Long id) {
        return transformTaskLogService.getById(id);
    }

    /**
     * 任务调用日志新增
     *
     * @param transformTaskLogSaveDTO: 任务调用日志新增DTO
     * @return boolean
     */
    @ApiOperation(value = "任务调用日志新增", httpMethod = "POST", response = Boolean.class)
    @PostMapping("/save")
    public boolean saveTransformTaskLog(@Validated @RequestBody TransformTaskLogSaveDTO transformTaskLogSaveDTO) {
        return transformTaskLogService.save(transformTaskLogSaveDTO);
    }


    /**
     * 任务调用日志修改
     *
     * @param transformTaskLogUpdateDTO: 任务调用日志修改DTO
     * @return boolean
     */
    @ApiOperation(value = "任务调用日志修改", httpMethod = "POST", response = boolean.class)
    @PostMapping("/update")
    public boolean updateTransformTaskLog(@Validated @RequestBody TransformTaskLogUpdateDTO transformTaskLogUpdateDTO) {
        return transformTaskLogService.updateById(transformTaskLogUpdateDTO);
    }


    /**
     * 任务调用日志删除
     *
     * @param id id
     * @return Boolean
     */
    @ApiOperation(value = "任务调用日志删除", httpMethod = "DELETE", response = boolean.class)
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return transformTaskLogService.deleteById(id);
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
        return transformTaskLogService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param transformTaskLogDto 任务调用日志导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody TransformTaskLogDTO transformTaskLogDto, HttpServletResponse response) {
        transformTaskLogService.exportData(transformTaskLogDto, response);
    }

}
