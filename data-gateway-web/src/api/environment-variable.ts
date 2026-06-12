/**
 * 角色管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';

const api = {
  page: '/admin/environment-variable/page',
  save: '/admin/environment-variable/save',
  update: '/admin/environment-variable/update',
  getById: '/admin/environment-variable/getById',
  delete: '/admin/environment-variable/delete',
};

export function page(pageParam: PageParam, queryParam: any) {
  return requestSecure.post<PageRecord<any>>({
    url: api.page,
    params: pageParam,
    data: queryParam,
  });
}

export function save(param: any) {
  return requestSecure.post<any>({ url: api.save, data: param });
}

export function update(param: any) {
  return requestSecure.post<any>({ url: api.update, data: param });
}

export function getById(param: any) {
  return requestSecure.get<any>({ url: api.getById, params: param });
}

export function deleteById(param: any) {
  return requestSecure.delete<any>({ url: api.delete, params: param });
}
