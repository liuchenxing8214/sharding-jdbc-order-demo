package com.itheima.controller;

import com.itheima.entity.Order;
import com.itheima.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.itheima.dto.HistoryPageRequest;
import com.itheima.dto.CursorPageResult;

@RestController
@RequestMapping("/order")
@Slf4j
public class OrderController {

    @Autowired
    private OrderService orderService;

    // 定义时间格式用于解析请求参数
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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


    /**
     * 第一次请求 (查询第一页)
     * 请求链接： http://localhost:8080/order/historyCursorPage
     *
     * 请求方法： POST
     *
     * 入参 (JSON Body)：
     *
     * JSON
     *
     * {
     *     "startTime": "2024-03-01T00:00:00",
     *     "endTime": "2024-05-31T23:59:59",
     *     "pageSize": 1000,
     *     "lastCreateTime": null,
     *     "lastOrderId": null
     * }
     * 历史数据处理接口：全库路由 + 游标分页
     * @param request 包含 startTime, endTime, pageSize, lastCreateTime, lastOrderId
     */
    @PostMapping("/historyCursorPage")
    public ResponseEntity<CursorPageResult> getHistoryOrderPage(@RequestBody HistoryPageRequest request) {
        if (request.getStartTime() == null || request.getEndTime() == null || request.getPageSize() == null) {
            return ResponseEntity.badRequest().body(null);
        }

        // 核心：全库路由查询，但使用游标避免深分页性能问题
        long startTime = System.currentTimeMillis();
        CursorPageResult result = orderService.getHistoryOrderPageByCursor(request);
        long endTime = System.currentTimeMillis();
        log.info("历史数据分页查询完成。耗时: {}ms, 游标值: {}, 游标ID: {}", endTime - startTime, result.getNextCreateTime(), result.getNextOrderId());
        return ResponseEntity.ok(result);
    }


    /**
     * http://localhost:8080/order/archiveHistory?startTime=2024-04-01 00:00:00&endTime=2024-06-01 00:00:00
     * 历史数据归档接口：将 [start, end) 范围内的数据迁移到 t_order_history
     * * @param startTimeStr 归档起始时间 (格式: yyyy-MM-dd HH:mm:ss)
     * @param endTimeStr 归档结束时间 (格式: yyyy-MM-dd HH:mm:ss)
     * @return 归档数量
     */
    @PostMapping("/archiveHistory")
    public ResponseEntity<String> archiveHistory(
            @RequestParam("startTime") String startTimeStr,
            @RequestParam("endTime") String endTimeStr) {

        try {
            LocalDateTime startTime = LocalDateTime.parse(startTimeStr, FORMATTER);
            LocalDateTime endTime = LocalDateTime.parse(endTimeStr, FORMATTER);

            if (startTime.isAfter(endTime) || startTime.isEqual(endTime)) {
                return ResponseEntity.badRequest().body("起始时间必须早于结束时间。");
            }

            // 调用服务层进行归档
            long sTime = System.currentTimeMillis();
            orderService.archiveHistoryOrders(startTime, endTime);
            long eTime = System.currentTimeMillis();
            log.info("历史数据归档完成。耗时: {}ms, 处理记录数: {}", eTime - sTime);

            return ResponseEntity.ok("历史数据归档成功！ " );

        } catch (Exception e) {
            log.error("历史数据归档失败！", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("归档处理失败: " + e.getMessage());
        }
    }
}
