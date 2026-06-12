/**
 * 角色管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';

const api = {
  page: '/admin/application-cache/page',
  delete: '/admin/application-cache/delKey',
  flushDb: '/admin/application-cache/flushDb',
};

export function page(pageParam: PageParam, queryParam: any) {
  return requestSecure.post<PageRecord<any>>({
    url: api.page,
    params: pageParam,
    data: queryParam,
  });
}

export function deleteById(param: any) {
  return requestSecure.delete<any>({ url: api.delete, params: param });
}

export function flushDb() {
  return requestSecure.delete<any>({ url: api.flushDb });
}
