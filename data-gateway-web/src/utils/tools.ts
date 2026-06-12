import { Modal } from '@arco-design/web-vue';
import dayjs from 'dayjs';

/**
 * 格式化时间
 * @param data
 * @param template 时间格式化模板
 */
export const formatDate = (data: any, template: string) => {
  return dayjs().format(template);
};
/**
 * 对象转map
 * @param data
 */
export const object2Map = (data: any) => {
  return new Map(Object.keys(data).map((key) => [key, data[key]]));
};

/**
 * 对象转map
 * @param map
 */
export const map2Object = (map: any) => {
  return [...map.entries()].reduce(
    // eslint-disable-next-line no-sequences,no-return-assign
    (obj, [key, value]) => ((obj[key] = value), obj),
    {},
  );
};

// 根据字段类型获取默认值
export const getDefaultValueByType = (fieldType: string, defaultValue?: any) => {
  if (defaultValue !== undefined) return defaultValue;

  switch (fieldType) {
    case 'switch':
      return true;
    case 'number':
      return 1;
    case 'decimal':
      return 1.0;
    case 'radio':
    case 'select':
    case 'select_tree':
      return null;
    default:
      return null;
  }
};

export const arrayRemove = (array: Array<any>, value: any) => {
  const index = array.indexOf(value); // 找到要移除元素的索引
  if (index !== -1) {
    array.splice(index, 1);
  }
};

/**
 * 从 `content-disposition` 中获取文件名（携带后缀名）
 *
 * @param {string} disposition 响应头 `content-disposition` 配置
 *
 * @returns 文件名（携带后缀名）
 */
export const getFileNameFromDisposition = (disposition: string) => {
  const filenameRegex = /filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/;

  const matches = filenameRegex.exec(decodeURIComponent(disposition));

  if (matches !== null && matches[1]) {
    return matches[1].replace(/['"]/g, '');
  }

  return '';
};

export const downloadFile = (response: any) => {
  const res = response.data;
  const contentType = response.headers['content-type'];
  if (contentType.includes('application/json')) {
    const reader = new FileReader();
    reader.onload = (e: any) => {
      if (e.target.readyState === 2) {
        const data = JSON.parse(e.target.result);
        Modal.error({
          title: '警告',
          content: data.msg,
          okText: '确定',
          hideCancel: false,
          cancelText: '关闭',
        });
      }
    };
    reader.readAsText(res);
  } else {
    const disposition = response.headers['content-disposition'];
    let fileName = '下载文件.zip';
    if (disposition) {
      fileName = getFileNameFromDisposition(disposition);
    }
    // 处理引号
    if ((fileName.startsWith("'") || fileName.startsWith('"')) && (fileName.endsWith("'") || fileName.endsWith('"'))) {
      fileName = fileName.substring(1, fileName.length - 1);
    }
    const blob = new Blob([res], {
      type: 'application/octet-stream;charset=UTF-8',
    });
    const link = document.createElement('a');
    link.href = window.URL.createObjectURL(blob);
    link.download = fileName;
    link.click();
    window.URL.revokeObjectURL(link.href);
  }
};

/**
 * 安全的日期默认值解析器
 * 支持以下格式：
 * - 字符串日期: "2024-01-01", "2024-01-01 10:00:00"
 * - 相对日期: "today", "yesterday", "tomorrow"
 * - 偏移日期: "+7d" (7天后), "-1m" (1个月前), "+1y" (1年后)
 * - ISO 格式: "2024-01-01T00:00:00Z"
 *
 * @param defaultValue 默认值字符串
 * @param targetFormat 目标格式，默认 "YYYY-MM-DD"
 * @returns 格式化后的日期字符串
 */
export const parseDateDefaultValue = (defaultValue: any, targetFormat = 'YYYY-MM-DD'): string | null => {
  if (defaultValue === null || defaultValue === undefined) {
    return null;
  }

  // 如果已经是字符串且是有效日期格式，直接返回
  if (typeof defaultValue === 'string') {
    // 尝试直接解析为日期
    const parsed = dayjs(defaultValue);
    if (parsed.isValid()) {
      return parsed.format(targetFormat);
    }

    // 处理相对日期和偏移日期
    const lowerValue = defaultValue.toLowerCase().trim();

    // 特殊关键字
    const now = dayjs();
    switch (lowerValue) {
      case 'today':
      case 'now':
        return now.format(targetFormat);
      case 'yesterday':
        return now.subtract(1, 'day').format(targetFormat);
      case 'tomorrow':
        return now.add(1, 'day').format(targetFormat);
      case 'start_of_month':
        return now.startOf('month').format(targetFormat);
      case 'end_of_month':
        return now.endOf('month').format(targetFormat);
      case 'start_of_year':
        return now.startOf('year').format(targetFormat);
      case 'end_of_year':
        return now.endOf('year').format(targetFormat);
      default:
        // 继续处理偏移量或其他格式
        break;
    }

    // 处理偏移量: +7d, -1w, +3m, -1y 等
    const offsetMatch = lowerValue.match(/^([+-]?\d+)([dwmy])$/);
    if (offsetMatch) {
      const amount = parseInt(offsetMatch[1], 10);
      const unit = offsetMatch[2] as 'd' | 'w' | 'm' | 'y';
      const unitMap = { d: 'day', w: 'week', m: 'month', y: 'year' };
      // @ts-ignore
      return now.add(amount, unitMap[unit]).format(targetFormat);
    }
  }

  // 尝试解析为 Date 对象（仅用于向后兼容，但不推荐使用）
  if (defaultValue instanceof Date) {
    return dayjs(defaultValue).format(targetFormat);
  }

  // 无法解析，返回 null
  return null;
};
