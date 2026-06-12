/**
 * 角色管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';

const api = {
  page: '/admin/api/page',
  save: '/admin/api/save',
  update: '/admin/api/update',
  delete: '/admin/api/delete',
  getById: '/admin/api/getById',
  getByModelCode: '/admin/api/getByModelCode',
  exportJson: '/admin/api/export',
};

export function page(pageParam: PageParam, queryParam: any) {
  return requestSecure.post<PageRecord<any>>({
    url: api.page,
    params: pageParam,
    data: queryParam,
  });
}

export function update(param: any) {
  return requestSecure.post<any>({ url: api.update, data: param });
}

export function deleteById(param: any) {
  return requestSecure.delete<any>({ url: api.delete, params: param });
}

export function getById(param: any) {
  return requestSecure.get<any>({ url: api.getById, params: param });
}

export function getByModelCode(param: any) {
  return requestSecure.get<any>({ url: api.getByModelCode, params: param });
}

export function exportJson(queryParam: any) {
  return requestSecure.post<any>({ url: api.exportJson, data: queryParam, responseType: 'blob' });
}
