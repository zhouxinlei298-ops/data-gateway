package org.apollo.data.gateway.application.service.mapping;

import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingItemUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingItemVO;

import java.util.List;

/**
 * 值映射项 服务类
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
public interface ValueMappingItemService {

    List<ValueMappingItemVO> listByValueMappingId(Long valueMappingId);

    ValueMappingItemVO getById(Long id);

    boolean save(ValueMappingItemSaveDTO dto);

    boolean updateById(ValueMappingItemUpdateDTO dto);

    boolean deleteById(Long id);
}
