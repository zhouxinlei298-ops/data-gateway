package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.workflow.WorkflowContextFieldService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowContextFieldConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowContextFieldVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 工作流上下文字段服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowContextFieldServiceImpl implements WorkflowContextFieldService {

    private final WorkflowContextFieldRepository workflowContextFieldRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    /**
     * 工作流上下文字段分页查询
     *
     * @param page: 分页入参
     * @param dto:  工作流上下文字段DTO分页查询对象
     * @return Page<WorkflowContextFieldVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public Page<WorkflowContextFieldVO> page(Page<WorkflowContextField> page, WorkflowContextFieldDTO dto) {
        queryPageCheck(dto);
        WorkflowContextField entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowContextField> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowContextField> contextFieldPage = workflowContextFieldRepository.page(page, queryWrapper);
        return assignment(convertContextFieldVoPage(contextFieldPage));
    }

    /**
     * 分页条件检查
     *
     * @param dto: 工作流上下文字段DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryPageCheck(WorkflowContextFieldDTO dto) {
    }

    /**
     * 分页查询模型转换
     *
     * @param dto: 工作流上下文字段DTO对象
     * @return WorkflowContextField
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowContextField convertPageQueryModel(WorkflowContextFieldDTO dto) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(dto);
    }

    /**
     * 构建分页查询条件
     *
     * @param entity:       工作流上下文字段
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildPageQueryWrapper(WorkflowContextField entity, QueryWrapper<WorkflowContextField> queryWrapper) {
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<WorkflowContextFieldVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowContextFieldVO> convertContextFieldVoPage(Page<WorkflowContextField> page) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextFieldVoPage(page);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param voPage: 分页显示VO
     * @return Page<WorkflowContextFieldVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowContextFieldVO> assignment(Page<WorkflowContextFieldVO> voPage) {
        return voPage;
    }

    /**
     * 工作流上下文字段列表查询
     *
     * @param dto: 工作流上下文字段DTO查询对象
     * @return List<WorkflowContextFieldVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public List<WorkflowContextFieldVO> list(WorkflowContextFieldDTO dto) {
        queryListCheck(dto);
        WorkflowContextField entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowContextField> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowContextField> contextFieldList = workflowContextFieldRepository.list(queryWrapper);
        return assignment(convertContextFieldVoList(contextFieldList));
    }

    /**
     * 集合条件检查
     *
     * @param dto: 工作流上下文字段DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryListCheck(WorkflowContextFieldDTO dto) {
    }

    /**
     * 列表查询模型转换
     *
     * @param dto: 工作流上下文字段DTO对象
     * @return WorkflowContextField
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowContextField convertListQueryModel(WorkflowContextFieldDTO dto) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(dto);
    }

    /**
     * 构建列表查询条件
     *
     * @param entity:       工作流上下文字段
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildListQueryWrapper(WorkflowContextField entity, QueryWrapper<WorkflowContextField> queryWrapper) {
    }

    /**
     * 列表显示模型转换
     *
     * @param list: 工作流上下文字段列表
     * @return List<WorkflowContextFieldVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowContextFieldVO> convertContextFieldVoList(List<WorkflowContextField> list) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextFieldVoList(list);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param voList: 工作流上下文字段VO列表
     * @return List<WorkflowContextFieldVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowContextFieldVO> assignment(List<WorkflowContextFieldVO> voList) {
        return voList;
    }

    /**
     * 工作流上下文字段详情查询
     *
     * @param id: id
     * @return WorkflowContextFieldVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowContextFieldVO getById(Long id) {
        WorkflowContextField entity = workflowContextFieldRepository.getById(id);
        return assignment(convertContextFieldVo(entity));
    }

    /**
     * 详情显示模型转换
     *
     * @param entity: 工作流上下文字段
     * @return WorkflowContextFieldVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowContextFieldVO convertContextFieldVo(WorkflowContextField entity) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextFieldVo(entity);
    }

    /**
     * 单条,增强返回参数追加
     *
     * @param vo: 工作流上下文字段VO
     * @return WorkflowContextFieldVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowContextFieldVO assignment(WorkflowContextFieldVO vo) {
        return vo;
    }

    /**
     * 新增工作流上下文字段
     *
     * @param saveDTO 工作流上下文字段新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(WorkflowContextFieldSaveDTO saveDTO) {
        saveCheck(saveDTO);
        WorkflowContextField entity = convertSaveModel(saveDTO);
        boolean result = workflowContextFieldRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    /**
     * 保存检查
     *
     * @param saveDTO: 工作流上下文字段保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void saveCheck(WorkflowContextFieldSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getFieldKey(), saveDTO.getFieldName(), saveDTO.getSourceExpr());
        if (saveDTO.getExtractSource() == null) {
            saveDTO.setExtractSource("SCHEMA_BODY");
        }
        if (saveDTO.getRequiredFlag() == null) {
            saveDTO.setRequiredFlag(Boolean.FALSE);
        }
        if (saveDTO.getSearchable() == null) {
            saveDTO.setSearchable(Boolean.FALSE);
        }
        if (saveDTO.getSensitiveFlag() == null) {
            saveDTO.setSensitiveFlag(Boolean.FALSE);
        }
        if (saveDTO.getSort() == null) {
            saveDTO.setSort(0);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    /**
     * 新增模型转换
     *
     * @param saveDTO: 工作流上下文字段保存Dto
     * @return WorkflowContextField
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowContextField convertSaveModel(WorkflowContextFieldSaveDTO saveDTO) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(saveDTO);
    }

    /**
     * 新增后处理：失效上下文字段列表缓存及工作流路由缓存
     *
     * @param entity: 工作流上下文字段
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterSave(WorkflowContextField entity) {
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 修改工作流上下文字段
     *
     * @param updateDTO 工作流上下文字段修改对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(WorkflowContextFieldUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowContextField oldEntity = workflowContextFieldRepository.getById(updateDTO.getId());
        WorkflowContextField entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowContextField> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = workflowContextFieldRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity, oldEntity);
        }
        return result;
    }

    /**
     * 更新检查
     *
     * @param updateDTO: 工作流上下文字段更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void updateCheck(WorkflowContextFieldUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getFieldKey(), updateDTO.getFieldName(), updateDTO.getSourceExpr());
    }

    /**
     * 修改模型转换
     *
     * @param updateDTO: 工作流上下文字段更新对象
     * @return WorkflowContextField
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowContextField convertUpdateModel(WorkflowContextFieldUpdateDTO updateDTO) {
        return WorkflowContextFieldConvert.INSTANCE.convertWorkflowContextField(updateDTO);
    }

    /**
     * 构建修改条件
     *
     * @param entity:        工作流上下文字段
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildUpdateWrapper(WorkflowContextField entity, LambdaUpdateWrapper<WorkflowContextField> updateWrapper) {
        updateWrapper.eq(WorkflowContextField::getId, entity.getId());
    }

    /**
     * 修改后处理：失效上下文字段列表缓存及工作流路由缓存（覆盖新旧所属工作流）
     *
     * @param entity:    工作流上下文字段
     * @param oldEntity: 修改前的工作流上下文字段
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterUpdate(WorkflowContextField entity, WorkflowContextField oldEntity) {
        if (oldEntity != null) {
            workflowContextFieldRepository.clearListCache(oldEntity.getWorkflowId());
        }
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        WorkflowContextField entity = workflowContextFieldRepository.getById(id);
        deleteCheck(entity);
        boolean result = workflowContextFieldRepository.removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }

    /**
     * 删除检查
     *
     * @param entity: 工作流上下文字段
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void deleteCheck(WorkflowContextField entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    /**
     * 删除后处理：失效上下文字段列表缓存及工作流路由缓存
     *
     * @param entity: 工作流上下文字段
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterDelete(WorkflowContextField entity) {
        workflowContextFieldRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
    * 断言工作流定义允许编辑（未启用状态）。
     * 已启用的工作流定义配置锁定，不允许增删改子配置
     *
     * @param workflowId: 工作流ID
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void assertWorkflowNotEnabled(Long workflowId) {
        if (workflowId == null) {
            return;
        }
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        if (definition != null && Boolean.TRUE.equals(definition.getStatus())) {
            ArgumentAssert.isTrue(false, "工作流已启用，配置已锁定，请创建新版本后修改");
        }
    }

    /**
     * 上下文字段配置校验：校验工作流定义存在、字段编码/名称/取值表达式非空
     *
     * @param workflowId: 工作流ID
     * @param fieldKey:   字段编码
     * @param fieldName:  字段名称
     * @param sourceExpr: 取值表达式
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void checkConfig(Long workflowId, String fieldKey, String fieldName, String sourceExpr) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(fieldKey, "字段编码不能为空");
        ArgumentAssert.notEmpty(fieldName, "字段名称不能为空");
        ArgumentAssert.notEmpty(sourceExpr, "取值表达式不能为空");
    }
}
