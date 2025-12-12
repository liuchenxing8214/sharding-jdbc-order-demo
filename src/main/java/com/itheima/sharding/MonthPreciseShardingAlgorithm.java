package com.itheima.sharding;


import org.apache.shardingsphere.api.sharding.standard.PreciseShardingAlgorithm;
import org.apache.shardingsphere.api.sharding.standard.PreciseShardingValue;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;

/**
 * 自定义精确分表算法：基于 java.time.LocalDateTime，按月份分表 (t_order_2024_MM)
 */
public class MonthPreciseShardingAlgorithm implements PreciseShardingAlgorithm<LocalDateTime> {

    // 使用线程安全的 DateTimeFormatter，格式化为月份 MM
    private static final DateTimeFormatter FORMATTER_MONTH = DateTimeFormatter.ofPattern("MM");
    private static final int YEAR = 2024; // 假设您的表都是 2024 年的数据

    @Override
    public String doSharding(Collection<String> availableTargetNames, PreciseShardingValue<LocalDateTime> shardingValue) {

        // 1. 获取 LocalDateTime 值
        LocalDateTime createTime = shardingValue.getValue();

        // 2. 格式化月份
        String month = createTime.format(FORMATTER_MONTH); // "01".."12"

        // 3. 构建完整的预期表名： t_order_2024_MM
        String logicTableName = shardingValue.getLogicTableName();
        String expectedTableName = logicTableName + "_" + YEAR + "_" + month;

        // 4. 路由匹配
        if (availableTargetNames.contains(expectedTableName)) {
            //
            return expectedTableName;
        }

        // 5. 路由失败处理：提供更详细的错误信息
        throw new UnsupportedOperationException(
                String.format("Table routing error for precise value. Target: %s, Sharding Value: %s, Available: %s",
                        expectedTableName, shardingValue.getValue(), availableTargetNames)
        );
    }
}