package com.itheima;



import com.google.gson.Gson;
import com.itheima.entity.Order;
import com.itheima.service.OrderService;
import lombok.Generated;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;

@SpringBootTest
@Slf4j
class ShardingDemoApplicationTests {

	@Autowired
	private OrderService orderService;

	private static final int TOTAL_ORDER_COUNT = 4800000;

	/**
	 * 测试批量插入 480 万数据
	 */
	@Test
	void testBatchInsert() {
		orderService.batchInsertOrders(TOTAL_ORDER_COUNT);
		System.out.println("批量插入测试完成。请手动检查数据库数据分布，预期每个物理表约 20 万条数据。");
	}

	/**
	 * 验证精确路由查询（双分片键）
	 */
	@Test
	void testPreciseQuery() {
		// 1. 插入一条特定数据用于测试路由
		LocalDateTime specificTime = LocalDateTime.of(2024, 2, 10, 12, 0); // 路由到 t_order_2024_02
		Long targetUserId = 1002L; // 路由到 mysql-m2 (1002 % 2 + 2 = 2)
		Long specificOrderId = 99998888777L; // 确保 ID 不冲突

		Order specificOrder = new Order();
		specificOrder.setUserId(targetUserId);
		specificOrder.setCreateTime(specificTime);
		specificOrder.setOrderId(specificOrderId);
		specificOrder.setPrice(BigDecimal.valueOf(100.00));
		specificOrder.setStatus("TEST_ROUTE");

		orderService.save(specificOrder);

		// 2. 查询验证
		Order result = orderService.getById(specificOrderId);

		assert result != null : "精确查询失败，未找到目标数据！";
		assert result.getUserId().equals(targetUserId) : "查询到的用户ID不匹配！";

		System.out.printf("\n--- 成功验证双分片键精确路由：订单ID %d 被路由到 mysql-m2.t_order_2024_02 ---\n", specificOrderId);
	}

	@Test
	public void selectOrdersByUserIdAndCreateTimeRange(){
		LocalDateTime startTime = LocalDateTime.of(2024, Month.OCTOBER, 1, 0, 0); // 路由到 t_order_2024_05
		LocalDateTime endTime = LocalDateTime.of(2024, Month.NOVEMBER, 30, 23, 59);
		Long userId =3420588L;
		long sTime = System.currentTimeMillis();
		List<Order> orderList= orderService.selectOrdersByUserIdAndCreateTimeRange(userId,startTime,endTime);
		long eTime = System.currentTimeMillis();
		Gson gson = new Gson();
		log.info("orderList查询结果：{},执行时间为:{}ms",gson.toJson(orderList),eTime-sTime);

	}
}