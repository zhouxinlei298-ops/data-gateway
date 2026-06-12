import { Ref, ref, watch, unref, isRef } from 'vue';
import { DatasourceConfig, FieldDatasource, SelectOption } from '@/types';

// 基础配置
export const BASE_CONFIG: Omit<FieldDatasource, 'config'> = {
  eventType: undefined,
  type: 'http',
  data: [],
  multiple: false, // 添加默认值
  convert: '{"key":"id","label":"dataName","value":"dataValue"}',
  props: JSON.parse('{}'),
};

// 明确指定method为必需属性（但允许在创建时覆盖）
export const HTTP_CONFIG: Pick<DatasourceConfig, 'method'> & Partial<Omit<DatasourceConfig, 'method'>> = {
  method: 'post', // 明确method是必需的
};

export class DataSourceFactory {
  private baseConfig: Omit<FieldDatasource, 'config'>;

  private httpConfig: Pick<DatasourceConfig, 'method'> & Partial<Omit<DatasourceConfig, 'method'>>;

  constructor(
    baseConfig: Omit<FieldDatasource, 'config'> = BASE_CONFIG,
    httpConfig: Pick<DatasourceConfig, 'method'> & Partial<Omit<DatasourceConfig, 'method'>> = HTTP_CONFIG,
  ) {
    this.baseConfig = baseConfig;
    this.httpConfig = httpConfig;
  }

  // 创建HTTP类型的数据源，支持显式传递method和multiple
  createHttpDataSource(
    url: string,
    parameter: any,
    options: Partial<Omit<FieldDatasource, 'config'>> & { method?: string; multiple?: boolean } = {},
  ): FieldDatasource {
    return {
      ...this.baseConfig,
      ...options,
      type: 'http',
      config: {
        ...this.httpConfig,
        // 优先使用传入的method，否则使用默认值
        method: options.method || this.httpConfig.method || 'post',
        url,
        parameter: typeof parameter === 'string' ? parameter : JSON.stringify(parameter),
      },
    };
  }

  // 创建本地类型的数据源，支持传递multiple
  createLocalDataSource(data: SelectOption[], options: Partial<Omit<FieldDatasource, 'config'>> = {}): FieldDatasource {
    return {
      ...this.baseConfig,
      ...options,
      type: 'local',
      data,
      config: {
        url: '',
        parameter: null,
        method: 'get', // 确保method存在
      },
    };
  }
}

// 创建单例工厂
export const defaultFactory = new DataSourceFactory();

// Vue组合式函数：创建响应式数据源，支持传递method和multiple
export function useDataSource(factory: DataSourceFactory = defaultFactory) {
  const createHttpSource = (
    url: string,
    parameter: Ref<any> | any,
    options: Partial<Omit<FieldDatasource, 'config'>> & { method?: string; multiple?: boolean } = {},
  ) => {
    const source = ref<FieldDatasource>(factory.createHttpDataSource(url, unref(parameter), options));

    // 如果参数是响应式的，监听变化并更新数据源
    if (isRef(parameter)) {
      watch(parameter, (newParam) => {
        source.value = factory.createHttpDataSource(url, typeof newParam === 'string' ? newParam : JSON.stringify(newParam), options);
      });
    }

    return source;
  };

  return {
    createHttpSource,
  };
}
