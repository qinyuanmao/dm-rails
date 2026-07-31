package com.naqu.ssdm;

import org.apache.shardingsphere.infra.database.core.metadata.data.loader.DialectMetaDataLoader;
import org.apache.shardingsphere.infra.database.core.metadata.data.loader.MetaDataLoaderMaterial;
import org.apache.shardingsphere.infra.database.core.metadata.data.model.ColumnMetaData;
import org.apache.shardingsphere.infra.database.core.metadata.data.model.ConstraintMetaData;
import org.apache.shardingsphere.infra.database.core.metadata.data.model.IndexMetaData;
import org.apache.shardingsphere.infra.database.core.metadata.data.model.SchemaMetaData;
import org.apache.shardingsphere.infra.database.core.metadata.data.model.TableMetaData;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 达梦元数据加载器：达梦无 information_schema，MySQL 主干的加载器拿不到表结构，
 * 这里改查达梦（Oracle 风格）系统视图，并把表/列名转小写以匹配 MySQL 风格标识符。
 */
public final class DamengMetaDataLoader implements DialectMetaDataLoader {

    @Override
    public Collection<SchemaMetaData> load(final MetaDataLoaderMaterial material) throws SQLException {
        System.err.println("[DM-LOADER] invoked, defaultSchemaName=" + material.getDefaultSchemaName()
                + ", actualTables=" + material.getActualTableNames());
        Map<String, Set<String>> pks = new HashMap<>();
        Map<String, Collection<ColumnMetaData>> tableColumns = new LinkedHashMap<>();
        try (Connection con = material.getDataSource().getConnection()) {
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT cu.TABLE_NAME, cu.COLUMN_NAME FROM USER_CONS_COLUMNS cu "
                                 + "JOIN USER_CONSTRAINTS c ON cu.CONSTRAINT_NAME = c.CONSTRAINT_NAME "
                                 + "WHERE c.CONSTRAINT_TYPE = 'P'")) {
                while (rs.next()) {
                    pks.computeIfAbsent(lower(rs.getString(1)), k -> new HashSet<>()).add(lower(rs.getString(2)));
                }
            }
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE, NULLABLE FROM USER_TAB_COLUMNS "
                                 + "ORDER BY TABLE_NAME, COLUMN_ID")) {
                while (rs.next()) {
                    String table = lower(rs.getString(1));
                    String column = lower(rs.getString(2));
                    boolean primary = pks.getOrDefault(table, Collections.emptySet()).contains(column);
                    boolean nullable = "Y".equalsIgnoreCase(rs.getString(4));
                    tableColumns.computeIfAbsent(table, k -> new LinkedList<>()).add(new ColumnMetaData(
                            column, jdbcType(rs.getString(3)), primary, false, false, true, false, nullable));
                }
            }
        }
        Set<String> wanted = new HashSet<>();
        for (String each : material.getActualTableNames()) {
            wanted.add(lower(each));
        }
        Collection<TableMetaData> tables = new LinkedList<>();
        for (Map.Entry<String, Collection<ColumnMetaData>> entry : tableColumns.entrySet()) {
            if (!wanted.isEmpty() && !wanted.contains(entry.getKey())) {
                continue;
            }
            tables.add(new TableMetaData(entry.getKey(), entry.getValue(),
                    Collections.<IndexMetaData>emptyList(), Collections.<ConstraintMetaData>emptyList()));
        }
        System.err.println("[DM-LOADER] loaded " + tables.size() + " tables");
        return Collections.singleton(new SchemaMetaData(material.getDefaultSchemaName(), tables));
    }

    private static String lower(final String s) {
        return null == s ? null : s.toLowerCase(Locale.ROOT);
    }

    private static int jdbcType(final String dmType) {
        String t = null == dmType ? "" : dmType.toUpperCase(Locale.ROOT);
        if (t.startsWith("VARCHAR")) {
            return Types.VARCHAR;
        }
        switch (t) {
            case "BIGINT": return Types.BIGINT;
            case "INT": case "INTEGER": return Types.INTEGER;
            case "SMALLINT": return Types.SMALLINT;
            case "TINYINT": return Types.TINYINT;
            case "BIT": return Types.BIT;
            case "DECIMAL": case "NUMERIC": case "NUMBER": return Types.DECIMAL;
            case "FLOAT": return Types.FLOAT;
            case "DOUBLE": case "DOUBLE PRECISION": return Types.DOUBLE;
            case "CHAR": return Types.CHAR;
            case "TEXT": case "CLOB": case "LONGVARCHAR": return Types.LONGVARCHAR;
            case "DATE": return Types.DATE;
            case "TIME": return Types.TIME;
            case "DATETIME": case "TIMESTAMP": return Types.TIMESTAMP;
            case "BLOB": case "IMAGE": case "LONGVARBINARY": return Types.LONGVARBINARY;
            case "BINARY": return Types.BINARY;
            case "VARBINARY": return Types.VARBINARY;
            default: return Types.VARCHAR;
        }
    }

    @Override
    public String getDatabaseType() {
        return "DM";
    }
}
