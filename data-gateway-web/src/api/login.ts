/**
 * 登录api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';
import { UserInfo } from '@/store/modules/user/types';

export interface LoginData {
  username: string;
  password: string;
}

export interface LoginRes {
  access_token: string;
  expires_in: number;
}

export function loginByPassword(data: LoginData) {
  return requestSecure.post<LoginRes>({ url: '/oauth/login', data, skipAuth: true });
}

export function logout() {
  return requestSecure.get<LoginRes>({ url: '/oauth/logout' });
}

export function getUserInfo(data: any) {
  return requestSecure.get<UserInfo>({ url: '/oauth/userinfo', params: data });
}
