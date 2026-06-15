package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.ValueMappingItemService;
import org.apollo.data.gateway.domain.convert.mapping.ValueMappingItemConvert;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingItemVO;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.ValueMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;
import org.apollo.data.gateway.infrastructure.mapper.ValueMappingItemMapper;
import org.springframework.stereotype.Service;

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

    private final ValueMappingItemMapper valueMappingItemMapper;
    private final ValueMappingRepository valueMappingRepository;
    private final FieldMappingRepository fieldMappingRepository;

    @Override
    public List<ValueMappingItemVO> listByValueMappingId(Long valueMappingId) {
        ArgumentAssert.notNull(valueMappingId, "值映射规则ID不能为空");
        LambdaQueryWrapper<ValueMappingItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ValueMappingItem::getValueMappingId, valueMappingId);
        wrapper.orderByAsc(ValueMappingItem::getSort);
        List<ValueMappingItem> items = valueMappingItemMapper.selectList(wrapper);
        return ValueMappingItemConvert.INSTANCE.convertVoList(items);
    }

    @Override
    public ValueMappingItemVO getById(Long id) {
        ValueMappingItem item = valueMappingItemMapper.selectById(id);
        ArgumentAssert.notNull(item, "值映射项不存在");
        return ValueMappingItemConvert.INSTANCE.convertVo(item);
    }

    @Override
    public boolean save(ValueMappingItemSaveDTO dto) {
        ArgumentAssert.notNull(dto.getValueMappingId(), "值映射规则ID不能为空");
        ArgumentAssert.notEmpty(dto.getSourceValue(), "源值不能为空");
        ArgumentAssert.notEmpty(dto.getTargetValue(), "目标值不能为空");

        ValueMappingItem item = ValueMappingItemConvert.INSTANCE.convertEntity(dto);
        valueMappingItemMapper.insert(item);
        valueMappingRepository.clearValueMappingCache(dto.getValueMappingId());
        clearAffectedFieldMappingCache(dto.getValueMappingId());
        return true;
    }

    @Override
    public boolean updateById(ValueMappingItemUpdateDTO dto) {
        ArgumentAssert.notNull(dto.getId(), "id不能为空");

        ValueMappingItem existing = valueMappingItemMapper.selectById(dto.getId());
        ArgumentAssert.notNull(existing, "值映射项不存在");

        ValueMappingItem item = ValueMappingItemConvert.INSTANCE.convertEntity(dto);
        valueMappingItemMapper.updateById(item);
        valueMappingRepository.clearValueMappingCache(existing.getValueMappingId());
        clearAffectedFieldMappingCache(existing.getValueMappingId());
        return true;
    }

    @Override
    public boolean deleteById(Long id) {
        ValueMappingItem existing = valueMappingItemMapper.selectById(id);
        ArgumentAssert.notNull(existing, "值映射项不存在");

        valueMappingItemMapper.deleteById(id);
        valueMappingRepository.clearValueMappingCache(existing.getValueMappingId());
        clearAffectedFieldMappingCache(existing.getValueMappingId());
        return true;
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
