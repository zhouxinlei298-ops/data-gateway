package org.apollo.data.gateway.interfaces.controller.task;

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
import org.apollo.data.gateway.application.service.task.TransformTaskService;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
@ResponseResult
@RestController
@RequestMapping("/admin/transform-task")
@Tag(name = "数据转换任务表管理")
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
    @Operation(summary = "数据转换任务表分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "数据转换任务表分页查询")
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
    @Operation(summary = "数据转换任务表列表查询", method = "POST")
    @HttpRequestLog(value = "数据转换任务表列表查询")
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
    @Operation(summary = "数据转换任务表详情查询", method = "GET")
    @HttpRequestLog(value = "数据转换任务表详情查询")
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
    @Operation(summary = "数据转换任务表新增", method = "POST")
    @HttpRequestLog(value = "数据转换任务表新增")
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
    @Operation(summary = "数据转换任务表修改", method = "POST")
    @HttpRequestLog(value = "数据转换任务表修改")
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
    @Operation(summary = "数据转换任务表删除", method = "DELETE")
    @HttpRequestLog(value = "数据转换任务表删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return transformTaskService.deleteById(id);
    }

    /**
     * JSON任务配置导入；未传导入方式时默认按覆盖导入执行。
     *
     * @param multipartFile: JSON配置文件
     * @return Boolean
     */
    @Operation(summary = "任务配置JSON导入", method = "POST")
    @HttpRequestLog(value = "任务配置JSON导入")
    @PostMapping("/import")
    public Boolean importData(@RequestParam("file") MultipartFile multipartFile,
                              @RequestParam(value = "importMode", required = false)
                              @Parameter(description = "导入方式：FULL_COVER-全量覆盖；不传默认UPDATE_COVER") String importMode) throws IOException {
        return transformTaskService.importExcel(multipartFile, importMode);
    }

    /**
     * JSON任务配置覆盖导入
     *
     * @param multipartFile JSON配置文件
     * @return Boolean
     */
    @Operation(summary = "任务配置JSON覆盖导入", method = "POST")
    @HttpRequestLog(value = "任务配置JSON覆盖导入")
    @PostMapping("/import/task-cover")
    public Boolean importDataCoverTask(@RequestParam("file") MultipartFile multipartFile) throws IOException {
        return transformTaskService.importExcelCoverTask(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param transformTaskDto 数据转换任务表导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody TransformTaskDTO transformTaskDto, HttpServletResponse response) {
        transformTaskService.exportData(transformTaskDto, response);
    }

    /**
     * 刷新任务缓存
     *
     * @param transformTaskDto 数据转换任务查询DTO
     * @return Boolean
     */
    @Operation(summary = "刷新任务缓存", method = "POST")
    @HttpRequestLog(value = "刷新任务缓存")
    @PostMapping("/refreshCache")
    public boolean refreshCache(@RequestBody TransformTaskDTO transformTaskDto) {
        return transformTaskService.refreshCache(transformTaskDto);
    }

}
