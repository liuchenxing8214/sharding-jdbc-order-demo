package com.itheima.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itheima.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    /**
     * 高效批量插入方法 (通过 XML 实现)
     * @param list 订单列表
     */
    void batchInsert(@Param("list") List<Order> list);

    /**
     * 【新增】：按用户ID和时间范围查询订单
     * @param userId 分库键
     * @param startTime 分表键的起始时间
     * @param endTime 分表键的结束时间
     * @return 订单列表
     */
    public List<Order> selectOrdersByUserIdAndCreateTimeRange(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    /**
     * 历史数据游标分页查询：只有日期范围，无 user_id
     * @param startTime 历史数据处理的起始时间 (用于 ShardingSphere 分表路由)
     * @param endTime 历史数据处理的结束时间 (用于 ShardingSphere 分表路由)
     * @param lastCreateTime 上次查询的最小 createTime (游标)
     * @param lastOrderId 上次查询的最小 orderId (游标)
     * @param limit 每页数量
     * @return
     */
    List<Order> selectHistoryCursorPage(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("lastCreateTime") LocalDateTime lastCreateTime,
            @Param("lastOrderId") Long lastOrderId,
            @Param("limit") Integer limit
    );

    /**
     * 批量插入数据到历史表 (t_order_history)
     * 注意：目标表 t_order_history 在 ShardingSphere 中无需配置分片规则。
     */
    void batchInsertHistory(@Param("orders") List<Order> orders);
}