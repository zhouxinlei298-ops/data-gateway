package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.ValueMappingItemService;
import org.apollo.data.gateway.domain.convert.mapping.ValueMappingItemConvert;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemBatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingItemVO;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.ValueMappingItemRepository;
import org.apollo.data.gateway.domain.repository.mapping.ValueMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 值映射项 服务实现类
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ValueMappingItemServiceImpl implements ValueMappingItemService {

    private final ValueMappingItemRepository valueMappingItemRepository;
    private final ValueMappingRepository valueMappingRepository;
    private final FieldMappingRepository fieldMappingRepository;

    /**
     * 根据值映射规则ID查询映射项列表
     *
     * @param valueMappingId: 值映射规则ID
     * @return List<ValueMappingItemVO>
     * @author zhouxinlei
     * @since 2026-05-03
     */
    @Override
    public List<ValueMappingItemVO> listByValueMappingId(Long valueMappingId) {
        return list(new ValueMappingItemDTO().setValueMappingId(valueMappingId));
    }

    /**
     * 分页条件查询
     *
     * @param page 分页参数
     * @param dto 值映射项DTO查询对象
     * @return 值映射项VO分页对象
     */
    @Override
    public Page<ValueMappingItemVO> page(Page<ValueMappingItem> page, ValueMappingItemDTO dto) {
        LambdaQueryWrapper<ValueMappingItem> queryWrapper = new LambdaQueryWrapper<>();
        if (dto.getValueMappingId() != null) {
            queryWrapper.eq(ValueMappingItem::getValueMappingId, dto.getValueMappingId());
        }
        if (dto.getSourceValue() != null) {
            queryWrapper.like(ValueMappingItem::getSourceValue, dto.getSourceValue());
        }
        if (dto.getTargetValue() != null) {
            queryWrapper.like(ValueMappingItem::getTargetValue, dto.getTargetValue());
        }
        if (dto.getSort() != null) {
            queryWrapper.eq(ValueMappingItem::getSort, dto.getSort());
        }
        queryWrapper.orderByAsc(ValueMappingItem::getSort).orderByAsc(ValueMappingItem::getId);
        Page<ValueMappingItem> resultPage = valueMappingItemRepository.page(page, queryWrapper);
        return ValueMappingItemConvert.INSTANCE.convertValueMappingItemVoPage(resultPage);
    }

    /**
     * 集合条件查询
     *
     * @param dto: 值映射项DTO查询对象
     * @return List<ValueMappingItemVO>
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private List<ValueMappingItemVO> list(ValueMappingItemDTO dto) {
        queryListCheck(dto);
        ValueMappingItem entity = convertListQueryModel(dto);
        QueryWrapper<ValueMappingItem> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<ValueMappingItem> itemList = valueMappingItemRepository.list(queryWrapper);
        return assignment(convertVoList(itemList));
    }

    /**
     * 集合条件检查
     *
     * @param dto: 值映射项DTO对象
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void queryListCheck(ValueMappingItemDTO dto) {
    }

    /**
     * 列表查询模型转换
     *
     * @param dto: 值映射项DTO对象
     * @return ValueMappingItem
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private ValueMappingItem convertListQueryModel(ValueMappingItemDTO dto) {
        return ValueMappingItemConvert.INSTANCE.convertEntity(dto);
    }

    /**
     * 构建列表查询条件
     *
     * @param entity:       值映射项
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void buildListQueryWrapper(ValueMappingItem entity, QueryWrapper<ValueMappingItem> queryWrapper) {
        queryWrapper.lambda().orderByAsc(ValueMappingItem::getSort);
    }

    /**
     * 列表显示模型转换
     *
     * @param itemList: 值映射项列表
     * @return List<ValueMappingItemVO>
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private List<ValueMappingItemVO> convertVoList(List<ValueMappingItem> itemList) {
        return ValueMappingItemConvert.INSTANCE.convertVoList(itemList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param voList: 值映射项VO列表
     * @return List<ValueMappingItemVO>
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private List<ValueMappingItemVO> assignment(List<ValueMappingItemVO> voList) {
        return voList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ValueMappingItemVO
     * @author zhouxinlei
     * @since 2026-05-03
     */
    @Override
    public ValueMappingItemVO getById(Long id) {
        ValueMappingItem entity = valueMappingItemRepository.getById(id);
        return assignment(convertVo(entity));
    }

    /**
     * 详情显示模型转换
     *
     * @param entity: 值映射项
     * @return ValueMappingItemVO
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private ValueMappingItemVO convertVo(ValueMappingItem entity) {
        return ValueMappingItemConvert.INSTANCE.convertVo(entity);
    }

    /**
     * 单条,增强返回参数追加
     *
     * @param vo: 值映射项VO
     * @return ValueMappingItemVO
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private ValueMappingItemVO assignment(ValueMappingItemVO vo) {
        return vo;
    }

    /**
     * 新增值映射项
     *
     * @param dto 值映射项新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-05-03
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ValueMappingItemSaveDTO dto) {
        saveCheck(dto);
        ValueMappingItem entity = convertSaveModel(dto);
        boolean result = valueMappingItemRepository.save(entity);
        if (result) {
            afterSave(entity);
        }
        return result;
    }

    /**
     * 批量新增值映射项
     *
     * @param batchSaveDto 值映射项批量新增对象
     * @return boolean
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean batchSave(ValueMappingItemBatchSaveDTO batchSaveDto) {
        Long valueMappingId = batchSaveDto.getValueMappingId();
        ArgumentAssert.notNull(valueMappingId, "值映射规则ID不能为空");
        List<ValueMappingItemSaveDTO> dtoList = batchSaveDto.getItemList();
        if (dtoList == null || dtoList.isEmpty()) {
            return false;
        }
        // 统一填充所属规则ID，再逐条校验与转换
        List<ValueMappingItem> entityList = dtoList.stream()
                .peek(dto -> dto.setValueMappingId(valueMappingId))
                .peek(this::saveCheck)
                .map(this::convertSaveModel)
                .toList();
        boolean result = valueMappingItemRepository.saveBatch(entityList);
        if (result && !entityList.isEmpty()) {
            // 同属一个值映射规则，失效一次缓存即可
            afterSave(entityList.get(0));
        }
        return result;
    }

    /**
     * 保存检查
     *
     * @param dto: 值映射项保存Dto
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void saveCheck(ValueMappingItemSaveDTO dto) {
        ArgumentAssert.notNull(dto.getValueMappingId(), "值映射规则ID不能为空");
        ArgumentAssert.notEmpty(dto.getSourceValue(), "源值不能为空");
        ArgumentAssert.notEmpty(dto.getTargetValue(), "目标值不能为空");
        if (dto.getSort() == null) {
            dto.setSort(0);
        }
    }

    /**
     * 新增模型转换
     *
     * @param dto: 值映射项保存Dto
     * @return ValueMappingItem
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private ValueMappingItem convertSaveModel(ValueMappingItemSaveDTO dto) {
        return ValueMappingItemConvert.INSTANCE.convertEntity(dto);
    }

    /**
     * 新增后处理：失效值映射缓存及关联字段映射缓存
     *
     * @param entity: 值映射项
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void afterSave(ValueMappingItem entity) {
        valueMappingRepository.clearValueMappingCache(entity.getValueMappingId());
        clearAffectedFieldMappingCache(entity.getValueMappingId());
    }

    /**
     * 修改值映射项
     *
     * @param dto 值映射项修改对象
     * @return boolean
     * @author zhouxinlei
     * @since 2026-05-03
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ValueMappingItemUpdateDTO dto) {
        updateCheck(dto);
        ValueMappingItem oldEntity = valueMappingItemRepository.getById(dto.getId());
        ValueMappingItem entity = convertUpdateModel(dto);
        LambdaUpdateWrapper<ValueMappingItem> updateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, updateWrapper);
        boolean result = valueMappingItemRepository.update(entity, updateWrapper);
        if (result) {
            afterUpdate(entity, oldEntity);
        }
        return result;
    }

    /**
     * 更新检查
     *
     * @param dto: 值映射项更新对象
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void updateCheck(ValueMappingItemUpdateDTO dto) {
        ArgumentAssert.notNull(dto.getId(), "id不能为空");
        ArgumentAssert.notEmpty(dto.getSourceValue(), "源值不能为空");
        ArgumentAssert.notEmpty(dto.getTargetValue(), "目标值不能为空");
    }

    /**
     * 修改模型转换
     *
     * @param dto: 值映射项更新对象
     * @return ValueMappingItem
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private ValueMappingItem convertUpdateModel(ValueMappingItemUpdateDTO dto) {
        return ValueMappingItemConvert.INSTANCE.convertEntity(dto);
    }

    /**
     * 构建修改条件
     *
     * @param entity:        值映射项
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void buildUpdateWrapper(ValueMappingItem entity, LambdaUpdateWrapper<ValueMappingItem> updateWrapper) {
        updateWrapper.eq(ValueMappingItem::getId, entity.getId());
    }

    /**
     * 修改后处理：失效值映射缓存及关联字段映射缓存（覆盖新旧所属规则）
     *
     * @param entity:    值映射项
     * @param oldEntity: 修改前的值映射项
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void afterUpdate(ValueMappingItem entity, ValueMappingItem oldEntity) {
        if (oldEntity != null) {
            valueMappingRepository.clearValueMappingCache(oldEntity.getValueMappingId());
            clearAffectedFieldMappingCache(oldEntity.getValueMappingId());
        }
        valueMappingRepository.clearValueMappingCache(entity.getValueMappingId());
        clearAffectedFieldMappingCache(entity.getValueMappingId());
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2026-05-03
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        ValueMappingItem entity = valueMappingItemRepository.getById(id);
        deleteCheck(entity);
        boolean result = valueMappingItemRepository.removeById(id);
        if (result) {
            afterDelete(entity);
        }
        return result;
    }

    /**
     * 删除检查
     *
     * @param entity: 值映射项
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void deleteCheck(ValueMappingItem entity) {
        ArgumentAssert.notNull(entity, "值映射项不存在");
    }

    /**
     * 删除后处理：失效值映射缓存及关联字段映射缓存
     *
     * @param entity: 值映射项
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void afterDelete(ValueMappingItem entity) {
        valueMappingRepository.clearValueMappingCache(entity.getValueMappingId());
        clearAffectedFieldMappingCache(entity.getValueMappingId());
    }

    /**
     * 失效引用了指定值映射规则的字段映射缓存
     *
     * @param valueMappingId: 值映射规则ID
     * @author zhouxinlei
     * @since 2026-05-03
     */
    private void clearAffectedFieldMappingCache(Long valueMappingId) {
        List<FieldMapping> fieldMappingList = fieldMappingRepository.list(new LambdaQueryWrapper<FieldMapping>()
                .eq(FieldMapping::getValueMappingId, valueMappingId));
        fieldMappingList.stream()
                .map(FieldMapping::getMappingId)
                .distinct()
                .forEach(fieldMappingRepository::clearFieldMappingCache);
    }
}
