# frozen_string_literal: true

require_relative "lib/dm_rails/version"

Gem::Specification.new do |spec|
  spec.name    = "dameng-rails"
  spec.version = DmRails::VERSION
  spec.authors = ["qinyuanmao"]
  spec.email   = ["wandering.garfield@outlook.com"]

  spec.summary     = "Run Ruby on Rails on DM (Dameng / 达梦) database via a MySQL-protocol proxy"
  spec.description = "DM8 has no Ruby driver or ActiveRecord adapter. dm-rails keeps the stock " \
                     "mysql2 adapter and routes it through ShardingSphere-Proxy to DM8, patching " \
                     "ActiveRecord schema introspection (SHOW FULL FIELDS / information_schema) " \
                     "with a DM-side helper view. Battle-tested on a production Rails 7.1 system."
  spec.homepage    = "https://github.com/qinyuanmao/dm-rails"
  spec.license     = "MIT"

  spec.metadata["homepage_uri"]    = spec.homepage
  spec.metadata["source_code_uri"] = spec.homepage

  spec.required_ruby_version = ">= 2.7"

  spec.files = Dir["lib/**/*.rb", "sql/**/*.sql", "README.md", "LICENSE"]
  spec.require_paths = ["lib"]

  spec.add_dependency "activerecord", ">= 6.1"
  spec.add_dependency "mysql2", ">= 0.5"
end
