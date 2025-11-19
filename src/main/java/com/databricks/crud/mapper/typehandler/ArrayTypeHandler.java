package com.databricks.crud.mapper.typehandler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * MyBatis type handler for array columns.
 * Converts between Java Lists and SQL arrays.
 */
@MappedTypes({List.class})
public class ArrayTypeHandler extends BaseTypeHandler<List<?>> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, List<?> parameter, JdbcType jdbcType)
            throws SQLException {
        if (parameter.isEmpty()) {
            ps.setArray(i, ps.getConnection().createArrayOf("VARCHAR", new Object[0]));
            return;
        }

        Object firstElement = parameter.get(0);
        String sqlType = getSqlType(firstElement);
        Array array = ps.getConnection().createArrayOf(sqlType, parameter.toArray());
        ps.setArray(i, array);
    }

    @Override
    public List<?> getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toList(rs.getArray(columnName));
    }

    @Override
    public List<?> getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toList(rs.getArray(columnIndex));
    }

    @Override
    public List<?> getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toList(cs.getArray(columnIndex));
    }

    private List<?> toList(Array array) throws SQLException {
        if (array == null) {
            return null;
        }
        Object[] objects = (Object[]) array.getArray();
        return new ArrayList<>(Arrays.asList(objects));
    }

    private String getSqlType(Object element) {
        if (element instanceof Integer) return "INTEGER";
        if (element instanceof Long) return "BIGINT";
        if (element instanceof Double) return "DOUBLE";
        if (element instanceof Float) return "FLOAT";
        if (element instanceof Boolean) return "BOOLEAN";
        return "VARCHAR";
    }
}
