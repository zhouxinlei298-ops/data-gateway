package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.workflow.WorkflowTaskNodeService;
import org.apollo.data.gateway.domain.convert.workflow.WorkflowNodeConvert;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTaskNodeVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeCompletionPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeRepeatPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTriggerModeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 工作流任务节点服务实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowTaskNodeServiceImpl implements WorkflowTaskNodeService {

    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final ApiModelRepository apiModelRepository;
    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;

    /**
     * 工作流任务节点分页查询
     *
     * @param page: 分页入参
     * @param dto:  工作流任务节点DTO分页查询对象
     * @return Page<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public Page<WorkflowTaskNodeVO> page(Page<WorkflowTaskNode> page, WorkflowTaskNodeDTO dto) {
        queryPageCheck(dto);
        WorkflowTaskNode entity = convertPageQueryModel(dto);
        QueryWrapper<WorkflowTaskNode> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<WorkflowTaskNode> nodePage = workflowTaskNodeRepository.page(page, queryWrapper);
        return assignment(convertNodeVoPage(nodePage));
    }

    /**
     * 分页条件检查
     *
     * @param dto: 工作流任务节点DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryPageCheck(WorkflowTaskNodeDTO dto) {
    }

    /**
     * 分页查询模型转换
     *
     * @param dto: 工作流任务节点DTO对象
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNode convertPageQueryModel(WorkflowTaskNodeDTO dto) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(dto);
    }

    /**
     * 构建分页查询条件，默认按 sort 升序
     *
     * @param entity:       工作流任务节点
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildPageQueryWrapper(WorkflowTaskNode entity, QueryWrapper<WorkflowTaskNode> queryWrapper) {
        queryWrapper.lambda().orderByAsc(WorkflowTaskNode::getSort);
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private Page<WorkflowTaskNodeVO> convertNodeVoPage(Page<WorkflowTaskNode> page) {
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
    private Page<WorkflowTaskNodeVO> assignment(Page<WorkflowTaskNodeVO> voPage) {
        return voPage;
    }

    /**
     * 工作流任务节点列表查询
     *
     * @param dto: 工作流任务节点DTO查询对象
     * @return List<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public List<WorkflowTaskNodeVO> list(WorkflowTaskNodeDTO dto) {
        queryListCheck(dto);
        WorkflowTaskNode entity = convertListQueryModel(dto);
        QueryWrapper<WorkflowTaskNode> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<WorkflowTaskNode> nodeList = workflowTaskNodeRepository.list(queryWrapper);
        return assignment(convertNodeVoList(nodeList));
    }

    /**
     * 集合条件检查
     *
     * @param dto: 工作流任务节点DTO对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void queryListCheck(WorkflowTaskNodeDTO dto) {
    }

    /**
     * 列表查询模型转换
     *
     * @param dto: 工作流任务节点DTO对象
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNode convertListQueryModel(WorkflowTaskNodeDTO dto) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(dto);
    }

    /**
     * 构建列表查询条件，默认按 sort 升序
     *
     * @param entity:       工作流任务节点
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildListQueryWrapper(WorkflowTaskNode entity, QueryWrapper<WorkflowTaskNode> queryWrapper) {
        queryWrapper.lambda().orderByAsc(WorkflowTaskNode::getSort);
    }

    /**
     * 列表显示模型转换
     *
     * @param list: 工作流任务节点列表
     * @return List<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowTaskNodeVO> convertNodeVoList(List<WorkflowTaskNode> list) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVoList(list);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param voList: 工作流任务节点VO列表
     * @return List<WorkflowNodeVO>
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private List<WorkflowTaskNodeVO> assignment(List<WorkflowTaskNodeVO> voList) {
        return voList;
    }

    /**
     * 工作流任务节点详情查询
     *
     * @param id: id
     * @return WorkflowNodeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    public WorkflowTaskNodeVO getById(Long id) {
        WorkflowTaskNode entity = workflowTaskNodeRepository.getById(id);
        return assignment(convertNodeVo(entity));
    }

    /**
     * 详情显示模型转换
     *
     * @param entity: 工作流任务节点
     * @return WorkflowNodeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNodeVO convertNodeVo(WorkflowTaskNode entity) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNodeVo(entity);
    }

    /**
     * 单条,增强返回参数追加
     *
     * @param vo: 工作流任务节点VO
     * @return WorkflowNodeVO
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNodeVO assignment(WorkflowTaskNodeVO vo) {
        return vo;
    }

    /**
     * 新增工作流任务节点
     *
     * @param saveDTO 工作流任务节点新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(WorkflowTaskNodeSaveDTO saveDTO) {
        saveCheck(saveDTO);
        WorkflowTaskNode entity = convertSaveModel(saveDTO);
        boolean result = workflowTaskNodeRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    /**
     * 保存检查：编辑锁校验、按API模型回填节点信息、默认值兜底
     *
     * @param saveDTO: 工作流任务节点保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void saveCheck(WorkflowTaskNodeSaveDTO saveDTO) {
        assertWorkflowNotEnabled(saveDTO.getWorkflowId());
        fillModelNodeInfo(saveDTO);
        checkConfig(saveDTO.getWorkflowId(), saveDTO.getNodeKey(), saveDTO.getNodeName(), saveDTO.getNodeType(), saveDTO.getSourceModelCode());
        if (saveDTO.getRunMode() == null) {
            saveDTO.setRunMode("SYNC");
        }
        if (saveDTO.getFailStrategy() == null) {
            saveDTO.setFailStrategy("CONTINUE");
        }
        fillRecordConfigDefaults(saveDTO);
        checkRecordConfig(saveDTO.getTriggerMode(), saveDTO.getRecordKeyCode(), saveDTO.getRecordKeyExpr(),
                saveDTO.getRepeatPolicy(), saveDTO.getCompletionPolicy(), saveDTO.getExpectedCountExpr());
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
     * @param saveDTO: 工作流任务节点保存Dto
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNode convertSaveModel(WorkflowTaskNodeSaveDTO saveDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(saveDTO);
    }

    /**
     * 新增后处理：失效节点列表缓存及工作流路由缓存
     *
     * @param entity: 工作流任务节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterSave(WorkflowTaskNode entity) {
        workflowTaskNodeRepository.clearListCache(entity.getWorkflowId());
        workflowRuntimeRouteService.clearTenantRouteCache();
    }

    /**
     * 修改工作流任务节点
     *
     * @param updateDTO 工作流任务节点修改对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-06-19
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(WorkflowTaskNodeUpdateDTO updateDTO) {
        updateCheck(updateDTO);
        WorkflowTaskNode oldEntity = workflowTaskNodeRepository.getById(updateDTO.getId());
        WorkflowTaskNode entity = convertUpdateModel(updateDTO);
        LambdaUpdateWrapper<WorkflowTaskNode> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = workflowTaskNodeRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity, oldEntity);
        }
        return result;
    }

    /**
     * 更新检查：编辑锁校验、按API模型回填节点信息
     *
     * @param updateDTO: 工作流任务节点更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void updateCheck(WorkflowTaskNodeUpdateDTO updateDTO) {
        ArgumentAssert.notNull(updateDTO.getId(), "id不能为空");
        assertWorkflowNotEnabled(updateDTO.getWorkflowId());
        fillModelNodeInfo(updateDTO);
        checkConfig(updateDTO.getWorkflowId(), updateDTO.getNodeKey(), updateDTO.getNodeName(), updateDTO.getNodeType(), updateDTO.getSourceModelCode());
        fillRecordConfigDefaults(updateDTO);
        checkRecordConfig(updateDTO.getTriggerMode(), updateDTO.getRecordKeyCode(), updateDTO.getRecordKeyExpr(),
                updateDTO.getRepeatPolicy(), updateDTO.getCompletionPolicy(), updateDTO.getExpectedCountExpr());
    }

    /**
     * 修改模型转换
     *
     * @param updateDTO: 工作流任务节点更新对象
     * @return WorkflowNode
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private WorkflowTaskNode convertUpdateModel(WorkflowTaskNodeUpdateDTO updateDTO) {
        return WorkflowNodeConvert.INSTANCE.convertWorkflowNode(updateDTO);
    }

    /**
     * 构建修改条件
     *
     * @param entity:        工作流任务节点
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void buildUpdateWrapper(WorkflowTaskNode entity, LambdaUpdateWrapper<WorkflowTaskNode> updateWrapper) {
        updateWrapper.eq(WorkflowTaskNode::getId, entity.getId());
    }

    /**
     * 修改后处理：失效节点列表缓存及工作流路由缓存（覆盖新旧所属工作流）
     *
     * @param entity:    工作流任务节点
     * @param oldEntity: 修改前的工作流任务节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterUpdate(WorkflowTaskNode entity, WorkflowTaskNode oldEntity) {
        if (oldEntity != null) {
            workflowTaskNodeRepository.clearListCache(oldEntity.getWorkflowId());
        }
        workflowTaskNodeRepository.clearListCache(entity.getWorkflowId());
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
        WorkflowTaskNode entity = workflowTaskNodeRepository.getById(id);
        deleteCheck(entity);
        boolean result = workflowTaskNodeRepository.removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }

    /**
     * 删除检查
     *
     * @param entity: 工作流任务节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void deleteCheck(WorkflowTaskNode entity) {
        ArgumentAssert.notNull(entity, "配置不存在，无法删除");
        assertWorkflowNotEnabled(entity.getWorkflowId());
    }

    /**
     * 删除后处理：失效节点列表缓存及工作流路由缓存
     *
     * @param entity: 工作流任务节点
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void afterDelete(WorkflowTaskNode entity) {
        workflowTaskNodeRepository.clearListCache(entity.getWorkflowId());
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
        ArgumentAssert.isTrue(WorkflowNodeTypeEnum.contains(nodeType), "节点类型不合法");
        ArgumentAssert.notEmpty(sourceModelCode, "节点API模型不能为空");
    }

    private void fillRecordConfigDefaults(WorkflowTaskNodeSaveDTO saveDTO) {
        if (StringUtils.isBlank(saveDTO.getTriggerMode())) {
            saveDTO.setTriggerMode(WorkflowNodeTriggerModeEnum.defaultMode().getCode());
        }
        if (StringUtils.isBlank(saveDTO.getRepeatPolicy())) {
            saveDTO.setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.defaultPolicy().getCode());
        }
        if (StringUtils.isBlank(saveDTO.getCompletionPolicy())) {
            saveDTO.setCompletionPolicy(WorkflowNodeCompletionPolicyEnum.defaultPolicy().getCode());
        }
    }

    private void fillRecordConfigDefaults(WorkflowTaskNodeUpdateDTO updateDTO) {
        if (StringUtils.isBlank(updateDTO.getTriggerMode())) {
            updateDTO.setTriggerMode(WorkflowNodeTriggerModeEnum.defaultMode().getCode());
        }
        if (StringUtils.isBlank(updateDTO.getRepeatPolicy())) {
            updateDTO.setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.defaultPolicy().getCode());
        }
        if (StringUtils.isBlank(updateDTO.getCompletionPolicy())) {
            updateDTO.setCompletionPolicy(WorkflowNodeCompletionPolicyEnum.defaultPolicy().getCode());
        }
    }

    private void checkRecordConfig(String triggerMode,
                                   String recordKeyCode,
                                   String recordKeyExpr,
                                   String repeatPolicy,
                                   String completionPolicy,
                                   String expectedCountExpr) {
        ArgumentAssert.isTrue(WorkflowNodeTriggerModeEnum.contains(triggerMode), "节点触发模式不合法");
        ArgumentAssert.isTrue(WorkflowNodeRepeatPolicyEnum.contains(repeatPolicy), "重复记录策略不合法");
        ArgumentAssert.isTrue(WorkflowNodeCompletionPolicyEnum.contains(completionPolicy), "完成策略不合法");
        if (WorkflowNodeTriggerModeEnum.REPEATABLE.getCode().equals(triggerMode)) {
            ArgumentAssert.notEmpty(recordKeyCode, "可重复节点记录标识编码不能为空");
            ArgumentAssert.notEmpty(recordKeyExpr, "可重复节点记录标识取值表达式不能为空");
        }
        if (WorkflowNodeCompletionPolicyEnum.COUNT_REACHED.getCode().equals(completionPolicy)) {
            ArgumentAssert.notEmpty(expectedCountExpr, "COUNT_REACHED完成策略的期望记录数量表达式不能为空");
        }
    }

    /**
     * 按API模型回填保存对象的节点编码、名称、源模型名称
     *
     * @param saveDTO: 工作流任务节点保存Dto
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillModelNodeInfo(WorkflowTaskNodeSaveDTO saveDTO) {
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
     * @param updateDTO: 工作流任务节点更新对象
     * @author zhouxinlei
     * @since 2026-06-19
     */
    private void fillModelNodeInfo(WorkflowTaskNodeUpdateDTO updateDTO) {
        ArgumentAssert.notEmpty(updateDTO.getSourceModelCode(), "节点API模型不能为空");
        ApiModelInfo apiModel = apiModelRepository.getByCode(null, updateDTO.getSourceModelCode());
        ArgumentAssert.notNull(apiModel, "节点API模型不存在");
        updateDTO.setNodeKey(apiModel.getCode());
        updateDTO.setNodeName(StringUtils.defaultIfBlank(apiModel.getName(), apiModel.getCode()));
        updateDTO.setSourceModelName(apiModel.getName());
    }
}
