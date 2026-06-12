/**
 * 工作台管理api接口
 */
import { requestSecure } from '@sparkzxl/ui-components';

const api = {
  workspaceCount: '/admin/workspace/count',
};

// eslint-disable-next-line import/prefer-default-export
export function workspaceCount() {
  return requestSecure.get<any>({ url: api.workspaceCount });
}
