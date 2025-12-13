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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService extends ServiceImpl<OrderMapper, Order> {

    @Autowired
    private OrderMapper orderMapper;



    // ---------------------- 配置常量 ----------------------
    private static final int TOTAL_ORDERS = 7500000; // 总订单数：750万
    private static final int THREAD_COUNT = 8;      // 线程数
    private static final int BATCH_SIZE = 5000;     // 每个批次插入的记录数
    private static final int ORDERS_PER_THREAD = TOTAL_ORDERS / THREAD_COUNT; // 每个线程需要处理的订单数

    // 基础用户ID范围，确保 user_id 均匀分布在奇偶，从而均匀分库
    private static final long MIN_USER_ID = 10000;
    private static final long MAX_USER_ID = 20000;
    // 【核心】使用 MyBatis 脚本批量插入 480 万数据
    @Transactional
    public void batchInsertOrders(int totalCount) throws InterruptedException {
        System.out.println("--- 开始批量写入 " + totalCount + " 条订单数据 ---");

        long start = System.currentTimeMillis();
        System.out.println("--- 开始多线程批量插入 750 万数据 ---");

        ExecutorService executorService = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch latch = new CountDownLatch(THREAD_COUNT);

        for (int i = 0; i < THREAD_COUNT; i++) {
            int threadIndex = i;
            executorService.execute(() -> {
                try {
                    // 每个线程处理指定数量的订单
                    insertDataForThread(threadIndex, ORDERS_PER_THREAD);
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(); // 等待所有线程完成
        executorService.shutdown();

        long end = System.currentTimeMillis();
        System.out.printf("--- 750 万订单数据插入完成！耗时: %.2f 秒 ---\n", (end - start) / 1000.0);


    }

    /**
     * 单个线程的插入逻辑
     */
    private void insertDataForThread(int threadIndex, int totalCount) {
        List<Order> batchList = new ArrayList<>(BATCH_SIZE);

        // 均匀分配数据到 12 个月份
        LocalDateTime startTime = LocalDateTime.of(2024, 1, 1, 0, 0, 0);

        for (int i = 0; i < totalCount; i++) {
            long currentOrderIndex = (long) threadIndex * totalCount + i;

            // 确保 user_id 均匀分布在奇偶，以实现分库均匀
            long userId = MIN_USER_ID + (currentOrderIndex % (MAX_USER_ID - MIN_USER_ID + 1));

            // 确保 create_time 均匀分布在 12 个月
            int monthOffset = i % 12; // 0 到 11
            LocalDateTime createTime = startTime.plusMonths(monthOffset).plusDays(i % 28);

            Order order = new Order();
            // order.setOrderId(null); // 交给 ShardingSphere 雪花算法生成
            order.setUserId(userId);
            order.setPrice(new BigDecimal(100 + i % 1000));
            order.setStatus("SUCCESS");
            order.setCreateTime(createTime);

            batchList.add(order);

            if (batchList.size() >= BATCH_SIZE) {
                // Mybatis Plus 批量插入
                orderMapper.batchInsert(batchList);
                batchList.clear();
            }
        }

        // 插入剩余的不足一个批次的数据
        if (!batchList.isEmpty()) {
            orderMapper.batchInsert(batchList);
        }
        System.out.printf("线程 %d 完成插入 %d 条数据。\n", threadIndex, totalCount);
    }

    public List<Order> selectOrdersByUserIdAndCreateTimeRange(
            Long userId,
            LocalDateTime startTime,
            LocalDateTime endTime){
        return orderMapper.selectOrdersByUserIdAndCreateTimeRange(userId, startTime, endTime);
    }
}