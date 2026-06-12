/**
 * 角色管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';

const api = {
  page: '/admin/api-request-field/page',
  list: '/admin/api-request-field/list',
  save: '/admin/api-request-field/save',
  update: '/admin/api-request-field/update',
  getById: '/admin/api-request-field/getById',
  delete: '/admin/api-request-field/delete',
};

export function page(pageParam: PageParam, queryParam: any) {
  return requestSecure.post<PageRecord<any>>({
    url: api.page,
    params: pageParam,
    data: queryParam,
  });
}

export function list(param: any) {
  return requestSecure.post<any>({ url: api.list, data: param });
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
