/**
 * 类型定义统一导出
 * 从 shared-types 重新导出类型，避免重复定义
 */

// 重新导出 shared-types 中的所有类型
export type {
  // 通用类型
  ApiResponse,
  PageParams,
  PageResult,
  UserInfo,
  MenuItem,
  DictItem,
  OperationResult,
  TreeNode,
  UploadFileModel,
  // 表单相关
  ButtonRecord,
  LinkRecord,
  SelectOption,
  DatasourceConfig,
  FieldDatasource,
  FieldRecord,
  FormEvent,
  FormRecord,
  // 表格相关
  TableField,
  TableRecord,
  PageParam,
} from '@sparkzxl/shared-types';
