package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.workflow.WorkflowEdgeService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowEdgeConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowEdgeVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 工作流节点连线服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowEdgeServiceImpl implements WorkflowEdgeService {

    private final WorkflowEdgeRepository workflowEdgeRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowNodeRepository workflowNodeRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    @Override
    public Page<WorkflowEdgeVO> page(Page<WorkflowEdge> page, WorkflowEdgeDTO dto) {
        queryPageCheck(dto);
        WorkflowEdge entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowEdge> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowEdge> edgePage = workflowEdgeRepository.page(page, queryWrapper);
        return assignment(convertEdgeVoPage(edgePage));
    }

    private void queryPageCheck(WorkflowEdgeDTO dto) {
    }

    private WorkflowEdge convertPageQueryModel(WorkflowEdgeDTO dto) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(dto);
    }

    private void buildPageQueryWrapper(WorkflowEdge entity, QueryWrapper<WorkflowEdge> queryWrapper) {
    }

    private Page<WorkflowEdgeVO> convertEdgeVoPage(Page<WorkflowEdge> page) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdgeVoPage(page);
    }

    private Page<WorkflowEdgeVO> assignment(Page<WorkflowEdgeVO> voPage) {
        return voPage;
    }

    @Override
    public List<WorkflowEdgeVO> list(WorkflowEdgeDTO dto) {
        queryListCheck(dto);
        WorkflowEdge entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowEdge> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowEdge> edgeList = workflowEdgeRepository.list(queryWrapper);
        return assignment(convertEdgeVoList(edgeList));
    }

    private void queryListCheck(WorkflowEdgeDTO dto) {
    }

    private WorkflowEdge convertListQueryModel(WorkflowEdgeDTO dto) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(dto);
    }

    private void buildListQueryWrapper(WorkflowEdge entity, QueryWrapper<WorkflowEdge> queryWrapper) {
    }

    private List<WorkflowEdgeVO> convertEdgeVoList(List<WorkflowEdge> list) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdgeVoList(list);
    }

    private List<WorkflowEdgeVO> assignment(List<WorkflowEdgeVO> voList) {
        return voList;
    }

    @Override
    public WorkflowEdgeVO getById(Long id) {
        WorkflowEdge entity = workflowEdgeRepository.getById(id);
        return assignment(convertEdgeVo(entity));
    }

    private WorkflowEdgeVO convertEdgeVo(WorkflowEdge entity) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdgeVo(entity);
    }

    private WorkflowEdgeVO assignment(WorkflowEdgeVO vo) {
        return vo;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(WorkflowEdgeSaveDTO saveDTO) {
        saveCheck(saveDTO);
        WorkflowEdge entity = convertSaveModel(saveDTO);
        boolean result = workflowEdgeRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    private void saveCheck(WorkflowEdgeSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getFromNodeKey(), saveDTO.getToNodeKey());
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    private WorkflowEdge convertSaveModel(WorkflowEdgeSaveDTO saveDTO) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(saveDTO);
    }

    private void afterSave(WorkflowEdge entity) {
        workflowEdgeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(WorkflowEdgeUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowEdge oldEntity = workflowEdgeRepository.getById(updateDTO.getId());
        WorkflowEdge entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowEdge> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = workflowEdgeRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity, oldEntity);
        }
        return result;
    }

    private void updateCheck(WorkflowEdgeUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getFromNodeKey(), updateDTO.getToNodeKey());
    }

    private WorkflowEdge convertUpdateModel(WorkflowEdgeUpdateDTO updateDTO) {
        return WorkflowEdgeConvert.INSTANCE.convertWorkflowEdge(updateDTO);
    }

    private void buildUpdateWrapper(WorkflowEdge entity, LambdaUpdateWrapper<WorkflowEdge> updateWrapper) {
        updateWrapper.eq(WorkflowEdge::getId, entity.getId());
    }

    private void afterUpdate(WorkflowEdge entity, WorkflowEdge oldEntity) {
        if (oldEntity != null) {
            workflowEdgeRepository.clearListCache(oldEntity.getWorkflowId());
        }
        workflowEdgeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        WorkflowEdge entity = workflowEdgeRepository.getById(id);
        deleteCheck(entity);
        boolean result = workflowEdgeRepository.removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }

    private void deleteCheck(WorkflowEdge entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    private void afterDelete(WorkflowEdge entity) {
        workflowEdgeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 断言工作流定义允许编辑（未启用状态）。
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

    private void checkConfig(Long workflowId, String fromNodeKey, String toNodeKey) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(fromNodeKey, "起始节点编码不能为空");
        ArgumentAssert.notEmpty(toNodeKey, "目标节点编码不能为空");
        ArgumentAssert.isFalse(fromNodeKey.equals(toNodeKey), "起始节点和目标节点不能相同");
        ArgumentAssert.notNull(workflowNodeRepository.getByWorkflowIdAndNodeKey(workflowId, fromNodeKey), "起始节点不存在");
        ArgumentAssert.notNull(workflowNodeRepository.getByWorkflowIdAndNodeKey(workflowId, toNodeKey), "目标节点不存在");
    }
}
