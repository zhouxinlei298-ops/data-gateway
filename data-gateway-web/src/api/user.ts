/**
 * 角色管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';
import { BasicInfoModel } from '@/api/user-center';

const api = {
  page: '/admin/user/page',
  save: '/admin/user/save',
  update: '/admin/user/update',
  resetPassword: '/admin/user/resetPassword',
  getById: '/admin/user/getById',
  delete: '/admin/user/delete',
  deletePhysical: '/admin/user/deletePhysical',
  updateUserBasicInfo: '/admin/user/basic-info/update',
};

export function page(pageParam: PageParam, queryParam: any) {
  return requestSecure.post<PageRecord<any>>({
    url: api.page,
    params: pageParam,
    data: queryParam,
  });
}

export function updateUserBasicInfo(param: BasicInfoModel) {
  return requestSecure.post<any>({
    url: api.updateUserBasicInfo,
    data: param,
  });
}

export function save(param: any) {
  return requestSecure.post<any>({ url: api.save, data: param });
}

export function update(param: any) {
  return requestSecure.post<any>({ url: api.update, data: param });
}

export function resetPassword(param: any) {
  return requestSecure.post<any>({ url: api.resetPassword, data: param });
}

export function getById(param: any) {
  return requestSecure.get<any>({ url: api.getById, params: param });
}

export function deleteById(param: any) {
  return requestSecure.delete<any>({ url: api.delete, params: param });
}

export function deletePhysical(param: any) {
  return requestSecure.delete<any>({ url: api.deletePhysical, params: param });
}
