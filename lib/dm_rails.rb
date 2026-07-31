# frozen_string_literal: true

require_relative "dm_rails/version"

# dm-rails —— 让 Rails 经 MySQL 协议代理（ShardingSphere-Proxy）运行在达梦 DM8 上。
#
# 启用条件（满足其一）：
#   ENV["DM_RAILS_ENABLED"] = "1"   （或兼容旧开关 ENV["DM_PROXY"] = "1"）
#
# 可配置项（环境变量）：
#   DM_RAILS_VIEW —— 达梦侧列结构视图名，默认 dm_rails_columns（见 sql/dm_rails_columns.sql）
module DmRails
  class << self
    def enabled?
      ENV["DM_RAILS_ENABLED"] == "1" || ENV["DM_PROXY"] == "1"
    end

    def view_name
      ENV.fetch("DM_RAILS_VIEW", "dm_rails_columns")
    end

    # 达梦侧辅助视图的建视图 SQL（用达梦客户端在业务 schema 下执行，勿经代理执行）
    def view_sql
      File.read(File.expand_path("../sql/dm_rails_columns.sql", __dir__))
          .gsub("dm_rails_columns", view_name)
    end
  end
end

require_relative "dm_rails/railtie" if defined?(Rails::Railtie)
