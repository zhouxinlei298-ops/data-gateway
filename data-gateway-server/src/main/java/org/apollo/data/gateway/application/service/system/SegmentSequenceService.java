package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceDTO;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SegmentSequenceVO;
import org.apollo.data.gateway.infrastructure.entity.system.SegmentSequence;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 自增序列 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface SegmentSequenceService {


    /**
     * 自增序列分页条件查询
     *
     * @param page                分页入参
     * @param segmentSequenceDto: 自增序列DTO分页查询对象
     * @return Page<SegmentSequenceVO>
     */
    Page<SegmentSequenceVO> page(Page<SegmentSequence> page, SegmentSequenceDTO segmentSequenceDto);


    /**
     * 自增序列集合条件查询
     *
     * @param segmentSequenceDto: 自增序列DTO查询对象
     * @return List<SegmentSequenceVO>
     */
    List<SegmentSequenceVO> list(SegmentSequenceDTO segmentSequenceDto);


    /**
     * 根据id查询自增序列
     *
     * @param id id
     * @return SegmentSequenceVO
     */
    SegmentSequenceVO getById(Long id);

    /**
     * 新增自增序列
     *
     * @param segmentSequenceSaveDto 自增序列新增DTO
     * @return boolean
     */
    boolean save(SegmentSequenceSaveDTO segmentSequenceSaveDto);


    /**
     * 修改自增序列
     *
     * @param segmentSequenceUpdateDto 自增序列修改DTO
     * @return boolean
     */
    boolean updateById(SegmentSequenceUpdateDTO segmentSequenceUpdateDto);


    /**
     * 根据id删除自增序列
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);


    /**
     * Excel导入
     *
     * @param multipartFile 文件
     * @return Integer
     */
    Integer importExcel(MultipartFile multipartFile);


    /**
     * Excel导出
     *
     * @param segmentSequenceDto 自增序列导出DTO
     * @param response           http response
     */
    void exportData(SegmentSequenceDTO segmentSequenceDto, HttpServletResponse response);
}
