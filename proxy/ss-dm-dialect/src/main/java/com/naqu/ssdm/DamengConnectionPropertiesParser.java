package com.naqu.ssdm;

import org.apache.shardingsphere.infra.database.core.connector.ConnectionProperties;
import org.apache.shardingsphere.infra.database.core.connector.ConnectionPropertiesParser;
import org.apache.shardingsphere.infra.database.core.connector.StandardConnectionProperties;

import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 达梦 JDBC URL 解析：jdbc:dm://host:port?schema=XXX&k=v
 * catalog/schema 取 URL 的 schema 参数（MySQL 主干解析器解析不出，导致元数据无目标库）。
 */
public final class DamengConnectionPropertiesParser implements ConnectionPropertiesParser {

    private static final Pattern URL_PATTERN =
            Pattern.compile("jdbc:dm(?:wrap)?://([^:/?]+)(?::(\\d+))?(?:[/?](.*))?", Pattern.CASE_INSENSITIVE);

    @Override
    public ConnectionProperties parse(final String url, final String username, final String catalog) {
        Matcher m = URL_PATTERN.matcher(url);
        if (!m.matches()) {
            throw new IllegalArgumentException("Unrecognized DM JDBC URL: " + url);
        }
        String host = m.group(1);
        int port = null == m.group(2) ? 5236 : Integer.parseInt(m.group(2));
        Properties query = new Properties();
        String tail = m.group(3);
        if (null != tail) {
            for (String kv : tail.split("&")) {
                int eq = kv.indexOf('=');
                if (eq > 0) {
                    query.setProperty(kv.substring(0, eq), kv.substring(eq + 1));
                }
            }
        }
        // 库名优先取 URL 的 schema 参数；否则退回连接用户名（达梦 用户=schema）
        String schema = query.getProperty("schema", null == username ? "" : username);
        return new StandardConnectionProperties(host, port, schema, schema, query, new Properties());
    }

    @Override
    public String getDatabaseType() {
        return "DM";
    }
}
