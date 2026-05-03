package org.apollo.data.gateway.domain.service.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.mapping.ValueMappingService;
import org.apollo.data.gateway.domain.convert.mapping.ValueMappingConvert;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingVO;
import org.apollo.data.gateway.domain.repository.mapping.ValueMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;
import org.apollo.data.gateway.infrastructure.mapper.ValueMappingItemMapper;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 值映射规则组 服务实现类
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ValueMappingServiceImpl implements ValueMappingService {

    private final ValueMappingRepository valueMappingRepository;
    private final ValueMappingItemMapper valueMappingItemMapper;

    @Override
    public Page<ValueMappingVO> page(Page<ValueMapping> page, ValueMappingDTO dto) {
        LambdaQueryWrapper<ValueMapping> wrapper = new LambdaQueryWrapper<>();
        if (dto.getMappingName() != null) {
            wrapper.like(ValueMapping::getMappingName, dto.getMappingName());
        }
        if (dto.getMappingCode() != null) {
            wrapper.like(ValueMapping::getMappingCode, dto.getMappingCode());
        }
        if (dto.getStatus() != null) {
            wrapper.eq(ValueMapping::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(ValueMapping::getCreatedAt);
        Page<ValueMapping> resultPage = valueMappingRepository.page(page, wrapper);
        Page<ValueMappingVO> voPage = ValueMappingConvert.INSTANCE.convertValueMappingVoPage(resultPage);
        voPage.getRecords().forEach(this::fillItems);
        return voPage;
    }

    @Override
    public List<ValueMappingVO> list(ValueMappingDTO dto) {
        LambdaQueryWrapper<ValueMapping> wrapper = new LambdaQueryWrapper<>();
        if (dto.getStatus() != null) {
            wrapper.eq(ValueMapping::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(ValueMapping::getCreatedAt);
        List<ValueMapping> list = valueMappingRepository.list(wrapper);
        List<ValueMappingVO> voList = ValueMappingConvert.INSTANCE.convertValueMappingVoList(list);
        voList.forEach(this::fillItems);
        return voList;
    }

    @Override
    public ValueMappingVO getById(Long id) {
        ValueMapping entity = valueMappingRepository.getById(id);
        ArgumentAssert.notNull(entity, "值映射规则不存在");
        ValueMappingVO vo = ValueMappingConvert.INSTANCE.convertValueMappingVo(entity);
        fillItems(vo);
        return vo;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(ValueMappingSaveDTO dto) {
        ArgumentAssert.notEmpty(dto.getMappingName(), "映射名称不能为空");
        ArgumentAssert.notEmpty(dto.getMappingCode(), "映射编码不能为空");

        ValueMapping entity = ValueMappingConvert.INSTANCE.convertValueMapping(dto);
        valueMappingRepository.save(entity);

        saveItems(entity.getId(), dto.getItems());
        return true;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(ValueMappingUpdateDTO dto) {
        ArgumentAssert.notNull(dto.getId(), "id不能为空");
        ArgumentAssert.notEmpty(dto.getMappingName(), "映射名称不能为空");
        ArgumentAssert.notEmpty(dto.getMappingCode(), "映射编码不能为空");

        ValueMapping entity = ValueMappingConvert.INSTANCE.convertValueMapping(dto);
        LambdaUpdateWrapper<ValueMapping> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ValueMapping::getId, dto.getId());
        valueMappingRepository.update(entity, updateWrapper);

        // 先删后插
        deleteItems(dto.getId());
        saveItems(dto.getId(), dto.getItems());

        // 清除缓存
        valueMappingRepository.clearValueMappingCache(dto.getId());
        return true;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        deleteItems(id);
        valueMappingRepository.clearValueMappingCache(id);
        return valueMappingRepository.removeById(id);
    }

    private void saveItems(Long valueMappingId, List<ValueMappingItemDTO> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            ValueMappingItemDTO itemDto = items.get(i);
            ValueMappingItem item = new ValueMappingItem();
            item.setValueMappingId(valueMappingId);
            item.setSourceValue(itemDto.getSourceValue());
            item.setTargetValue(itemDto.getTargetValue());
            item.setSort(itemDto.getSort() != null ? itemDto.getSort() : i);
            valueMappingItemMapper.insert(item);
        }
    }

    private void deleteItems(Long valueMappingId) {
        LambdaQueryWrapper<ValueMappingItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ValueMappingItem::getValueMappingId, valueMappingId);
        valueMappingItemMapper.delete(wrapper);
    }

    private void fillItems(ValueMappingVO vo) {
        LambdaQueryWrapper<ValueMappingItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ValueMappingItem::getValueMappingId, vo.getId());
        wrapper.orderByAsc(ValueMappingItem::getSort);
        List<ValueMappingItem> items = valueMappingItemMapper.selectList(wrapper);
        vo.setItems(org.apollo.data.gateway.domain.convert.mapping.ValueMappingItemConvert.INSTANCE.convertVoList(items));
    }
}
