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
}