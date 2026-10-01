package org.apollo.data.gateway.application.service.mapping;

import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemBatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingItemVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;

/**
 * 值映射项 服务类
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
public interface ValueMappingItemService {

    /**
     * 根据值映射规则ID查询映射项列表
     *
     * @param valueMappingId 值映射规则ID
     * @return List<ValueMappingItemVO>
     */
    List<ValueMappingItemVO> listByValueMappingId(Long valueMappingId);

    /**
     * 值映射项分页查询
     *
     * @param page 分页参数
     * @param dto 值映射项查询对象
     * @return 值映射项VO分页对象
     */
    Page<ValueMappingItemVO> page(Page<ValueMappingItem> page, ValueMappingItemDTO dto);

    /**
     * 值映射项详情查询
     *
     * @param id id
     * @return ValueMappingItemVO
     */
    ValueMappingItemVO getById(Long id);

    /**
     * 新增值映射项
     *
     * @param dto 值映射项新增对象
     * @return boolean
     */
    boolean save(ValueMappingItemSaveDTO dto);

    /**
     * 批量新增值映射项
     *
     * @param batchSaveDto 值映射项批量新增对象
     * @return boolean
     */
    boolean batchSave(ValueMappingItemBatchSaveDTO batchSaveDto);

    /**
     * 修改值映射项
     *
     * @param dto 值映射项修改对象
     * @return boolean
     */
    boolean updateById(ValueMappingItemUpdateDTO dto);

    /**
     * 删除值映射项
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);
}
