package com.itheima.service;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.Order;
import com.itheima.mapper.OrderMapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService extends ServiceImpl<OrderMapper, Order> {

    @Autowired
    private OrderMapper orderMapper;

    private static final String[] STATUSES = {"NEW", "PAID", "SHIPPED", "COMPLETED"};

    // 【核心】使用 MyBatis 脚本批量插入 480 万数据
    @Transactional
    public void batchInsertOrders(int totalCount) {
        System.out.println("--- 开始批量写入 " + totalCount + " 条订单数据 ---");

        List<Order> batchList = new ArrayList<>(5000);
        LocalDateTime startTime = LocalDateTime.of(2024, 1, 1, 0, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2025, 1, 1, 0, 0, 0);

        long start = System.currentTimeMillis();

        for (long i = 1; i <= totalCount; i++) {
            Order order = new Order();

            // 1. user_id: 随机生成，确保均匀分布到 mysql-m2/m3 (user_id % 2)
            // Long 类型的 user_id 随机生成
            order.setUserId(ThreadLocalRandom.current().nextLong(1, 10000000));

            // 2. create_time: 随机生成 2024 年内的时间，确保均匀分布到 12 张表
            long seconds = ThreadLocalRandom.current().nextLong(
                    startTime.toEpochSecond(java.time.ZoneOffset.UTC),
                    endTime.toEpochSecond(java.time.ZoneOffset.UTC)
            );
            order.setCreateTime(LocalDateTime.ofEpochSecond(seconds, 0, java.time.ZoneOffset.UTC));

            // 3. price & status: 随机生成
            order.setPrice(BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble(10.0, 1000.0)).setScale(2, BigDecimal.ROUND_HALF_UP));
            order.setStatus(STATUSES[ThreadLocalRandom.current().nextInt(STATUSES.length)]);

            batchList.add(order);

            if (batchList.size() >= 5000 || i == totalCount) {
                // 每 5000 条进行一次批量插入 (调用Mapper脚本)
                orderMapper.batchInsert(batchList);
                batchList.clear();

                if (i % 100000 == 0) {
                    System.out.println("已插入 " + i + " 条数据...");
                }
            }
        }

        long end = System.currentTimeMillis();
        System.out.println("--- 批量写入完成！耗时: " + (end - start) + " ms ---");
    }

    public List<Order> selectOrdersByUserIdAndCreateTimeRange(
            Long userId,
            LocalDateTime startTime,
            LocalDateTime endTime){
        return orderMapper.selectOrdersByUserIdAndCreateTimeRange(userId, startTime, endTime);
    }
}