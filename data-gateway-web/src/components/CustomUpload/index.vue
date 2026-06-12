<template>
  <div>
    <a-upload
      ref="uploadRef"
      v-model="formModel.data"
      :accept="formModel.accept"
      :draggable="formModel.draggable"
      :limit="formModel.limit"
      :file-list="uploadFileList"
      :list-type="formModel.type === undefined ? 'text' : formModel.type"
      style="margin-left: 5px"
      :custom-request="customRequest"
      @before-upload="beforeUpload"
      @before-remove="beforeRemove"
      @error="onError"
      @success="onSuccess"
    />
  </div>
</template>

<script lang="ts" setup>
  import { FileItem } from '@arco-design/web-vue/es/upload';
  import { Message, Modal } from '@arco-design/web-vue';
  import { tenantManager, tokenManager } from '@sparkzxl/ui-components';
  import { reject } from 'lodash';

  import type { ListType } from '@arco-design/web-vue/es/upload/interfaces';
  import { object2Map } from '@/utils/tools';

  export type UploadFileModel = {
    fileId: string;
    unionId: string;
    originalFileName: string;
    fileUrl: string;
    objectName: string;
    tag: string;
  };

  const model = defineModel({ type: [String, null], required: true, default: null });

  const emit = defineEmits(['loading']);
  const props = defineProps({
    modelValue: {
      type: [String, null],
      required: true,
      default: null,
    },
    action: {
      type: String,
      required: false,
      default: () => '/api/admin/file_operate/upload',
    },
    loading: {
      type: Boolean,
      required: false,
      default: () => false,
    },
    accept: {
      type: String,
      required: false,
      default: () => '.png,.jpeg',
    },
    type: {
      type: String,
      required: false,
      default: () => 'upload',
    },
    listType: {
      type: String,
      required: false,
      default: () => 'image',
    },
    limit: {
      type: Number,
      required: false,
      default: () => 1,
    },

    draggable: {
      type: Boolean,
      required: false,
      default: () => false,
    },

    data: {
      type: Object,
      required: false,
      default: () => undefined,
    },
  });

  const generateUploadModel = () => {
    return [] as UploadFileModel[];
  };

  const generateUploadFileModel = () => {
    return [];
  };

  const uploadType = props.type === undefined ? 'upload' : props.type;
  const formModel = ref({
    type: props.listType as ListType,
    action: props.action,
    limit: props.limit,
    accept: props.accept,
    draggable: props.draggable,
    data: generateUploadModel(),
  });
  const uploadFileList = ref<any>(generateUploadFileModel());

  const customRequest = (option) => {
    const { onProgress, onError, onSuccess, fileItem } = option;
    const xhr = new XMLHttpRequest();
    if (xhr.upload) {
      xhr.upload.onprogress = function (event) {
        let percent;
        if (event.total > 0) {
          // 0 ~ 1
          percent = event.loaded / event.total;
        }
        onProgress(percent, event);
      };
    }
    xhr.onerror = function error(e) {
      onError(e);
    };
    // eslint-disable-next-line consistent-return
    xhr.onload = function onload() {
      const response = JSON.parse(xhr.response);
      if (xhr.status < 200 || xhr.status >= 300) {
        return onError(response);
      }
      if (response.code === 200) {
        onSuccess(response);
      } else {
        return onError(response);
      }
    };

    const formData = new FormData();
    if (props.data !== undefined) {
      const dataMap = object2Map(props.data);
      dataMap.forEach((value, key) => {
        formData.append(key, value);
      });
    }
    formData.append('file', fileItem.file);
    xhr.open('post', formModel.value.action, true);
    xhr.setRequestHeader('tenantId', tenantManager.getTenantId() as string);
    xhr.setRequestHeader('Authorization', `Bearer ${tokenManager.getAccessToken()}`);
    xhr.send(formData);
    return {
      abort() {
        xhr.abort();
      },
    };
  };
  const initFormModel = (data: any) => {
    uploadFileList.value = generateUploadFileModel();
    if (data !== undefined && data !== null && data !== '') {
      if (data.startsWith('http')) {
        uploadFileList.value.push({
          uid: 0,
          name: '未知文件',
          url: data,
        });
      } else {
        if (data.startsWith('{')) {
          data = `[${data}]`;
        }
        const fileList = JSON.parse(data);
        fileList.forEach((field: any) => {
          uploadFileList.value.push({
            uid: field.fileId,
            name: field.originalFileName,
            url: field.fileUrl,
          });
        });
        formModel.value.data = fileList;
      }
    } else {
      uploadFileList.value = generateUploadModel();
    }
  };
  const beforeRemove = (file: FileItem) => {
    return new Promise<boolean>((resolve) => {
      const fileList = formModel.value.data.filter(({ originalFileName }) => originalFileName !== file.name);
      formModel.value.data = fileList;
      if (fileList.length > 0) {
        model.value = JSON.stringify(formModel.value.data);
      } else {
        model.value = '';
      }
      resolve(true);
    });
  };

  const onSuccess = (fileItem: FileItem) => {
    emit('loading', false);
    const uploadResult = fileItem.response;
    if (uploadResult.code !== 200) {
      Message.error({
        content: uploadResult.errorMessage,
        duration: 2 * 1000,
      });
    } else if (uploadType === 'upload') {
      Message.info({
        content: '上传文件成功',
        duration: 2 * 1000,
      });
      formModel.value.data.push(uploadResult.result as UploadFileModel);
    } else if (uploadType === 'import') {
      Message.info({
        content: '导入数据成功',
        duration: 2 * 1000,
      });
      const fileData = {
        fileId: fileItem.uid,
        unionId: fileItem.uid,
        originalFileName: fileItem.name,
        fileUrl: fileItem.url,
      } as UploadFileModel;
      formModel.value.data.push(fileData);
    }
    model.value = JSON.stringify(formModel.value.data);
  };
  const onError = (fileItem: FileItem) => {
    const uploadResult = fileItem.response;
    Message.error({
      content: uploadResult.errorMessage,
      duration: 2 * 1000,
    });
    emit('loading', false);
  };

  const beforeUpload = (file: File): Promise<boolean | File> => {
    return new Promise((resolve) => {
      const message = uploadType === 'import' ? `是否确认导入【${file.name}】` : `是否确认上传【${file.name}】`;
      Modal.confirm({
        title: '温馨提示',
        content: message,
        onOk: () => {
          emit('loading', true);
          resolve(true);
        },
        onCancel: () => reject('cancel'),
      });
    });
  };

  watch(
    () => props.modelValue,
    (newValue) => {
      initFormModel(newValue);
    },
    { immediate: true },
  );
</script>
