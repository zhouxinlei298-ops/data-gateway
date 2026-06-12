/**
 * 角色管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';

const api = {
  page: '/admin/transform-task-instance/page',
  save: '/admin/transform-task-instance/save',
  update: '/admin/transform-task-instance/update',
  executeData: '/admin/transform-task-instance/executeData',
  delete: '/admin/transform-task-instance/delete',
  getById: '/admin/transform-task-instance/getById',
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

export function executeData(param: any) {
  return requestSecure.post<any>({ url: api.executeData, data: param });
}

export function deleteById(param: any) {
  return requestSecure.delete<any>({ url: api.delete, params: param });
}

export function getById(param: any) {
  return requestSecure.get<any>({ url: api.getById, params: param });
}
