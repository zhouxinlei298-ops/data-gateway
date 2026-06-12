/**
 * 数据源api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { DatasourceConfig } from '@/types';

// eslint-disable-next-line import/prefer-default-export
export function sendHttpReq(param: DatasourceConfig) {
  const jsonData = JSON.parse(param.parameter);
  if (param.method === 'get') {
    return requestSecure.get<any>({ url: param.url, params: jsonData });
  }
  if (param.method === 'delete') {
    return requestSecure.delete<any>({ url: param.url, data: jsonData });
  }
  return requestSecure.post<any>({ url: param.url, data: jsonData });
}
