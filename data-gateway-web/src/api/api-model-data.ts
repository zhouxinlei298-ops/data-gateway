/**
 * 角色管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';

const api = {
  page: '/admin/api-model-data/page',
  getById: '/admin/api-model-data/getById',
  delete: '/admin/api-model-data/delete',
};

export function page(pageParam: PageParam, queryParam: any) {
  return requestSecure.post<PageRecord<any>>({
    url: api.page,
    params: pageParam,
    data: queryParam,
  });
}

export function getById(param: any) {
  return requestSecure.get<any>({ url: api.getById, params: param });
}

export function deleteById(param: any) {
  return requestSecure.delete<any>({ url: api.delete, params: param });
}
