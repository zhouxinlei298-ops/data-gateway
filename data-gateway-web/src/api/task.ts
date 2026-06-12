/**
 * 角色管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';

const api = {
  page: '/admin/transform-task/page',
  save: '/admin/transform-task/save',
  update: '/admin/transform-task/update',
  delete: '/admin/transform-task/delete',
  getById: '/admin/transform-task/getById',
  exportJson: '/admin/transform-task/export',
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

export function deleteById(param: any) {
  return requestSecure.delete<any>({ url: api.delete, params: param });
}

export function getById(param: any) {
  return requestSecure.get<any>({ url: api.getById, params: param });
}

export function exportJson(queryParam: any) {
  return requestSecure.post<any>({ url: api.exportJson, data: queryParam, responseType: 'blob' });
}
