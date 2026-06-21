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
import org.apollo.data.gateway.application.service.task.TransformTaskLogService;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskLogVO;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * 任务调用日志 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/transform-task-log")
@Tag(name = "任务调用日志管理")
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
    @Operation(summary = "任务调用日志分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "任务调用日志分页查询")
    @PostMapping("/page")
    public Page<TransformTaskLogVO> transformTaskLogPage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                         @RequestBody TransformTaskLogDTO transformTaskLogDto) {
        return transformTaskLogService.page(new Page<>(current, size), transformTaskLogDto);
    }

    /**
     * 任务调用日志详情查询
     *
     * @param id id
     * @return TransformTaskLogVO
     */
    @Operation(summary = "任务调用日志详情查询", method = "GET")
    @HttpRequestLog(value = "任务调用日志详情查询")
    @GetMapping("/getById")
    public TransformTaskLogVO getTransformTaskLogById(@RequestParam(value = "id") Long id) {
        return transformTaskLogService.getById(id);
    }

    /**
     * 任务调用日志删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "任务调用日志删除", method = "DELETE")
    @HttpRequestLog(value = "任务调用日志删除")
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
    @Operation(summary = "Excel导入", method = "POST")
    @HttpRequestLog(value = "Excel导入")
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return transformTaskLogService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param transformTaskLogDto 任务调用日志导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody TransformTaskLogDTO transformTaskLogDto, HttpServletResponse response) {
        transformTaskLogService.exportData(transformTaskLogDto, response);
    }

}
