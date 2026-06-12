<template>
  <a-modal
    v-model:visible="modalVisible"
    :width="modalWidth"
    title-align="start"
    :title="detailTitle"
    ok-text="提交"
    cancel-text="关闭"
    :on-before-ok="handleBeforeOk"
    @cancel="handleClose"
  >
    <a-spin :loading="loading" tip="正在加载" style="width: 100%">
      <div :style="{ height: '560px' }">
        <a-tabs :active-key="apiConfigTabActive" animation @tab-click="handleTabClick">
          <a-tab-pane key="apiConfig" title="接口配置">
            <api-config ref="apiConfigRef" :visible="apiConfigVisible" :data="formModel" @refresh="loadData" />
          </a-tab-pane>
          <a-tab-pane key="apiRequestFieldConfig" title="请求字段配置">
            <api-request-field-list ref="requestFieldRef" :visible="apiRequestFieldConfigVisible" :data="formModel" />
          </a-tab-pane>
          <a-tab-pane key="apiRequestHeaderConfig" title="请求header配置">
            <api-request-header-list ref="requestHeaderRef" :visible="apiRequestHeaderConfigVisible" :data="formModel" />
          </a-tab-pane>
          <a-tab-pane key="apiResponseFieldConfig" title="响应字段配置">
            <api-response-field-list ref="responseFieldRef" :visible="apiResponseFieldConfigVisible" :data="formModel" />
          </a-tab-pane>
        </a-tabs>
      </div>
    </a-spin>
  </a-modal>
</template>

<script lang="ts" setup>
  import { getById } from '@/api/api';
  import { ref, watchEffect, defineComponent, nextTick, computed } from 'vue';
  import { Message } from '@arco-design/web-vue';
  import generateApiInitFormModel from '@/types/ApiFormModel';
  import useLoading from '@/hooks/loading';
  import ApiRequestHeaderList from './request-header/ApiRequestHeaderList.vue';
  import ApiConfig from './ApiConfig.vue';
  import ApiRequestFieldList from './request-field/ApiRequestFieldList.vue';
  import ApiResponseFieldList from './response-field/ApiResponseFieldList.vue';

  // 定义子组件的类型
  interface ApiConfigComponent {
    validateAndSubmit: () => Promise<boolean>;
    resetForm?: () => void;
  }

  interface RequestFieldComponent {
    fetchData?: () => void;
    resetForm?: () => void;
  }

  interface RequestHeaderComponent {
    resetForm?: () => void;
  }

  interface ResponseFieldComponent {
    fetchData?: () => void;
    resetForm?: () => void;
  }

  // 使用明确的类型定义子组件引用
  const apiConfigRef = ref<ApiConfigComponent | null>(null);
  const requestFieldRef = ref<RequestFieldComponent | null>(null);
  const requestHeaderRef = ref<RequestHeaderComponent | null>(null);
  const responseFieldRef = ref<ResponseFieldComponent | null>(null);

  defineComponent({
    ApiConfig,
    ApiRequestFieldList,
    ApiResponseFieldList,
  });

  const emit = defineEmits(['event']);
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

  // 计算弹框尺寸
  const modalWidth = computed(() => {
    const { innerWidth } = window;
    return innerWidth * 0.7 > 1200 ? '1200px' : `${innerWidth * 0.7}px`;
  });

  const { loading, setLoading } = useLoading(true);
  const modalVisible = ref(props.visible);
  const apiConfigTabActive = ref<string | number>('apiConfig');
  const apiConfigVisible = ref(false);
  const apiRequestFieldConfigVisible = ref(false);
  const apiRequestHeaderConfigVisible = ref(false);
  const apiResponseFieldConfigVisible = ref(false);
  const detailTitle = ref('接口');
  const formModel = ref<any>(generateApiInitFormModel());
  const currentApiId = ref<string | null>(null);

  const loadData = async (id: string) => {
    setLoading(true);
    const data = await getById({ id });
    formModel.value = data;
    formModel.value.requestIsEncrypted = data.requestIsEncrypted === true ? '1' : '0';
    formModel.value.responseIsEncrypted = data.responseIsEncrypted === true ? '1' : '0';
    detailTitle.value = `接口【${data.apiName}】`;
    currentApiId.value = id;
    apiConfigVisible.value = true;
    setLoading(false);
  };

  const handleTabClick = (key: string | number) => {
    apiConfigVisible.value = false;
    apiRequestFieldConfigVisible.value = false;
    apiRequestHeaderConfigVisible.value = false;
    apiResponseFieldConfigVisible.value = false;
    apiConfigTabActive.value = key;
    if (key === 'apiConfig') {
      apiConfigVisible.value = true;
    } else if (key === 'apiRequestFieldConfig') {
      apiRequestFieldConfigVisible.value = true;
    } else if (key === 'apiRequestHeaderConfig') {
      apiRequestHeaderConfigVisible.value = true;
    } else if (key === 'apiResponseFieldConfig') {
      apiResponseFieldConfigVisible.value = true;
    }
  };

  // 重置单个子组件的数据
  const resetChildComponents = async () => {
    // 等待 DOM 更新后再重置，确保子组件完全卸载
    await nextTick();

    // 重置每个子组件的数据
    if (apiConfigRef.value?.resetForm) {
      apiConfigRef.value.resetForm();
    }
    if (requestFieldRef.value?.resetForm) {
      requestFieldRef.value.resetForm();
    }
    if (requestHeaderRef.value?.resetForm) {
      requestHeaderRef.value.resetForm();
    }
    if (responseFieldRef.value?.resetForm) {
      responseFieldRef.value.resetForm();
    }
  };

  const resetForm = async () => {
    // 重置表单模型
    formModel.value = generateApiInitFormModel();

    // 重置所有可见性标志
    apiConfigVisible.value = false;
    apiRequestFieldConfigVisible.value = false;
    apiRequestHeaderConfigVisible.value = false;
    apiResponseFieldConfigVisible.value = false;

    // 重置标题和当前 API ID
    detailTitle.value = '接口';
    currentApiId.value = null;

    // 重置 tab 到第一个
    apiConfigTabActive.value = 'apiConfig';

    // 重置所有子组件的数据
    await resetChildComponents();
  };

  const handleClose = async () => {
    await resetForm();
    emit('event', 'close', false);
  };

  const handleBeforeOk = async (done: (closed: boolean) => void) => {
    try {
      // 根据当前激活的标签页，调用对应子组件的方法
      if (apiConfigVisible.value && apiConfigRef.value) {
        const result = await apiConfigRef.value.validateAndSubmit();
        if (result) {
          Message.success('修改成功');
          await handleClose();
          emit('event', 'search');
          done(true);
        } else {
          Message.error('修改失败');
          done(false);
        }
      } else if (apiRequestFieldConfigVisible.value && requestFieldRef.value) {
        await handleClose();
        emit('event', 'search');
        done(true);
      } else if (apiRequestHeaderConfigVisible.value && requestHeaderRef.value) {
        await handleClose();
        emit('event', 'search');
        done(true);
      } else if (apiResponseFieldConfigVisible.value && responseFieldRef.value) {
        await handleClose();
        emit('event', 'search');
        done(true);
      }
    } catch (error) {
      Message.error(`提交失败${error}`);
    }
  };

  watchEffect(() => {
    if (props.visible) {
      loadData(props.data.id);
    }
    modalVisible.value = props.visible;
  });
</script>

<style scoped lang="less"></style>
