package org.apollo.data.gateway.application.service.task;

import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskDailyStatsVO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDailyStatsDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpServletResponse;

/**
 * <p>
 * 数据转换任务每日统计 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-04-19 10:53:57
 */
public interface TransformTaskDailyStatsService {


    /**
    * 数据转换任务每日统计分页条件查询
    * @param page 分页入参
    * @param transformTaskDailyStatsDto: 数据转换任务每日统计DTO分页查询对象
    * @return Page<TransformTaskDailyStatsVO>
    */
    Page<TransformTaskDailyStatsVO> page(Page<TransformTaskDailyStats> page, TransformTaskDailyStatsDTO transformTaskDailyStatsDto);


    /**
     * 数据转换任务每日统计集合条件查询
     * @param transformTaskDailyStatsDto: 数据转换任务每日统计DTO查询对象
     * @return List<TransformTaskDailyStatsVO>
     */
    List<TransformTaskDailyStatsVO> list(TransformTaskDailyStatsDTO transformTaskDailyStatsDto);


    /**
     * 根据id查询数据转换任务每日统计
     * @param id id
     * @return TransformTaskDailyStatsVO
     */
    TransformTaskDailyStatsVO getById(Long id);

    /**
     * 新增数据转换任务每日统计
     * @param transformTaskDailyStatsSaveDto 数据转换任务每日统计新增DTO
     * @return boolean
     */
     boolean save(TransformTaskDailyStatsSaveDTO transformTaskDailyStatsSaveDto);


    /**
     * 修改数据转换任务每日统计
     * @param transformTaskDailyStatsUpdateDto 数据转换任务每日统计修改DTO
     * @return boolean
     */
     boolean updateById(TransformTaskDailyStatsUpdateDTO transformTaskDailyStatsUpdateDto);


    /**
     * 根据id删除数据转换任务每日统计
     * @param id id
     * @return boolean
     */
     boolean deleteById(Long id);


    /**
     * Excel导入
     * @param multipartFile 文件
     * @return Integer
     */
     Integer importExcel(MultipartFile multipartFile);


     /**
      * Excel导出
      * @param transformTaskDailyStatsDto 数据转换任务每日统计导出DTO
      * @param response http response
      */
     void exportData(TransformTaskDailyStatsDTO transformTaskDailyStatsDto, HttpServletResponse response);
}
