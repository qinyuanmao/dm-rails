package com.naqu.ssdm;

import org.apache.shardingsphere.infra.database.core.type.DatabaseType;
import org.apache.shardingsphere.infra.spi.type.typed.TypedSPILoader;

import java.util.Collection;
import java.util.Arrays;
import java.util.Optional;

/**
 * 达梦 DatabaseType SPI：让 ShardingSphere 认识 jdbc:dm: 前缀。
 * trunk 指向 MySQL —— 达梦实例已开 COMPATIBLE_MODE=4（MySQL 兼容模式），
 * 且大小写不敏感初始化，MySQL 方言 SQL 可近似直通。
 */
public final class DamengDatabaseType implements DatabaseType {

    @Override
    public Collection<String> getJdbcUrlPrefixes() {
        return Arrays.asList("jdbc:dm:", "jdbc:dmwrap:");
    }

    @Override
    public Optional<DatabaseType> getTrunkDatabaseType() {
        return Optional.of(TypedSPILoader.getService(DatabaseType.class, "MySQL"));
    }

    @Override
    public String getType() {
        return "DM";
    }
}
