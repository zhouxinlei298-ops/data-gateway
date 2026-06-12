// src/utils/DataSourceManager.ts
import { ref, Ref, unref, watch } from 'vue';
import { DatasourceConfig, FieldDatasource, SelectOption } from '@/types';
import { DataSourceFactory, defaultFactory } from '@/hooks/dataSourceFactory';

export interface DataSourceOptions {
  eventType?: 'query' | 'submit';
  convert?: string;
  method?: string;
  multiple?: boolean; // 添加多选配置
}

export class DataSourceManager {
  private factory: DataSourceFactory;

  constructor(factory: DataSourceFactory = defaultFactory) {
    this.factory = factory;
  }

  // 创建静态数据源
  createStaticSource(data: SelectOption[], options: DataSourceOptions = {}): FieldDatasource {
    return this.factory.createLocalDataSource(data, {
      multiple: options.multiple,
    });
  }

  // 创建HTTP数据源（支持响应式参数和method传递）
  createHttpSource(config: DatasourceConfig | Ref<DatasourceConfig>, options: DataSourceOptions = {}): FieldDatasource {
    const resolvedConfig = unref(config);
    const { url, parameter, method: configMethod = '' } = resolvedConfig;
    const { eventType, convert, method: optionMethod, multiple } = options;

    // 确定最终使用的method：选项优先，其次是配置，最后是默认值
    const method = optionMethod || configMethod || 'post';

    return this.factory.createHttpDataSource(url, parameter, {
      eventType,
      convert: convert || '{"key":"id","label":"dataName","value":"dataValue"}',
      method,
      multiple, // 传递多选配置
    });
  }

  // 创建动态数据源（参数变化时自动更新，支持method传递）
  createReactiveSource(config: Ref<DatasourceConfig>, options: DataSourceOptions = {}): Ref<FieldDatasource> {
    const source = ref(
      this.factory.createHttpDataSource(config.value.url, config.value.parameter, {
        eventType: options.eventType,
        convert: options.convert || '{"key":"id","label":"dataName","value":"dataValue"}',
        method: options.method || config.value.method || 'post',
        multiple: options.multiple, // 传递多选配置
      }),
    );

    watch(config, (newConfig) => {
      source.value = this.factory.createHttpDataSource(newConfig.url, newConfig.parameter, {
        eventType: options.eventType,
        convert: options.convert || '{"key":"id","label":"dataName","value":"dataValue"}',
        method: options.method || newConfig.method || 'post',
        multiple: options.multiple, // 传递多选配置
      });
    });

    return source;
  }
}

// 创建全局单例
export const dataSourceManager = new DataSourceManager();
