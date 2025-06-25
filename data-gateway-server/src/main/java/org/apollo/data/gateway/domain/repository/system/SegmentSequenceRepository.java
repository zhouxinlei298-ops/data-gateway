package org.apollo.data.gateway.domain.repository.system;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.system.SegmentSequence;

import java.math.BigDecimal;

/**
 * <p>
 * 自增序列 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface SegmentSequenceRepository extends IService<SegmentSequence> {

    /**
     * 生成id
     *
     * @param type 业务类型
     * @return BigDecimal
     */
    BigDecimal getSegmentSequenceId(String type);

}
