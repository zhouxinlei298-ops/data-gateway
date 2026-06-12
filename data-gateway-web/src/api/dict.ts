/**
 * 字典管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';

const api = {
  categoryList: '/admin/dict-group/list',
  deleteCategory: '/admin/dict-group/delete',
  listByDataType: '/admin/dict/listByDataType',
  deleteDict: '/admin/dict/delete',
};

export function dictCategoryList(param: any) {
  return requestSecure.post<any>({ url: api.categoryList, data: param });
}

export function deleteCategory(param: any) {
  return requestSecure.delete<any>({ url: api.deleteCategory, params: param });
}

export function listByDataType(param: any) {
  return requestSecure.get<any>({ url: api.listByDataType, params: param });
}

export function deleteDict(param: any) {
  return requestSecure.delete<any>({ url: api.deleteDict, params: param });
}
