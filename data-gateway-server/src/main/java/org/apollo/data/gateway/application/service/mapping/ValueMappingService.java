package org.apollo.data.gateway.application.service.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.ValueMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.ValueMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMapping;

import java.util.List;

/**
 * 值映射规则组 服务类
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
public interface ValueMappingService {

    Page<ValueMappingVO> page(Page<ValueMapping> page, ValueMappingDTO dto);

    List<ValueMappingVO> list(ValueMappingDTO dto);

    ValueMappingVO getById(Long id);

    boolean save(ValueMappingSaveDTO dto);

    boolean updateById(ValueMappingUpdateDTO dto);

    boolean deleteById(Long id);
}
