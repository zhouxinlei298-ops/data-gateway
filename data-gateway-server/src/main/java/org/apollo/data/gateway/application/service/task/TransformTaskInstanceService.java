package org.apollo.data.gateway.application.service.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.task.*;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskInstanceVO;

import java.util.List;

/**
 * 数据转换任务实例 服务类
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TransformTaskInstanceService {

    /**
     * 分页条件查询
     */
    Page<TransformTaskInstanceVO> page(Page<?> page, TransformTaskInstanceQueryDTO instanceQueryDto);

    /**
     * 集合条件查询
     */
    List<TransformTaskInstanceVO> list(TransformTaskInstanceDTO transformTaskInstanceDto);

    /**
     * 根据id查询
     */
    TransformTaskInstanceVO getById(Long id);

    /**
     * 新增
     */
    boolean save(TransformTaskInstanceSaveDTO transformTaskInstanceSaveDto);

    /**
     * 修改
     */
    boolean updateById(TransformTaskInstanceUpdateDTO transformTaskInstanceUpdateDto);

    /**
     * 根据id删除
     */
    boolean deleteById(Long id);

    /**
     * 清理数据转换任务实例
     */
    boolean clearTaskInstance(ClearTaskInstanceDTO clearTaskInstanceDto);
}
