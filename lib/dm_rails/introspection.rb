# frozen_string_literal: true

module DmRails
  # ActiveRecord（mysql2 适配器）自省补丁。
  #
  # 背景：mysql2 适配器的表结构自省依赖 SHOW FULL FIELDS / SHOW KEYS /
  # SHOW CREATE TABLE / information_schema，这些经代理透传到达梦（MySQL 兼容模式）
  # 均不支持。列信息改由达梦侧辅助视图（sql/dm_rails_columns.sql）提供，
  # 表清单用代理可自答的 SHOW TABLES。
  module Introspection
    def column_definitions(table_name)
      tbl = table_name.to_s.downcase
      json_cols = DmRails.json_columns.fetch(tbl, [])
      sql = "SELECT fld, ctype, is_null, key_kind, def_val, extra_str FROM #{DmRails.view_name} " \
            "WHERE tbl = #{quote(tbl)} ORDER BY col_order"
      execute(sql, "SCHEMA").to_a.map do |row|
        vals = row.is_a?(Hash) ? row.values : row
        ctype = json_cols.include?(vals[0]) ? "json" : vals[1]
        { Field: vals[0], Type: ctype, Collation: "", Null: vals[2],
          Key: vals[3].to_s, Default: dm_rails_normalize_default(vals[4]), Extra: vals[5].to_s,
          Privileges: "", Comment: "" }
      end
    end

    def primary_keys(table_name)
      sql = "SELECT fld FROM #{DmRails.view_name} WHERE tbl = #{quote(table_name.to_s.downcase)} " \
            "AND key_kind = 'PRI' ORDER BY col_order"
      execute(sql, "SCHEMA").to_a.map { |row| (row.is_a?(Hash) ? row.values : row)[0] }
    end

    def data_sources
      execute("SHOW TABLES", "SCHEMA").to_a.map { |row| (row.is_a?(Hash) ? row.values : row)[0] }
    end

    def tables
      data_sources
    end

    def views
      []
    end

    def data_source_exists?(name)
      data_sources.include?(name.to_s.downcase)
    end

    def table_exists?(name)
      data_source_exists?(name)
    end

    def view_exists?(_name)
      false
    end

    # 索引/表选项仅用于 schema dump 与迁移生成，运行时不依赖；达梦链路无对应查询通道
    def indexes(_table_name)
      []
    end

    def table_options(_table_name)
      {}
    end

    def table_comment(_table_name)
      nil
    end

    # 达梦链路无法执行 SHOW CREATE TABLE（AR 解析生成列/默认值类型的兜底路径）
    def create_table_info(_table_name)
      ""
    end

    def default_type(_table_name, _field_name)
      nil
    end

    private

    # 达梦 DATA_DEFAULT 是原样表达式：字符串默认值带引号、可能带空白；
    # 转成 MySQL SHOW FULL FIELDS 风格
    def dm_rails_normalize_default(raw)
      return nil if raw.nil?

      v = raw.to_s.strip
      return nil if v.empty? || v.casecmp("NULL").zero?
      return "CURRENT_TIMESTAMP" if v =~ /\ACURRENT_TIMESTAMP(\(\))?\z/i || v =~ /\ANOW\(\)\z/i

      v = Regexp.last_match(1) if v =~ /\A'(.*)'\z/m
      v
    end
  end
end
