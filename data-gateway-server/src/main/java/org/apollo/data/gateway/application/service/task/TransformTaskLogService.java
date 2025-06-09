package org.apollo.data.gateway.application.service.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskLogVO;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 任务调用日志 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TransformTaskLogService {


    /**
     * 任务调用日志分页条件查询
     *
     * @param page                 分页入参
     * @param transformTaskLogDto: 任务调用日志DTO分页查询对象
     * @return Page<TransformTaskLogVO>
     */
    Page<TransformTaskLogVO> page(Page<TransformTaskLog> page, TransformTaskLogDTO transformTaskLogDto);


    /**
     * 任务调用日志集合条件查询
     *
     * @param transformTaskLogDto: 任务调用日志DTO查询对象
     * @return List<TransformTaskLogVO>
     */
    List<TransformTaskLogVO> list(TransformTaskLogDTO transformTaskLogDto);


    /**
     * 根据id查询任务调用日志
     *
     * @param id id
     * @return TransformTaskLogVO
     */
    TransformTaskLogVO getById(Long id);

    /**
     * 新增任务调用日志
     *
     * @param transformTaskLogSaveDto 任务调用日志新增DTO
     * @return boolean
     */
    boolean save(TransformTaskLogSaveDTO transformTaskLogSaveDto);


    /**
     * 修改任务调用日志
     *
     * @param transformTaskLogUpdateDto 任务调用日志修改DTO
     * @return boolean
     */
    boolean updateById(TransformTaskLogUpdateDTO transformTaskLogUpdateDto);


    /**
     * 根据id删除任务调用日志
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
     * @param transformTaskLogDto 任务调用日志导出DTO
     * @param response            http response
     */
    void exportData(TransformTaskLogDTO transformTaskLogDto, HttpServletResponse response);
}
