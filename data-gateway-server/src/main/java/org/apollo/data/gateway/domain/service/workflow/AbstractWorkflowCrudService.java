package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.application.service.workflow.WorkflowCrudService;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 工作流配置通用CRUD服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public abstract class AbstractWorkflowCrudService<Entity, DTO, SaveDTO, UpdateDTO, VO>
        implements WorkflowCrudService<Entity, DTO, SaveDTO, UpdateDTO, VO> {

    @Autowired
    protected WorkflowDefinitionRepository workflowDefinitionRepository;

    protected abstract IService<Entity> repository();

    /**
     * 断言工作流定义允许编辑（未启用状态）。
     * 已启用的工作流定义配置锁定，不允许增删改子配置。
     */
    protected void assertWorkflowNotEnabled(Long workflowId) {
        if (workflowId == null) {
            return;
        }
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        if (definition != null && Boolean.TRUE.equals(definition.getStatus())) {
            ArgumentAssert.isTrue(false, "工作流已启用，配置已锁定，请创建新版本后修改");
        }
    }

    /**
     * 从实体中提取 workflowId，用于删除时的编辑锁定检查。
     * 子类可覆写以返回实体关联的 workflowId。
     */
    protected Long extractWorkflowId(Entity entity) {
        return null;
    }

    protected abstract Entity convertQuery(DTO dto);

    protected abstract Entity convertSave(SaveDTO saveDTO);

    protected abstract Entity convertUpdate(UpdateDTO updateDTO);

    protected abstract VO convertVO(Entity entity);

    protected abstract List<VO> convertVOList(List<Entity> entities);

    protected abstract Page<VO> convertVOPage(Page<Entity> page);

    protected abstract Long updateId(UpdateDTO updateDTO);

    protected void saveCheck(SaveDTO saveDTO) {
    }

    protected void updateCheck(UpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateId(updateDTO), "id不能为空");
    }

    protected void deleteCheck(Entity entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
    }

    protected void afterSave(Entity entity) {
    }

    protected void afterUpdate(Entity entity) {
    }

    protected void afterUpdate(Entity entity, Entity oldEntity) {
        afterUpdate(entity);
    }

    protected void afterDelete(Entity entity) {
    }

    @Override
    public Page<VO> page(Page<Entity> page, DTO dto) {
        Entity entity = convertQuery(dto);
        return convertVOPage(repository().page(page, new QueryWrapper<>(entity)));
    }

    @Override
    public List<VO> list(DTO dto) {
        Entity entity = convertQuery(dto);
        return convertVOList(repository().list(new QueryWrapper<>(entity)));
    }

    @Override
    public VO getById(Long id) {
        return convertVO(repository().getById(id));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(SaveDTO saveDTO) {
        saveCheck(saveDTO);
        Entity entity = convertSave(saveDTO);
        boolean result = repository().save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(UpdateDTO updateDTO) {
        updateCheck(updateDTO);
        Entity oldEntity = repository().getById(updateId(updateDTO));
        Entity entity = convertUpdate(updateDTO);
        boolean result = repository().updateById(entity);
        if (result) {
            afterUpdate(entity, oldEntity);
        }
        return result;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        Entity entity = repository().getById(id);
        deleteCheck(entity);
        assertWorkflowNotEnabled(extractWorkflowId(entity));
        boolean result = repository().removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }
}
