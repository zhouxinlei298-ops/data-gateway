package org.apollo.data.gateway.domain.convert.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceDTO;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.SegmentSequenceUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.SegmentSequenceVO;
import org.apollo.data.gateway.infrastructure.entity.system.SegmentSequence;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 自增序列 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface SegmentSequenceConvert {

    SegmentSequenceConvert INSTANCE = Mappers.getMapper(SegmentSequenceConvert.class);

    /**
     * segmentSequenceDto转换为SegmentSequence
     *
     * @param segmentSequenceDto 自增序列DTO对象
     * @return SegmentSequence
     */
    SegmentSequence convertSegmentSequence(SegmentSequenceDTO segmentSequenceDto);

    /**
     * segmentSequenceSaveDto转换为SegmentSequence
     *
     * @param segmentSequenceSaveDto 自增序列保存对象
     * @return SegmentSequence
     */
    SegmentSequence convertSegmentSequence(SegmentSequenceSaveDTO segmentSequenceSaveDto);

    /**
     * segmentSequenceUpdateDto转换为SegmentSequence
     *
     * @param segmentSequenceUpdateDto 自增序列更新对象
     * @return SegmentSequence
     */
    SegmentSequence convertSegmentSequence(SegmentSequenceUpdateDTO segmentSequenceUpdateDto);

    /**
     * SegmentSequence转换为SegmentSequenceVO
     *
     * @param segmentSequence 自增序列DTO对象
     * @return SegmentSequenceVO
     */
    SegmentSequenceVO convertSegmentSequenceVo(SegmentSequence segmentSequence);

    /**
     * segmentSequence列表转换为SegmentSequenceVO列表
     *
     * @param segmentSequenceList 自增序列列表
     * @return List<SegmentSequenceVO>
     */
    List<SegmentSequenceVO> convertSegmentSequenceVoList(List<SegmentSequence> segmentSequenceList);

    /**
     * 自增序列分页对象转换为SegmentSequenceVO分页对象
     *
     * @param segmentSequencePage 自增序列分页对象
     * @return Page<SegmentSequenceVO>
     */
    Page<SegmentSequenceVO> convertSegmentSequenceVoPage(Page<SegmentSequence> segmentSequencePage);
}
