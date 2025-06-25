package org.apollo.data.gateway.infrastructure.repository.system;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.SegmentSequenceRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SegmentSequence;
import org.apollo.data.gateway.infrastructure.mapper.SegmentSequenceMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Date;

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

    @Override
    public BigDecimal getSegmentSequenceId(String type) {
        SegmentSequence segmentSequence = baseMapper.selectOne(new LambdaQueryWrapper<SegmentSequence>()
                .eq(SegmentSequence::getType, type));
        String currentDate = DateUtil.format(new Date(), DatePattern.PURE_DATE_PATTERN);
        BigDecimal maxIdDecimal = new BigDecimal(segmentSequence.getMaxId().toString());
        BigDecimal stepDecimal = new BigDecimal(segmentSequence.getStep().toString());
        BigDecimal sumDecimal = maxIdDecimal.add(stepDecimal);
        String maxIdStr = currentDate.concat(sumDecimal.toString());
        long maxId = Long.parseLong(maxIdStr);
        segmentSequence.setMaxId(sumDecimal.longValue());
        baseMapper.updateById(segmentSequence);
        return new BigDecimal(maxId);
    }
}
