package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.workflow.WorkflowNodeService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowNodeConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 工作流节点服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowNodeServiceImpl implements WorkflowNodeService {

    private final WorkflowNodeRepository workflowNodeRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final ApiModelRepository apiModelRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    @Override
    public Page<WorkflowNodeVO> page(Page<WorkflowNode> page, WorkflowNodeDTO dto) {
        queryPageCheck(dto);
        WorkflowNode entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowNode> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowNode> nodePage = workflowNodeRepository.page(page, queryWrapper);
        return assignment(convertNodeVoPage(nodePage));
    }

    private void queryPageCheck(WorkflowNodeDTO dto) {
    }

    private WorkflowNode convertPageQueryModel(WorkflowNodeDTO dto) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(dto);
    }

    private void buildPageQueryWrapper(WorkflowNode entity, QueryWrapper<WorkflowNode> queryWrapper) {
        queryWrapper.lambda().orderByAsc(WorkflowNode::getSort);
    }

    private Page<WorkflowNodeVO> convertNodeVoPage(Page<WorkflowNode> page) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVoPage(page);
    }

    private Page<WorkflowNodeVO> assignment(Page<WorkflowNodeVO> voPage) {
        return voPage;
    }

    @Override
    public List<WorkflowNodeVO> list(WorkflowNodeDTO dto) {
        queryListCheck(dto);
        WorkflowNode entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowNode> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowNode> nodeList = workflowNodeRepository.list(queryWrapper);
        return assignment(convertNodeVoList(nodeList));
    }

    private void queryListCheck(WorkflowNodeDTO dto) {
    }

    private WorkflowNode convertListQueryModel(WorkflowNodeDTO dto) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(dto);
    }

    private void buildListQueryWrapper(WorkflowNode entity, QueryWrapper<WorkflowNode> queryWrapper) {
        queryWrapper.lambda().orderByAsc(WorkflowNode::getSort);
    }

    private List<WorkflowNodeVO> convertNodeVoList(List<WorkflowNode> list) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVoList(list);
    }

    private List<WorkflowNodeVO> assignment(List<WorkflowNodeVO> voList) {
        return voList;
    }

    @Override
    public WorkflowNodeVO getById(Long id) {
        WorkflowNode entity = workflowNodeRepository.getById(id);
        return assignment(convertNodeVo(entity));
    }

    private WorkflowNodeVO convertNodeVo(WorkflowNode entity) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVo(entity);
    }

    private WorkflowNodeVO assignment(WorkflowNodeVO vo) {
        return vo;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(WorkflowNodeSaveDTO saveDTO) {
        saveCheck(saveDTO);
        WorkflowNode entity = convertSaveModel(saveDTO);
        boolean result = workflowNodeRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    private void saveCheck(WorkflowNodeSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        fillModelNodeInfo(saveDTO);
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getNodeKey(), saveDTO.getNodeName(), saveDTO.getNodeType(), saveDTO.getSourceModelCode());
        if (saveDTO.getRunMode() == null) {
            saveDTO.setRunMode("SYNC");
        }
        if (saveDTO.getFailStrategy() == null) {
            saveDTO.setFailStrategy("CONTINUE");
        }
        if (saveDTO.getSort() == null) {
            saveDTO.setSort(0);
        }
        if (saveDTO.getStatus() == null) {
            saveDTO.setStatus(Boolean.TRUE);
        }
    }

    private WorkflowNode convertSaveModel(WorkflowNodeSaveDTO saveDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(saveDTO);
    }

    private void afterSave(WorkflowNode entity) {
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(WorkflowNodeUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowNode oldEntity = workflowNodeRepository.getById(updateDTO.getId());
        WorkflowNode entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowNode> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = workflowNodeRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity, oldEntity);
        }
        return result;
    }

    private void updateCheck(WorkflowNodeUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        fillModelNodeInfo(updateDTO);
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getNodeKey(), updateDTO.getNodeName(), updateDTO.getNodeType(), updateDTO.getSourceModelCode());
    }

    private WorkflowNode convertUpdateModel(WorkflowNodeUpdateDTO updateDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(updateDTO);
    }

    private void buildUpdateWrapper(WorkflowNode entity, LambdaUpdateWrapper<WorkflowNode> updateWrapper) {
        updateWrapper.eq(WorkflowNode::getId, entity.getId());
    }

    private void afterUpdate(WorkflowNode entity, WorkflowNode oldEntity) {
        if (oldEntity != null) {
            workflowNodeRepository.clearListCache(oldEntity.getWorkflowId());
        }
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        WorkflowNode entity = workflowNodeRepository.getById(id);
        deleteCheck(entity);
        boolean result = workflowNodeRepository.removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }

    private void deleteCheck(WorkflowNode entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    private void afterDelete(WorkflowNode entity) {
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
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

    private void checkConfig(Long workflowId, String nodeKey, String nodeName, String nodeType, String sourceModelCode) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(nodeKey, "节点编码不能为空");
        ArgumentAssert.notEmpty(nodeName, "节点名称不能为空");
        ArgumentAssert.notEmpty(nodeType, "节点类型不能为空");
        ArgumentAssert.notEmpty(sourceModelCode, "节点API模型不能为空");
    }

    private void fillModelNodeInfo(WorkflowNodeSaveDTO saveDTO) {
        ArgumentAssert.notEmpty(saveDTO.getSourceModelCode(), "节点API模型不能为空");
        ApiModelInfo apiModel = apiModelRepository.getByCode(null, saveDTO.getSourceModelCode());
        ArgumentAssert.notNull(apiModel, "节点API模型不存在");
        saveDTO.setNodeKey(apiModel.getCode());
        saveDTO.setNodeName(StringUtils.defaultIfBlank(apiModel.getName(), apiModel.getCode()));
        saveDTO.setSourceModelName(apiModel.getName());
    }

    private void fillModelNodeInfo(WorkflowNodeUpdateDTO updateDTO) {
        ArgumentAssert.notEmpty(updateDTO.getSourceModelCode(), "节点API模型不能为空");
        ApiModelInfo apiModel = apiModelRepository.getByCode(null, updateDTO.getSourceModelCode());
        ArgumentAssert.notNull(apiModel, "节点API模型不存在");
        updateDTO.setNodeKey(apiModel.getCode());
        updateDTO.setNodeName(StringUtils.defaultIfBlank(apiModel.getName(), apiModel.getCode()));
        updateDTO.setSourceModelName(apiModel.getName());
    }
}
