package com.itheima.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_order")
public class Order {

    @TableId // ShardingSphere雪花算法将自动填充此ID
    private Long orderId;
    private BigDecimal price;
    private Long userId;     // 分库字段
    private String status;
    private LocalDateTime createTime; // 分表字段 (补充)
}