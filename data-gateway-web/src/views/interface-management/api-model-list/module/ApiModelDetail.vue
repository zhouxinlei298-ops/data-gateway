<template>
  <a-modal
    v-model:visible="modalVisible"
    :width="modalSize.modalWith"
    title-align="start"
    :title="detailTitle"
    ok-text="提交"
    cancel-text="关闭"
    :on-before-ok="handleBeforeOk"
    :ok-button-props="okButtonProps"
    @cancel="handleClose"
  >
    <a-spin :loading="loading" tip="正在加载" style="width: 100%">
      <div :style="{ height: modalSize.modalHeight }">
        <a-tabs :active-key="apiModelTabActive" default-active-key="modelConfig" animation @tab-click="handleTabClick">
          <a-tab-pane key="modelConfig" title="模型配置">
            <api-model-config ref="modelConfigRef" :visible="modelConfigVisible" :data="formModel" @refresh="loadData" />
          </a-tab-pane>
          <a-tab-pane key="modelDataConfig" title="模型数据配置">
            <ApiModelDataConfig ref="modelDataConfigRef" :visible="modelDataConfigVisible" :data="formModel" />
          </a-tab-pane>
        </a-tabs>
      </div>
    </a-spin>
  </a-modal>
</template>

<script lang="ts" setup>
  import { getById } from '@/api/api-model';
  import generateApiInitModel from '@/types/ApiModel';
  import { Ref, ref, watchEffect } from 'vue';
  import { ButtonProps, Message } from '@arco-design/web-vue';
  import generateApiInitFormModel from '@/types/ApiFormModel';
  import useLoading from '@/hooks/loading';
  import ApiModelConfig from './ApiModelConfig.vue';
  import ApiModelDataConfig from './ApiModelDataConfig.vue';

  // 定义子组件的类型
  interface ApiModelConfigComponent {
    validateAndSubmit: () => Promise<boolean>;
  }

  defineComponent({
    ApiModelConfig,
    ApiModelDataConfig,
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

  const modalSize = ref({
    modalWith: '800px',
    modalHeight: '550px',
  });

  const modalWith = () => {
    const { innerWidth, innerHeight } = window;
    let computeWith: number = innerWidth * 0.7;
    if (computeWith > 1320) {
      computeWith = 1320;
    }
    let computeHeight: number = innerHeight * 0.6;
    if (computeHeight > 660) {
      computeHeight = 660;
    }
    modalSize.value = {
      modalWith: `${computeWith}px`,
      modalHeight: `${computeHeight}px`,
    };
  };
  modalWith();

  const okButtonProps = ref<ButtonProps>({
    disabled: false,
  });
  const { loading, setLoading } = useLoading(true);
  const modalVisible = ref(props.visible);
  const apiModelTabActive = ref<string | number>('modelConfig');
  const modelConfigVisible = ref(true);
  const modelConfigRef = ref<Ref<ApiModelConfigComponent> | null>(null);
  const modelDataConfigRef = ref<Ref<ApiModelConfigComponent> | null>(null);
  const modelDataConfigVisible = ref(false);
  const formModel = ref<any>(generateApiInitModel());
  const detailTitle = ref('接口模型');
  const loadData = async (id: string) => {
    setLoading(true);
    const data = await getById({ id });
    formModel.value = data;
    detailTitle.value = `接口模型【${data.name}】`;
    modelConfigVisible.value = true;
    setLoading(false);
  };
  const handleTabClick = (key: string | number) => {
    modelConfigVisible.value = false;
    modelDataConfigVisible.value = false;
    apiModelTabActive.value = key;
    if (key === 'modelConfig') {
      modelConfigVisible.value = true;
      okButtonProps.value.disabled = false;
    } else if (key === 'modelDataConfig') {
      modelDataConfigVisible.value = true;
      okButtonProps.value.disabled = true;
    }
  };

  const resetForm = () => {
    formModel.value = generateApiInitFormModel();
    modelConfigVisible.value = false;
    modelDataConfigVisible.value = false;
    detailTitle.value = '接口模型';
    apiModelTabActive.value = 'modelConfig';
    okButtonProps.value.disabled = false;
  };

  const handleClose = () => {
    resetForm();
    emit('event', 'close', false);
  };

  const handleBeforeOk = async (done: (closed: boolean) => void) => {
    try {
      // 根据当前激活的标签页，调用对应子组件的方法
      if (modelConfigVisible.value && modelConfigRef.value) {
        const result = await modelConfigRef.value.validateAndSubmit();
        if (result) {
          Message.success('修改成功');
          handleClose();
          emit('event', 'search');
          done(true);
        } else {
          Message.error('修改失败');
          done(false);
        }
      } else if (modelDataConfigVisible.value && modelDataConfigVisible.value) {
        handleClose();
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
