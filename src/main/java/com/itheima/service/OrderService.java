package com.itheima.service;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.Order;
import com.itheima.mapper.OrderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class OrderService extends ServiceImpl<OrderMapper, Order> {

    @Autowired
    private OrderMapper orderMapper;


    // 用于生成全局唯一的、连续的 User ID
    private final AtomicLong globalUserId = new AtomicLong(1000000);

    // 【核心】使用 MyBatis 脚本批量插入 480 万数据
    @Transactional
    public void batchInsertOrders() throws InterruptedException {
        final int TOTAL_RECORDS = 4800000;
        final int THREAD_COUNT = 8;
        final int BATCH_SIZE = 5000;
        final int RECORDS_PER_THREAD = TOTAL_RECORDS / THREAD_COUNT;

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        long startTime = System.currentTimeMillis();

        System.out.println("--- 开始多线程批量插入 480 万订单数据 ---");

        for (int t = 0; t < THREAD_COUNT; t++) {
            executor.execute(() -> {
                List<Order> batchList = new ArrayList<>(BATCH_SIZE);
                for (int i = 0; i < RECORDS_PER_THREAD; i++) {
                    Order order = createOrder(i);
                    batchList.add(order);

                    if (batchList.size() >= BATCH_SIZE) {
                        batchInsert(batchList);
                        batchList.clear();
                    }
                }
                // 提交剩余数据
                if (!batchList.isEmpty()) {
                    batchInsert(batchList);
                }
                System.out.printf("[Thread-%d] 完成 %d 条记录插入。\n", Thread.currentThread().getId(), RECORDS_PER_THREAD);
            });
        }

        executor.shutdown();
        executor.awaitTermination(2, TimeUnit.HOURS);

        long endTime = System.currentTimeMillis();
        System.out.printf("--- 插入完成！总耗时: %.2f 秒 ---\n", (endTime - startTime) / 1000.0);
    }

    /**
     * 构建订单对象，确保数据均匀分布
     */
    private Order createOrder(int index) {
        Order order = new Order();

        // 1. 分库字段 (userId)：保证连续递增，实现 % 2 均匀分布
        long userId = globalUserId.getAndIncrement();
        order.setUserId(userId);

        // 2. 分表字段 (createTime)：保证 480w 数据均匀落入 12 个月 (40w 条/月)
        int month = (index % 12) + 1; // 1-12 月份循环
        // 确保时间落在月份内，方便自定义分表算法识别
        order.setCreateTime(LocalDateTime.of(2024, month, 15, 12, 0, 0));

        // 其他字段
        order.setPrice(new BigDecimal(100 + (index % 50)));
        order.setStatus("PAID");

        return order;
    }

    /**
     * 执行批量插入
     */
    private void batchInsert(List<Order> list) {
        try {
            // 在 JDBC URL 配置 rewriteBatchedStatements=true 的前提下，
            // ShardingSphere 和 MyBatis-Plus 会将这里的循环 insert 优化为单次 JDBC 批量提交。
            orderMapper.batchInsert(list);
        } catch (Exception e) {
            System.err.printf("批量插入失败 (%d 条): %s\n", list.size(), e.getMessage());
        }
    }

    public List<Order> selectOrdersByUserIdAndCreateTimeRange(
            Long userId,
            LocalDateTime startTime,
            LocalDateTime endTime){
        return orderMapper.selectOrdersByUserIdAndCreateTimeRange(userId, startTime, endTime);
    }
}