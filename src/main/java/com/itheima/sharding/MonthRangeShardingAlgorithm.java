package com.itheima.sharding;


import org.apache.shardingsphere.api.sharding.standard.RangeShardingAlgorithm;
import org.apache.shardingsphere.api.sharding.standard.RangeShardingValue;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Collections; // 用于返回空集

/**
 * 自定义分表算法：基于 java.time.LocalDateTime 的范围分片
 * 泛型已更改为 <LocalDateTime>
 */
public class MonthRangeShardingAlgorithm implements RangeShardingAlgorithm<LocalDateTime>
        /* 您可能在此处也实现了 PreciseShardingAlgorithm<LocalDateTime> */ {

    private static final DateTimeFormatter FORMATTER_MONTH = DateTimeFormatter.ofPattern("MM");
    private static final int YEAR = 2024; // 假设处理 2024 年数据

    // ---------------------- Range Sharding (范围分片: BETWEEN/ > / < 查询) ----------------------

    @Override
    public Collection<String> doSharding(Collection<String> availableTargetNames, RangeShardingValue<LocalDateTime> shardingValue) {
        Set<String> result = new LinkedHashSet<>();
        String logicTableName = shardingValue.getLogicTableName();

        // 1. 获取边界值 (直接使用 LocalDateTime)
        // 获取下界，如果未设置，默认为年初
        LocalDateTime lower = shardingValue.getValueRange().hasLowerBound()
                ? shardingValue.getValueRange().lowerEndpoint()
                : LocalDateTime.of(YEAR, 1, 1, 0, 0);

        // 获取上界，如果未设置，默认为年末
        LocalDateTime upper = shardingValue.getValueRange().hasUpperBound()
                ? shardingValue.getValueRange().upperEndpoint()
                : LocalDateTime.of(YEAR, 12, 31, 23, 59);

        // 2. 年份检查
        // 如果范围完全在 2024 年之外（例如查询 2025 年），则返回空集。
        // 如果跨越 2024 年，或者边界刚好在 2024 年边缘，路由逻辑会处理。
        if (upper.getYear() < YEAR || lower.getYear() > YEAR) {
            //
            return Collections.emptyList();
        }

        // 3. 初始化：从下限月份的 1 号 00:00:00 开始，并将年份限制在 2024
        LocalDateTime temp = lower
                .withYear(YEAR) // 强制使用 2024 年，防止 lower 的年份超出范围
                .withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);

        // 4. 循环条件：计算 upper 所在月份的下一个月 1 号作为终止点
        LocalDateTime upperLimit = upper
                .plusMonths(1)
                .withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);

        // 如果 lower 超过了 upperLimit，也返回空集
        if (temp.isAfter(upperLimit)) {
            return Collections.emptyList();
        }

        // 5. 遍历范围内的所有月份
        while (temp.isBefore(upperLimit)) {
            // 确保只处理 2024 年的月份
            if (temp.getYear() == YEAR) {
                String month = temp.format(FORMATTER_MONTH);
                String targetTableName = logicTableName + "_" + YEAR + "_" + month;

                if (availableTargetNames.contains(targetTableName)) {
                    result.add(targetTableName);
                }
            }

            // 移动到下一个月
            temp = temp.plusMonths(1);
        }


        // 6. 返回结果：如果在限定年份范围内没有找到目标表，返回空集
        return result.isEmpty() ? Collections.emptyList() : result;
    }
}