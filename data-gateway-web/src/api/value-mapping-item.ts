/**
 * 值映射项 api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';

const api = {
  listByValueMappingId: '/admin/value-mapping-item/listByValueMappingId',
  getById: '/admin/value-mapping-item/getById',
  save: '/admin/value-mapping-item/save',
  update: '/admin/value-mapping-item/update',
  delete: '/admin/value-mapping-item/delete',
};

export function listByValueMappingId(param: any) {
  return requestSecure.get<any>({ url: api.listByValueMappingId, params: param });
}

export function getById(param: any) {
  return requestSecure.get<any>({ url: api.getById, params: param });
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
