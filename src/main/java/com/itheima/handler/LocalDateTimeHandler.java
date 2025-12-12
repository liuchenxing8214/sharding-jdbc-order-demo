package com.itheima.handler;


import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * 解决 Sharding-JDBC 4.x 不支持 getObject(..., type) 的兼容性问题。
 * 强制使用传统的 getTimestamp/setTimestamp 方法。
 */
@MappedJdbcTypes(JdbcType.TIMESTAMP)
@MappedTypes(LocalDateTime.class)
public class LocalDateTimeHandler extends BaseTypeHandler<LocalDateTime> {

    // 1. 设置参数到 PreparedStatement (Java -> SQL)
    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, LocalDateTime parameter, JdbcType jdbcType) throws SQLException {
        // 使用 setTimestamp() 代替 setXXX(..., LocalDateTime)
        ps.setTimestamp(i, Timestamp.valueOf(parameter));
    }

    // 2. 从 ResultSet 中获取结果 (SQL -> Java, 通过列名)
    @Override
    public LocalDateTime getNullableResult(ResultSet rs, String columnName) throws SQLException {
        // 强制使用 getTimestamp() 代替 getObject(..., type)
        Timestamp ts = rs.getTimestamp(columnName);
        return ts != null ? ts.toLocalDateTime() : null;
    }

    // 3. 从 ResultSet 中获取结果 (SQL -> Java, 通过列索引)
    @Override
    public LocalDateTime getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        Timestamp ts = rs.getTimestamp(columnIndex);
        return ts != null ? ts.toLocalDateTime() : null;
    }

    // 4. 从 CallableStatement 中获取结果
    @Override
    public LocalDateTime getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        Timestamp ts = cs.getTimestamp(columnIndex);
        return ts != null ? ts.toLocalDateTime() : null;
    }
}