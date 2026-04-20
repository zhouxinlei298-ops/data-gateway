package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricDTO;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.PerformanceMetricUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.PerformanceMetricVO;
import org.apollo.data.gateway.infrastructure.entity.system.PerformanceMetric;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API性能指标表 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface PerformanceMetricService {


    /**
     * API性能指标表分页条件查询
     *
     * @param page                  分页入参
     * @param performanceMetricDto: API性能指标表DTO分页查询对象
     * @return Page<PerformanceMetricVO>
     */
    Page<PerformanceMetricVO> page(Page<PerformanceMetric> page, PerformanceMetricDTO performanceMetricDto);


    /**
     * API性能指标表集合条件查询
     *
     * @param performanceMetricDto: API性能指标表DTO查询对象
     * @return List<PerformanceMetricVO>
     */
    List<PerformanceMetricVO> list(PerformanceMetricDTO performanceMetricDto);


    /**
     * 根据id查询API性能指标表
     *
     * @param id id
     * @return PerformanceMetricVO
     */
    PerformanceMetricVO getById(Long id);

    /**
     * 新增API性能指标表
     *
     * @param performanceMetricSaveDto API性能指标表新增DTO
     * @return boolean
     */
    boolean save(PerformanceMetricSaveDTO performanceMetricSaveDto);


    /**
     * 修改API性能指标表
     *
     * @param performanceMetricUpdateDto API性能指标表修改DTO
     * @return boolean
     */
    boolean updateById(PerformanceMetricUpdateDTO performanceMetricUpdateDto);


    /**
     * 根据id删除API性能指标表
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
     * @param performanceMetricDto API性能指标表导出DTO
     * @param response             http response
     */
    void exportData(PerformanceMetricDTO performanceMetricDto, HttpServletResponse response);
}
