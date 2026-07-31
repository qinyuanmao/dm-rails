package com.naqu.ssdm;

import org.apache.shardingsphere.infra.database.core.metadata.database.DialectDatabaseMetaData;
import org.apache.shardingsphere.infra.database.core.metadata.database.enums.NullsOrderType;
import org.apache.shardingsphere.infra.database.core.metadata.database.enums.QuoteCharacter;

/**
 * 达梦方言元信息：标识符引用用反引号（实例已开 MySQL 兼容模式），NULL 排序行为对齐 MySQL。
 */
public final class DamengDialectDatabaseMetaData implements DialectDatabaseMetaData {

    @Override
    public QuoteCharacter getQuoteCharacter() {
        return QuoteCharacter.BACK_QUOTE;
    }

    @Override
    public NullsOrderType getDefaultNullsOrderType() {
        return NullsOrderType.FIRST;
    }

    @Override
    public String getDatabaseType() {
        return "DM";
    }
}
