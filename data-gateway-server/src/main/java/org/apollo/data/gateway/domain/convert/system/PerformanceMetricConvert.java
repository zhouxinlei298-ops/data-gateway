package org.apollo.data.gateway.domain.convert.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricDTO;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.PerformanceMetricVO;
import org.apollo.data.gateway.infrastructure.entity.system.PerformanceMetric;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * API性能指标表 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface PerformanceMetricConvert {

    PerformanceMetricConvert INSTANCE = Mappers.getMapper(PerformanceMetricConvert.class);

    /**
     * performanceMetricDto转换为PerformanceMetric
     *
     * @param performanceMetricDto API性能指标表DTO对象
     * @return PerformanceMetric
     */
    PerformanceMetric convertPerformanceMetric(PerformanceMetricDTO performanceMetricDto);

    /**
     * performanceMetricSaveDto转换为PerformanceMetric
     *
     * @param performanceMetricSaveDto API性能指标表保存对象
     * @return PerformanceMetric
     */
    PerformanceMetric convertPerformanceMetric(PerformanceMetricSaveDTO performanceMetricSaveDto);

    /**
     * performanceMetricUpdateDto转换为PerformanceMetric
     *
     * @param performanceMetricUpdateDto API性能指标表更新对象
     * @return PerformanceMetric
     */
    PerformanceMetric convertPerformanceMetric(PerformanceMetricUpdateDTO performanceMetricUpdateDto);

    /**
     * PerformanceMetric转换为PerformanceMetricVO
     *
     * @param performanceMetric API性能指标表DTO对象
     * @return PerformanceMetricVO
     */
    PerformanceMetricVO convertPerformanceMetricVo(PerformanceMetric performanceMetric);

    /**
     * performanceMetric列表转换为PerformanceMetricVO列表
     *
     * @param performanceMetricList API性能指标表列表
     * @return List<PerformanceMetricVO>
     */
    List<PerformanceMetricVO> convertPerformanceMetricVoList(List<PerformanceMetric> performanceMetricList);

    /**
     * API性能指标表分页对象转换为PerformanceMetricVO分页对象
     *
     * @param performanceMetricPage API性能指标表分页对象
     * @return Page<PerformanceMetricVO>
     */
    Page<PerformanceMetricVO> convertPerformanceMetricVoPage(Page<PerformanceMetric> performanceMetricPage);
}
