/**
 * 用户管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { PageParam, PageRecord } from '@/types/global';

const api = {
  page: '/admin/application/page',
  list: '/admin/application/list',
  save: '/admin/application/save',
  update: '/admin/application/update',
  delete: '/admin/application/delete',
  getByAppId: '/admin/application/getByAppId',
  exportJson: '/admin/application/export',
  getCryptoByAppId: '/admin/application-crypto/getByAppId',
  saveCrypto: '/admin/application-crypto/save',
  updateCryptoById: '/admin/application-crypto/update',
  getSignatureByAppId: '/admin/application-signature/getByAppId',
  saveSignature: '/admin/application-signature/save',
  updateSignatureById: '/admin/application-signature/update',
};

export function page(pageParam: PageParam, queryParam: any) {
  return requestSecure.post<PageRecord<any>>({
    url: api.page,
    params: pageParam,
    data: queryParam,
  });
}

export function applicationList(param: any) {
  return requestSecure.post<any>({ url: api.list, data: param });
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

export function getByAppId(param: any) {
  return requestSecure.get<any>({ url: api.getByAppId, params: param });
}

export function getCryptoByAppId(param: any) {
  return requestSecure.get<any>({ url: api.getCryptoByAppId, params: param });
}

export function saveCrypto(param: any) {
  return requestSecure.post<any>({ url: api.saveCrypto, data: param });
}

export function updateCryptoById(param: any) {
  return requestSecure.post<any>({ url: api.updateCryptoById, data: param });
}

export function getSignatureByAppId(param: any) {
  return requestSecure.get<any>({ url: api.getSignatureByAppId, params: param });
}

export function saveSignature(param: any) {
  return requestSecure.post<any>({ url: api.saveSignature, data: param });
}

export function updateSignatureById(param: any) {
  return requestSecure.post<any>({ url: api.updateSignatureById, data: param });
}

export function exportJson(queryParam: any) {
  return requestSecure.post<any>({ url: api.exportJson, data: queryParam, responseType: 'blob' });
}
