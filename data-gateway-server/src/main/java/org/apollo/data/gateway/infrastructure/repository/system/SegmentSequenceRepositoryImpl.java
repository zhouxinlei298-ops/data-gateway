package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.SegmentSequenceRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SegmentSequence;
import org.apollo.data.gateway.infrastructure.mapper.SegmentSequenceMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 自增序列 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class SegmentSequenceRepositoryImpl extends ServiceImpl<SegmentSequenceMapper, SegmentSequence> implements SegmentSequenceRepository {

}
