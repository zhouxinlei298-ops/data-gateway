// 定义表单模型接口
interface APIFormModel {
  id: string | null;
  appId: string | null;
  appType: string | null;
  appName: string | null;
  modelCode: string | null;
  apiName: string | null;
  apiPath: string | null;
  apiType: string | null;
  requestIsEncrypted: '0' | '1';
  responseIsEncrypted: '0' | '1';
  rpcType: string | null;
  requestMethod: string | null;
  requestFormat: string | null;
  requestStructureDefinition: string | null;
  requestDataDefinition: string | null;
  responseStructureDefinition: string | null;
  authType: string | null;
  rateLimit: number;
  status: boolean;
  description: string | null;
  requestExample: string | null;
  responseExample: string | null;
}

// 生成表单初始化数据的函数
export default function generateApiInitFormModel(): APIFormModel {
  return {
    id: null,
    appId: null,
    appType: null,
    appName: null,
    modelCode: null,
    apiName: null,
    apiPath: null,
    apiType: null,
    requestIsEncrypted: '1',
    responseIsEncrypted: '0',
    rpcType: 'http',
    requestMethod: 'POST',
    requestFormat: 'JSON',
    requestStructureDefinition: null,
    requestDataDefinition: null,
    responseStructureDefinition: null,
    authType: null,
    rateLimit: 100,
    status: true,
    description: null,
    requestExample: null,
    responseExample: null,
  };
}
