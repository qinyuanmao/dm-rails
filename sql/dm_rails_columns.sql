-- dm-rails 辅助视图：为 ActiveRecord 提供 MySQL 风格的列结构信息
-- 主键用预聚合 LEFT JOIN，勿改回相关子查询（后者在达梦上可慢 3 个数量级）
-- 在达梦业务 schema 下用达梦客户端执行（勿经代理执行）；视图名可通过 DM_RAILS_VIEW 环境变量对应调整
CREATE OR REPLACE VIEW dm_rails_columns AS
SELECT LOWER(c.TABLE_NAME) AS tbl,
       LOWER(c.COLUMN_NAME) AS fld,
       CASE
         WHEN c.DATA_TYPE = 'BIGINT' THEN 'bigint(20)'
         WHEN c.DATA_TYPE IN ('INT','INTEGER') THEN 'int(11)'
         WHEN c.DATA_TYPE = 'SMALLINT' THEN 'smallint(6)'
         WHEN c.DATA_TYPE = 'TINYINT' THEN 'tinyint(4)'
         WHEN c.DATA_TYPE = 'BIT' THEN 'tinyint(1)'
         WHEN c.DATA_TYPE LIKE 'VARCHAR%' THEN CONCAT('varchar(', CAST(c.DATA_LENGTH AS VARCHAR(10)), ')')
         WHEN c.DATA_TYPE LIKE 'CHAR%' THEN CONCAT('char(', CAST(c.DATA_LENGTH AS VARCHAR(10)), ')')
         WHEN c.DATA_TYPE IN ('TEXT','CLOB','LONGVARCHAR') THEN 'text'
         WHEN c.DATA_TYPE IN ('DATETIME','TIMESTAMP') THEN 'datetime'
         WHEN c.DATA_TYPE = 'DATE' THEN 'date'
         WHEN c.DATA_TYPE = 'TIME' THEN 'time'
         WHEN c.DATA_TYPE IN ('DEC','DECIMAL','NUMERIC','NUMBER') THEN CONCAT('decimal(', CAST(NVL(c.DATA_PRECISION,10) AS VARCHAR(10)), ',', CAST(NVL(c.DATA_SCALE,0) AS VARCHAR(10)), ')')
         WHEN c.DATA_TYPE = 'DOUBLE' THEN 'double'
         WHEN c.DATA_TYPE = 'FLOAT' THEN 'float'
         WHEN c.DATA_TYPE IN ('BLOB','IMAGE','LONGVARBINARY','VARBINARY','BINARY') THEN 'blob'
         ELSE 'varchar(255)'
       END AS ctype,
       CASE c.NULLABLE WHEN 'Y' THEN 'YES' ELSE 'NO' END AS is_null,
       CASE WHEN pk.COLUMN_NAME IS NOT NULL THEN 'PRI' ELSE '' END AS key_kind,
       c.DATA_DEFAULT AS def_val,
       CASE WHEN LOWER(c.COLUMN_NAME) = 'id' THEN 'auto_increment' ELSE '' END AS extra_str,
       c.COLUMN_ID AS col_order
FROM USER_TAB_COLUMNS c
LEFT JOIN (SELECT DISTINCT cu.TABLE_NAME, cu.COLUMN_NAME
           FROM USER_CONS_COLUMNS cu
           JOIN USER_CONSTRAINTS uc ON cu.CONSTRAINT_NAME = uc.CONSTRAINT_NAME
           WHERE uc.CONSTRAINT_TYPE = 'P') pk
  ON pk.TABLE_NAME = c.TABLE_NAME AND pk.COLUMN_NAME = c.COLUMN_NAME;
