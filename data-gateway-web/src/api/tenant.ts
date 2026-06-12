/**
 * 用户管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';

const api = {
  getByTenantId: '/admin/tenant/getByTenantId',
  list: '/admin/tenant/list',
  save: '/admin/tenant/save',
  update: '/admin/tenant/update',
  delete: '/admin/tenant/delete',
};

export function list() {
  return requestSecure.post<any>({ url: api.list, data: {} });
}

export function deleteById(param: any) {
  return requestSecure.delete<any>({ url: api.delete, params: param });
}

export function getByTenantId(param: any) {
  return requestSecure.get<any>({ url: api.getByTenantId, params: param });
}
