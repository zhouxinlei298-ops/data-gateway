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

    /**
     * 工作流节点分页查询
     *
     * @param page: 分页入参
     * @param dto:  工作流节点DTO分页查询对象
     * @return Page<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public Page<WorkflowNodeVO> page(Page<WorkflowNode> page, WorkflowNodeDTO dto) {
        queryPageCheck(dto);
        WorkflowNode entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowNode> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowNode> nodePage = workflowNodeRepository.page(page, queryWrapper);
        return assignment(convertNodeVoPage(nodePage));
    }

    /**
     * 分页条件检查
     *
     * @param dto: 工作流节点DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryPageCheck(WorkflowNodeDTO dto) {
    }

    /**
     * 分页查询模型转换
     *
     * @param dto: 工作流节点DTO对象
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowNode convertPageQueryModel(WorkflowNodeDTO dto) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(dto);
    }

    /**
     * 构建分页查询条件，默认按 sort 升序
     *
     * @param entity:       工作流节点
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildPageQueryWrapper(WorkflowNode entity, QueryWrapper<WorkflowNode> queryWrapper) {
        queryWrapper.lambda().orderByAsc(WorkflowNode::getSort);
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowNodeVO> convertNodeVoPage(Page<WorkflowNode> page) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVoPage(page);
    }

    /**
     * 分页,增强返回参数追加
     *
     * @param voPage: 分页显示VO
     * @return Page<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowNodeVO> assignment(Page<WorkflowNodeVO> voPage) {
        return voPage;
    }

    /**
     * 工作流节点列表查询
     *
     * @param dto: 工作流节点DTO查询对象
     * @return List<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public List<WorkflowNodeVO> list(WorkflowNodeDTO dto) {
        queryListCheck(dto);
        WorkflowNode entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowNode> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowNode> nodeList = workflowNodeRepository.list(queryWrapper);
        return assignment(convertNodeVoList(nodeList));
    }

    /**
     * 集合条件检查
     *
     * @param dto: 工作流节点DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryListCheck(WorkflowNodeDTO dto) {
    }

    /**
     * 列表查询模型转换
     *
     * @param dto: 工作流节点DTO对象
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowNode convertListQueryModel(WorkflowNodeDTO dto) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(dto);
    }

    /**
     * 构建列表查询条件，默认按 sort 升序
     *
     * @param entity:       工作流节点
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildListQueryWrapper(WorkflowNode entity, QueryWrapper<WorkflowNode> queryWrapper) {
        queryWrapper.lambda().orderByAsc(WorkflowNode::getSort);
    }

    /**
     * 列表显示模型转换
     *
     * @param list: 工作流节点列表
     * @return List<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowNodeVO> convertNodeVoList(List<WorkflowNode> list) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVoList(list);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param voList: 工作流节点VO列表
     * @return List<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowNodeVO> assignment(List<WorkflowNodeVO> voList) {
        return voList;
    }

    /**
     * 工作流节点详情查询
     *
     * @param id: id
     * @return WorkflowNodeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowNodeVO getById(Long id) {
        WorkflowNode entity = workflowNodeRepository.getById(id);
        return assignment(convertNodeVo(entity));
    }

    /**
     * 详情显示模型转换
     *
     * @param entity: 工作流节点
     * @return WorkflowNodeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowNodeVO convertNodeVo(WorkflowNode entity) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVo(entity);
    }

    /**
     * 单条,增强返回参数追加
     *
     * @param vo: 工作流节点VO
     * @return WorkflowNodeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowNodeVO assignment(WorkflowNodeVO vo) {
        return vo;
    }

    /**
     * 新增工作流节点
     *
     * @param saveDTO 工作流节点新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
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

    /**
     * 保存检查：编辑锁校验、按API模型回填节点信息、默认值兜底
     *
     * @param saveDTO: 工作流节点保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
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

    /**
     * 新增模型转换
     *
     * @param saveDTO: 工作流节点保存Dto
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowNode convertSaveModel(WorkflowNodeSaveDTO saveDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(saveDTO);
    }

    /**
     * 新增后处理：失效节点列表缓存及工作流路由缓存
     *
     * @param entity: 工作流节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterSave(WorkflowNode entity) {
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 修改工作流节点
     *
     * @param updateDTO 工作流节点修改对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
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

    /**
     * 更新检查：编辑锁校验、按API模型回填节点信息
     *
     * @param updateDTO: 工作流节点更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void updateCheck(WorkflowNodeUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        fillModelNodeInfo(updateDTO);
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getNodeKey(), updateDTO.getNodeName(), updateDTO.getNodeType(), updateDTO.getSourceModelCode());
    }

    /**
     * 修改模型转换
     *
     * @param updateDTO: 工作流节点更新对象
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowNode convertUpdateModel(WorkflowNodeUpdateDTO updateDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(updateDTO);
    }

    /**
     * 构建修改条件
     *
     * @param entity:        工作流节点
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildUpdateWrapper(WorkflowNode entity, LambdaUpdateWrapper<WorkflowNode> updateWrapper) {
        updateWrapper.eq(WorkflowNode::getId, entity.getId());
    }

    /**
     * 修改后处理：失效节点列表缓存及工作流路由缓存（覆盖新旧所属工作流）
     *
     * @param entity:    工作流节点
     * @param oldEntity: 修改前的工作流节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterUpdate(WorkflowNode entity, WorkflowNode oldEntity) {
        if (oldEntity != null) {
            workflowNodeRepository.clearListCache(oldEntity.getWorkflowId());
        }
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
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
        WorkflowNode entity = workflowNodeRepository.getById(id);
        deleteCheck(entity);
        boolean result = workflowNodeRepository.removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }

    /**
     * 删除检查
     *
     * @param entity: 工作流节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void deleteCheck(WorkflowNode entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    /**
     * 删除后处理：失效节点列表缓存及工作流路由缓存
     *
     * @param entity: 工作流节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterDelete(WorkflowNode entity) {
        workflowNodeRepository.clearListCache(entity.getWorkflowId());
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
     * 节点配置校验：校验工作流定义存在、节点编码/名称/类型/API模型非空
     *
     * @param workflowId:       工作流ID
     * @param nodeKey:          节点编码
     * @param nodeName:         节点名称
     * @param nodeType:         节点类型
     * @param sourceModelCode:  源API模型编码
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void checkConfig(Long workflowId, String nodeKey, String nodeName, String nodeType, String sourceModelCode) {
        ArgumentAssert.notNull(workflowId, "工作流ID不能为空");
        ArgumentAssert.notNull(workflowDefinitionRepository.getById(workflowId), "工作流定义不存在");
        ArgumentAssert.notEmpty(nodeKey, "节点编码不能为空");
        ArgumentAssert.notEmpty(nodeName, "节点名称不能为空");
        ArgumentAssert.notEmpty(nodeType, "节点类型不能为空");
        ArgumentAssert.notEmpty(sourceModelCode, "节点API模型不能为空");
    }

    /**
     * 按API模型回填保存对象的节点编码、名称、源模型名称
     *
     * @param saveDTO: 工作流节点保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillModelNodeInfo(WorkflowNodeSaveDTO saveDTO) {
        ArgumentAssert.notEmpty(saveDTO.getSourceModelCode(), "节点API模型不能为空");
        ApiModelInfo apiModel = apiModelRepository.getByCode(null, saveDTO.getSourceModelCode());
        ArgumentAssert.notNull(apiModel, "节点API模型不存在");
        saveDTO.setNodeKey(apiModel.getCode());
        saveDTO.setNodeName(StringUtils.defaultIfBlank(apiModel.getName(), apiModel.getCode()));
        saveDTO.setSourceModelName(apiModel.getName());
    }

    /**
     * 按API模型回填更新对象的节点编码、名称、源模型名称
     *
     * @param updateDTO: 工作流节点更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillModelNodeInfo(WorkflowNodeUpdateDTO updateDTO) {
        ArgumentAssert.notEmpty(updateDTO.getSourceModelCode(), "节点API模型不能为空");
        ApiModelInfo apiModel = apiModelRepository.getByCode(null, updateDTO.getSourceModelCode());
        ArgumentAssert.notNull(apiModel, "节点API模型不存在");
        updateDTO.setNodeKey(apiModel.getCode());
        updateDTO.setNodeName(StringUtils.defaultIfBlank(apiModel.getName(), apiModel.getCode()));
        updateDTO.setSourceModelName(apiModel.getName());
    }
}
