package org.apollo.data.gateway.infrastructure.framework.sharding;

import org.apache.shardingsphere.sharding.api.sharding.standard.PreciseShardingValue;
import org.apache.shardingsphere.sharding.api.sharding.standard.RangeShardingValue;
import org.apache.shardingsphere.sharding.api.sharding.standard.StandardShardingAlgorithm;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.Properties;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-07-09 13:55:29
 */
@Component
public class HalfMonthShardingAlgorithm implements StandardShardingAlgorithm<LocalDate> {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");

    /**
     * 表名前缀
     */
    private String tablePrefix;


    @Override
    public String doSharding(Collection<String> availableTargetNames, PreciseShardingValue<LocalDate> shardingValue) {
        LocalDate date = shardingValue.getValue();
        // 判断是上半月(01)还是下半月(16)
        String halfMonthSuffix = date.getDayOfMonth() <= 15 ? "1" : "2";
        return tablePrefix + date.format(FORMATTER) + halfMonthSuffix;
    }

    @Override
    public Collection<String> doSharding(Collection<String> availableTargetNames, RangeShardingValue<LocalDate> shardingValue) {
        // 范围查询逻辑（与之前类似）
        Collection<String> result = new ArrayList<>();
        LocalDate startDate = shardingValue.getValueRange().lowerEndpoint();
        LocalDate endDate = shardingValue.getValueRange().upperEndpoint();

        LocalDate current = LocalDate.of(startDate.getYear(), startDate.getMonth(), 1);
        while (!current.isAfter(endDate)) {
            // 上半月表
            String firstHalfTable = tablePrefix + current.format(FORMATTER) + "1";
            if (availableTargetNames.contains(firstHalfTable)) {
                result.add(firstHalfTable);
            }

            // 下半月表
            String secondHalfTable = tablePrefix + current.format(FORMATTER) + "2";
            if (availableTargetNames.contains(secondHalfTable)) {
                result.add(secondHalfTable);
            }

            current = current.plusMonths(1);
        }
        return result;
    }

    @Override
    public void init(Properties props) {
        StandardShardingAlgorithm.super.init(props);
        // 从配置中获取表名前缀，默认为 "t_order_"
        tablePrefix = props.getProperty("table-prefix", "t_order_");
    }

    @Override
    public String getType() {
        return "HALF_MONTH";
    }
}
