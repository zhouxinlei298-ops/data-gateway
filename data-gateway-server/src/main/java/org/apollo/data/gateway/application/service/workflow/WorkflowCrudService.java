package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;

/**
 * 工作流配置通用CRUD服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowCrudService<Entity, DTO, SaveDTO, UpdateDTO, VO> {

    Page<VO> page(Page<Entity> page, DTO dto);

    List<VO> list(DTO dto);

    VO getById(Long id);

    boolean save(SaveDTO saveDTO);

    boolean updateById(UpdateDTO updateDTO);

    boolean deleteById(Long id);
}
