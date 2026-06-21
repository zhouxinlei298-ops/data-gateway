package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.ValueMappingItemService;
import org.apollo.data.gateway.domain.convert.mapping.ValueMappingItemConvert;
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

    @Override
    public List<ValueMappingItemVO> listByValueMappingId(Long valueMappingId) {
        return list(new ValueMappingItemDTO().setValueMappingId(valueMappingId));
    }

    private List<ValueMappingItemVO> list(ValueMappingItemDTO dto) {
        queryListCheck(dto);
        ValueMappingItem entity = convertListQueryModel(dto);
        QueryWrapper<ValueMappingItem> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<ValueMappingItem> itemList = valueMappingItemRepository.list(queryWrapper);
        return assignment(convertVoList(itemList));
    }

    private void queryListCheck(ValueMappingItemDTO dto) {
    }

    private ValueMappingItem convertListQueryModel(ValueMappingItemDTO dto) {
        return ValueMappingItemConvert.INSTANCE.convertEntity(dto);
    }

    private void buildListQueryWrapper(ValueMappingItem entity, QueryWrapper<ValueMappingItem> queryWrapper) {
        queryWrapper.lambda().orderByAsc(ValueMappingItem::getSort);
    }

    private List<ValueMappingItemVO> convertVoList(List<ValueMappingItem> list) {
        return ValueMappingItemConvert.INSTANCE.convertVoList(list);
    }

    private List<ValueMappingItemVO> assignment(List<ValueMappingItemVO> voList) {
        return voList;
    }

    @Override
    public ValueMappingItemVO getById(Long id) {
        ValueMappingItem entity = valueMappingItemRepository.getById(id);
        return assignment(convertVo(entity));
    }

    private ValueMappingItemVO convertVo(ValueMappingItem entity) {
        return ValueMappingItemConvert.INSTANCE.convertVo(entity);
    }

    private ValueMappingItemVO assignment(ValueMappingItemVO vo) {
        return vo;
    }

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

    private void saveCheck(ValueMappingItemSaveDTO dto) {
        ArgumentAssert.notNull(dto.getValueMappingId(), "值映射规则ID不能为空");
        ArgumentAssert.notEmpty(dto.getSourceValue(), "源值不能为空");
        ArgumentAssert.notEmpty(dto.getTargetValue(), "目标值不能为空");
        if (dto.getSort() == null) {
            dto.setSort(0);
        }
    }

    private ValueMappingItem convertSaveModel(ValueMappingItemSaveDTO dto) {
        return ValueMappingItemConvert.INSTANCE.convertEntity(dto);
    }

    private void afterSave(ValueMappingItem entity) {
        valueMappingRepository.clearValueMappingCache(entity.getValueMappingId());
        clearAffectedFieldMappingCache(entity.getValueMappingId());
    }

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

    private void updateCheck(ValueMappingItemUpdateDTO dto) {
        ArgumentAssert.notNull(dto.getId(), "id不能为空");
        ArgumentAssert.notEmpty(dto.getSourceValue(), "源值不能为空");
        ArgumentAssert.notEmpty(dto.getTargetValue(), "目标值不能为空");
    }

    private ValueMappingItem convertUpdateModel(ValueMappingItemUpdateDTO dto) {
        return ValueMappingItemConvert.INSTANCE.convertEntity(dto);
    }

    private void buildUpdateWrapper(ValueMappingItem entity, LambdaUpdateWrapper<ValueMappingItem> updateWrapper) {
        updateWrapper.eq(ValueMappingItem::getId, entity.getId());
    }

    private void afterUpdate(ValueMappingItem entity, ValueMappingItem oldEntity) {
        if (oldEntity != null) {
            valueMappingRepository.clearValueMappingCache(oldEntity.getValueMappingId());
            clearAffectedFieldMappingCache(oldEntity.getValueMappingId());
        }
        valueMappingRepository.clearValueMappingCache(entity.getValueMappingId());
        clearAffectedFieldMappingCache(entity.getValueMappingId());
    }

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

    private void deleteCheck(ValueMappingItem entity) {
        ArgumentAssert.notNull(entity, "值映射项不存在");
    }

    private void afterDelete(ValueMappingItem entity) {
        valueMappingRepository.clearValueMappingCache(entity.getValueMappingId());
        clearAffectedFieldMappingCache(entity.getValueMappingId());
    }

    private void clearAffectedFieldMappingCache(Long valueMappingId) {
        List<FieldMapping> fieldMappingList = fieldMappingRepository.list(new LambdaQueryWrapper<FieldMapping>()
                .eq(FieldMapping::getValueMappingId, valueMappingId));
        fieldMappingList.stream()
                .map(FieldMapping::getMappingId)
                .distinct()
                .forEach(fieldMappingRepository::clearFieldMappingCache);
    }
}
