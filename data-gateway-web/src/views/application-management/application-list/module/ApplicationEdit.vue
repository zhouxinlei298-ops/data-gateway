<template>
  <a-modal
    v-model:visible="modalVisible"
    :width="modalWidth"
    title-align="start"
    title="创建自建应用"
    ok-text="提交"
    cancel-text="关闭"
    :on-before-ok="handleBeforeOk"
    @cancel="handleClose"
  >
    <a-space direction="vertical" fill>
      <a-form
        ref="formRef"
        :model="formModel"
        :label-col-props="{ span: 6 }"
        :wrapper-col-props="{ span: 18 }"
        auto-label-width
        label-align="right"
      >
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item field="appType" label="应用类型:">
              <SelectDS v-model="formModel.appType" :datasource="appTypeDataSource" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="appName" label="应用名称:">
              <a-input v-model="formModel.appName" placeholder="请输入应用名称" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="rpcType" label="RPC类型:" required>
              <SelectDS v-model="formModel.rpcType" :datasource="rpcTypeDataSource" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="endpoint" label="端点URL:">
              <a-input v-model="formModel.endpoint" placeholder="请输入端点URL" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="description" label="应用描述:">
              <a-textarea
                v-model="formModel.description"
                :max-length="4000"
                allow-clear
                show-word-limit
                :auto-size="{
                  minRows: 1,
                  maxRows: 4,
                }"
                placeholder="请输入应用简介"
              />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-space>
  </a-modal>
</template>

<script lang="ts" setup>
  import { Message } from '@arco-design/web-vue';
  import { save } from '@/api/application';
  import { dataSourceManager } from '@/utils/DataSourceManager';
  import { DatasourceConfig } from '@/types';

  const generateFormModel = () => {
    return {
      id: null,
      appId: null,
      appName: null,
      appType: null,
      description: null,
      endpoint: null,
      rpcType: 'http',
      status: true,
    };
  };

  const props = defineProps({
    visible: {
      type: Boolean,
      required: true,
      default: () => false,
    },
    data: {
      type: Object,
      required: true,
      default: () => null,
    },
  });

  const emit = defineEmits(['event']);
  const modalVisible = ref(props.visible);
  const formRef = ref();

  // 计算弹框宽度
  const modalWidth = computed(() => {
    const { innerWidth } = window;
    return innerWidth > 1000 ? '1000px' : `${innerWidth * 0.7}px`;
  });

  const formModel = ref<any>(generateFormModel());
  const rpcTypeDataSource = ref();
  const appTypeDataSource = ref();

  const initFormData = () => {
    rpcTypeDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"rpcType"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );
    appTypeDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"applicationType"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );
  };
  const resetForm = () => {
    formModel.value = generateFormModel();
  };
  const handleClose = () => {
    resetForm();
    emit('event', 'close', false);
  };
  const handleBeforeOk = async (done: (closed: boolean) => void) => {
    const res = await formRef.value?.validate();
    if (res === undefined) {
      const submitData = formModel.value;
      if (submitData.appType === '') {
        Message.error({
          content: '应用类型为空',
          duration: 2 * 1000,
        });
        done(false);
      }
      const result = await save(submitData);
      if (result) {
        Message.success('操作成功');
        handleClose();
        emit('event', 'search');
        done(true);
      } else {
        Message.error('操作失败');
        done(false);
      }
    } else {
      done(false);
    }
  };
  watchEffect(() => {
    // 在这里，你可以访问watchedValue的最新值
    if (props.visible) {
      initFormData();
    }
    modalVisible.value = props.visible;
  });
</script>

<style scoped lang="less">
  .app-type-card {
    margin-bottom: 10px;
    .checked {
      border-color: rgb(var(--arcoblue-5));
    }
    &:hover {
      cursor: pointer;
      border-color: rgb(var(--arcoblue-5));
    }
  }
</style>
