package com.itheima.dto;


import com.itheima.entity.Order;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 游标分页查询结果对象 (Cursor-based Pagination Result)
 *
 * 包含当前页数据和下一页的游标信息。
 */
@Data
public class CursorPageResult {

    /**
     * 当前页面查询到的订单列表
     */
    private List<Order> list;

    /**
     * 当前页请求的页面大小
     */
    private int pageSize;

    /**
     * 是否存在下一页数据
     */
    private boolean hasNext;

    // --- 双重游标 (用于下一页请求的入参) ---

    /**
     * 下一页的游标：上一次查询结果中最小的 createTime
     * (对应 SQL 中的 WHERE create_time < #{lastCreateTime})
     */
    private LocalDateTime nextCreateTime;

    /**
     * 下一页的游标：上一次查询结果中最小的 orderId
     * (对应 SQL 中的 WHERE ... AND order_id < #{lastOrderId})
     */
    private Long nextOrderId;
}