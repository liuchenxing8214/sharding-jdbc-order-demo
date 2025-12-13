package com.itheima.dto;

import lombok.Data;

import java.time.LocalDateTime;

// HistoryPageRequest.java (历史数据处理请求参数 DTO)
@Data
public class HistoryPageRequest {
    private Long userId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer pageSize;

    // 游标参数
    private LocalDateTime lastCreateTime;
    private Long lastOrderId;
}
