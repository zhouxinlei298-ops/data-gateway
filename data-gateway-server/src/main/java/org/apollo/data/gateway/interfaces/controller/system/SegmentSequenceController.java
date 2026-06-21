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
import org.apollo.data.gateway.application.service.system.SegmentSequenceService;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceDTO;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SegmentSequenceVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 自增序列 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/segment-sequence")
@Tag(name = "自增序列管理")
@RequiredArgsConstructor
public class SegmentSequenceController {

    private final SegmentSequenceService segmentSequenceService;

    /**
     * 自增序列分页查询
     *
     * @param current:            当前页
     * @param size:               分页显示数量
     * @param segmentSequenceDto: 自增序列DTO分页查询对象
     * @return Page<SegmentSequence>
     */
    @Operation(summary = "自增序列分页查询", method = "POST")
    @Parameters({
            @Parameter(name = "current", description = "当前页", example = "1"),
            @Parameter(name = "size", description = "分页显示数量", example = "10"),
    })
    @HttpRequestLog(value = "自增序列分页查询")
    @PostMapping("/page")
    public Page<SegmentSequenceVO> segmentSequencePage(@RequestParam(value = "current") Integer current, @RequestParam(value = "size") Integer size,
                                                       @RequestBody SegmentSequenceDTO segmentSequenceDto) {
        return segmentSequenceService.page(new Page<>(current, size), segmentSequenceDto);
    }


    /**
     * 自增序列列表查询
     *
     * @param segmentSequenceDto: 自增序列DTO列表查询对象
     * @return List<SegmentSequenceVO>
     */
    @Operation(summary = "自增序列列表查询", method = "POST")
    @HttpRequestLog(value = "自增序列列表查询")
    @PostMapping("/list")
    public List<SegmentSequenceVO> segmentSequenceList(@RequestBody SegmentSequenceDTO segmentSequenceDto) {
        return segmentSequenceService.list(segmentSequenceDto);
    }

    /**
     * 自增序列详情查询
     *
     * @param id id
     * @return SegmentSequenceVO
     */
    @Operation(summary = "自增序列详情查询", method = "GET")
    @HttpRequestLog(value = "自增序列详情查询")
    @GetMapping("/getById")
    public SegmentSequenceVO getSegmentSequenceById(@RequestParam(value = "id") Long id) {
        return segmentSequenceService.getById(id);
    }

    /**
     * 自增序列新增
     *
     * @param segmentSequenceSaveDTO: 自增序列新增DTO
     * @return boolean
     */
    @Operation(summary = "自增序列新增", method = "POST")
    @HttpRequestLog(value = "自增序列新增")
    @PostMapping("/save")
    public boolean saveSegmentSequence(@Validated @RequestBody SegmentSequenceSaveDTO segmentSequenceSaveDTO) {
        return segmentSequenceService.save(segmentSequenceSaveDTO);
    }


    /**
     * 自增序列修改
     *
     * @param segmentSequenceUpdateDTO: 自增序列修改DTO
     * @return boolean
     */
    @Operation(summary = "自增序列修改", method = "POST")
    @HttpRequestLog(value = "自增序列修改")
    @PostMapping("/update")
    public boolean updateSegmentSequence(@Validated @RequestBody SegmentSequenceUpdateDTO segmentSequenceUpdateDTO) {
        return segmentSequenceService.updateById(segmentSequenceUpdateDTO);
    }


    /**
     * 自增序列删除
     *
     * @param id id
     * @return Boolean
     */
    @Operation(summary = "自增序列删除", method = "DELETE")
    @HttpRequestLog(value = "自增序列删除")
    @DeleteMapping("/delete")
    public boolean deleteById(@RequestParam(value = "id") Long id) {
        return segmentSequenceService.deleteById(id);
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
        return segmentSequenceService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param segmentSequenceDto 自增序列导出DTO
     */
    @Operation(summary = "Excel导出", method = "POST")
    @HttpRequestLog(value = "Excel导出")
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody SegmentSequenceDTO segmentSequenceDto, HttpServletResponse response) {
        segmentSequenceService.exportData(segmentSequenceDto, response);
    }

}
