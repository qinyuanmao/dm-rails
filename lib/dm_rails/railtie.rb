# frozen_string_literal: true

module DmRails
  class Railtie < ::Rails::Railtie
    initializer "dm_rails.patch_mysql2_adapter" do
      next unless DmRails.enabled?

      ActiveSupport.on_load(:active_record) do
        require "active_record/connection_adapters/mysql2_adapter"
        require_relative "introspection"
        ActiveRecord::ConnectionAdapters::Mysql2Adapter.prepend(DmRails::Introspection)
      end
    end

    rake_tasks do
      namespace :dm_rails do
        desc "输出达梦侧辅助视图的建视图 SQL（请用达梦客户端在业务 schema 下执行）"
        task :view_sql do
          puts DmRails.view_sql
        end
      end
    end
  end
end
