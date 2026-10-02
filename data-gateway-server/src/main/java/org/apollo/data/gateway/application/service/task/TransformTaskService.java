package org.apollo.data.gateway.application.service.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskVO;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * <p>
 * 数据转换任务表 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TransformTaskService {


    /**
     * 数据转换任务表分页条件查询
     *
     * @param page              分页入参
     * @param transformTaskDto: 数据转换任务表DTO分页查询对象
     * @return Page<TransformTaskVO>
     */
    Page<TransformTaskVO> page(Page<TransformTask> page, TransformTaskDTO transformTaskDto);


    /**
     * 数据转换任务表集合条件查询
     *
     * @param transformTaskDto: 数据转换任务表DTO查询对象
     * @return List<TransformTaskVO>
     */
    List<TransformTaskVO> list(TransformTaskDTO transformTaskDto);


    /**
     * 根据id查询数据转换任务表
     *
     * @param id id
     * @return TransformTaskVO
     */
    TransformTaskVO getById(Long id);

    /**
     * 新增数据转换任务表
     *
     * @param transformTaskSaveDto 数据转换任务表新增DTO
     * @return boolean
     */
    boolean save(TransformTaskSaveDTO transformTaskSaveDto);


    /**
     * 修改数据转换任务表
     *
     * @param transformTaskUpdateDto 数据转换任务表修改DTO
     * @return boolean
     */
    boolean updateById(TransformTaskUpdateDTO transformTaskUpdateDto);

    /**
     * 根据id删除数据转换任务表
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);

    /**
     * JSON任务配置导入；导入方式为空时默认覆盖导入。
     *
     * @param multipartFile JSON配置文件
     * @param importMode    FULL_COVER / UPDATE_COVER，为空时默认 UPDATE_COVER
     * @return Boolean
     * @throws IOException IOException
     */
    Boolean importExcel(MultipartFile multipartFile, String importMode) throws IOException;

    /**
     * JSON任务配置覆盖导入，只覆盖文件中的任务。
     *
     * @param multipartFile 文件
     * @return Boolean
     * @throws IOException IOException
     */
    Boolean importExcelCoverTask(MultipartFile multipartFile) throws IOException;


    /**
     * JSON任务配置导出
     *
     * @param transformTaskDto 数据转换任务表导出DTO
     * @param response         http response
     */
    void exportData(TransformTaskDTO transformTaskDto, HttpServletResponse response);

    /**
     * 刷新任务缓存：先清理缓存，再重建最新缓存。
     *
     * @param transformTaskDto 数据转换任务查询DTO
     * @return boolean
     */
    boolean refreshCache(TransformTaskDTO transformTaskDto);
}
