package com.itheima.controller;

import com.itheima.entity.Order;
import com.itheima.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/order")
@Slf4j
public class OrderController {

    @Autowired
    private OrderService orderService;

    /**
     * API 1: 触发 480 万数据的多线程批量插入
     * 访问地址: GET http://localhost:8080/order/batchInsert
     */
    @GetMapping("/batchInsert")
    public ResponseEntity<String> batchInsertOrders() throws InterruptedException {
        // 由于批量插入耗时较长，这里采用同步调用，实际生产环境应使用异步任务。
        orderService.batchInsertOrders(7500000);
        return ResponseEntity.ok("480万订单数据多线程批量插入任务已完成。请查看控制台日志确认耗时和结果分布。");
    }

    /**
     * API 2: 执行分片范围查询并返回性能信息
     * 访问地址: GET http://localhost:8080/order/query?userId=1000000&start=2024-03-01T00:00:00&end=2024-05-31T23:59:59
     */
    @GetMapping("/query")
    public ResponseEntity<Map<String, Object>> queryOrders(
            @RequestParam Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {

        long startTime = System.currentTimeMillis();

        // 核心调用分片查询方法
        List<Order> orderList = orderService.selectOrdersByUserIdAndCreateTimeRange(userId, start, end);

        long endTime = System.currentTimeMillis();
        long elapsedTime = endTime - startTime;

        // 构造返回数据
        Map<String, Object> result = new HashMap<>();
        result.put("queryUserId", userId);
        result.put("queryRange", start.toString() + " to " + end.toString());
        result.put("resultCount", orderList.size());
        result.put("elapsedTimeMs", elapsedTime);
        // 为了避免返回巨大的JSON，这里只返回前10条数据进行展示
        result.put("sampleOrders", orderList.size() > 10 ? orderList.subList(0, 10) : orderList);

        log.info("查询完成。耗时: {}ms, 结果数: {}", elapsedTime, orderList.size());

        return ResponseEntity.ok(result);
    }
}
