package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.SegmentSequenceService;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceDTO;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SegmentSequenceVO;
import org.phoenix.annotation.response.Response;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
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
@Response
@RestController
@RequestMapping("/admin/segment-sequence")
@Api(tags = {"自增序列管理"})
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
    @ApiOperation(value = "自增序列分页查询", httpMethod = "POST", response = Page.class)
    @ApiImplicitParams({
            @ApiImplicitParam(name = "current", value = "当前页", dataType = "int", example = "1"),
            @ApiImplicitParam(name = "size", value = "分页显示数量", dataType = "int", example = "10"),
    })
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
    @ApiOperation(value = "自增序列列表查询", httpMethod = "POST", response = SegmentSequenceVO.class)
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
    @ApiOperation(value = "自增序列详情查询", httpMethod = "GET", response = SegmentSequenceVO.class)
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
    @ApiOperation(value = "自增序列新增", httpMethod = "POST", response = Boolean.class)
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
    @ApiOperation(value = "自增序列修改", httpMethod = "POST", response = boolean.class)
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
    @ApiOperation(value = "自增序列删除", httpMethod = "DELETE", response = boolean.class)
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
    @ApiOperation(value = "Excel导入", httpMethod = "POST", response = Integer.class)
    @PostMapping("/import")
    public Integer importData(@RequestParam("file") MultipartFile multipartFile) {
        return segmentSequenceService.importExcel(multipartFile);
    }

    /**
     * Excel导出
     *
     * @param segmentSequenceDto 自增序列导出DTO
     */
    @ApiOperation(value = "Excel导出", httpMethod = "POST", response = Integer.class)
    @RequestMapping(value = "/export", method = RequestMethod.POST, produces = "application/octet-stream")
    public void exportData(@RequestBody SegmentSequenceDTO segmentSequenceDto, HttpServletResponse response) {
        segmentSequenceService.exportData(segmentSequenceDto, response);
    }

}
