package com.naqu.ssdm;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * 达梦 JDBC 包装驱动（jdbc:dmwrap: 前缀）：透传给真实达梦驱动，
 * 仅把结果集元数据中的 CLOB/NCLOB/BLOB 类型码改写为 LONGVARCHAR/LONGVARBINARY——
 * ShardingSphere 的 MySQL 协议编码器不认识 JDBC 2005/2011 类型码（"Can not find JDBC type"）。
 */
public final class DmWrapDriver implements Driver {

    static {
        try {
            DriverManager.registerDriver(new DmWrapDriver());
        } catch (SQLException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @Override
    public Connection connect(final String url, final Properties info) throws SQLException {
        if (!acceptsURL(url)) {
            return null;
        }
        Connection real = DriverManager.getConnection(url.replaceFirst("jdbc:dmwrap:", "jdbc:dm:"), info);
        return (Connection) Wrap.of(real, Connection.class);
    }

    @Override
    public boolean acceptsURL(final String url) {
        return null != url && url.startsWith("jdbc:dmwrap:");
    }

    @Override
    public DriverPropertyInfo[] getPropertyInfo(final String url, final Properties info) {
        return new DriverPropertyInfo[0];
    }

    @Override
    public int getMajorVersion() {
        return 1;
    }

    @Override
    public int getMinorVersion() {
        return 0;
    }

    @Override
    public boolean jdbcCompliant() {
        return true;
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException();
    }

    /** 通用包装：把返回的 Statement/ResultSet/元数据继续包装下去。 */
    private static final class Wrap implements InvocationHandler {

        private final Object target;

        private Wrap(final Object target) {
            this.target = target;
        }

        static Object of(final Object target, final Class<?> iface) {
            return Proxy.newProxyInstance(DmWrapDriver.class.getClassLoader(), new Class<?>[]{iface}, new Wrap(target));
        }

        @Override
        public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
            Object result;
            try {
                result = method.invoke(target, args);
            } catch (final InvocationTargetException e) {
                throw e.getCause();
            }
            if (null == result) {
                return null;
            }
            // getObject 返回的 Clob/Blob 对象转为内容（SS 按 LONGVARCHAR/LONGVARBINARY 处理，期望 String/byte[]）
            if ("getObject".equals(method.getName())) {
                if (result instanceof java.sql.Clob) {
                    java.sql.Clob clob = (java.sql.Clob) result;
                    return clob.getSubString(1, (int) clob.length());
                }
                if (result instanceof java.sql.Blob) {
                    java.sql.Blob blob = (java.sql.Blob) result;
                    return blob.getBytes(1, (int) blob.length());
                }
            }
            Class<?> rt = method.getReturnType();
            if (ResultSetMetaData.class == rt) {
                return Proxy.newProxyInstance(DmWrapDriver.class.getClassLoader(),
                        new Class<?>[]{ResultSetMetaData.class}, new MetaFix((ResultSetMetaData) result));
            }
            if (ResultSet.class == rt) {
                return of(result, ResultSet.class);
            }
            if (CallableStatement.class == rt) {
                return of(result, CallableStatement.class);
            }
            if (PreparedStatement.class == rt) {
                return of(result, PreparedStatement.class);
            }
            if (Statement.class == rt) {
                return of(result, Statement.class);
            }
            return result;
        }
    }

    /** 列类型码改写。 */
    private static final class MetaFix implements InvocationHandler {

        private final ResultSetMetaData target;

        private MetaFix(final ResultSetMetaData target) {
            this.target = target;
        }

        @Override
        public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
            Object result;
            try {
                result = method.invoke(target, args);
            } catch (final InvocationTargetException e) {
                throw e.getCause();
            }
            if ("getColumnType".equals(method.getName())) {
                int t = (Integer) result;
                if (Types.CLOB == t || Types.NCLOB == t) {
                    return Types.LONGVARCHAR;
                }
                if (Types.BLOB == t) {
                    return Types.LONGVARBINARY;
                }
                return t;
            }
            if ("getColumnTypeName".equals(method.getName()) && "CLOB".equalsIgnoreCase(String.valueOf(result))) {
                return "TEXT";
            }
            // 达梦返回大写列标签，MySQL 客户端（如 ActiveRecord）按小写属性匹配
            if (("getColumnLabel".equals(method.getName()) || "getColumnName".equals(method.getName()))
                    && result instanceof String) {
                return ((String) result).toLowerCase(java.util.Locale.ROOT);
            }
            return result;
        }
    }
}
