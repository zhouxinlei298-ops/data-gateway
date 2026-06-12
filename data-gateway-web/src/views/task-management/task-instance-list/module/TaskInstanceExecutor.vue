<template>
  <a-modal
    v-model:visible="modalVisible"
    :width="modalSize.modalWith"
    title-align="start"
    :title="title"
    ok-text="运行"
    cancel-text="关闭"
    :on-before-ok="handleBeforeOk"
    :ok-button-props="okButtonProps"
    @cancel="handleClose"
  >
    <div style="max-height: 500px; overflow-y: auto">
      <a-form
        ref="formRef"
        :model="formModel"
        :label-col-props="{ span: 6 }"
        :wrapper-col-props="{ span: 18 }"
        auto-label-width
        label-align="right"
      >
        <a-row :gutter="16">
          <a-col :span="24">
            <a-descriptions title="实例信息" size="medium" :column="1" layout="horizontal" table-layout="auto" bordered>
              <a-descriptions-item label="任务名称"> {{ formModel.taskName }} </a-descriptions-item>
              <a-descriptions-item label="RPC类型">
                <a-tag color="magenta">{{ formModel.rpcType }}</a-tag>
              </a-descriptions-item>
              <a-descriptions-item label="请求URL">
                <a-input v-model="formModel.requestUrl" placeholder="请输入请求URL" />
              </a-descriptions-item>
              <a-descriptions-item label="请求格式"> {{ formModel.requestFormat }} </a-descriptions-item>
              <a-descriptions-item label="请求方法">
                <a-tag v-if="formModel.requestMethod == 'GET'" color="green">{{ formModel.requestMethod }}</a-tag>
                <a-tag v-if="formModel.requestMethod == 'POST'" color="orange">{{ formModel.requestMethod }}</a-tag>
                <a-tag v-if="formModel.requestMethod == 'PUT'" color="arcoblue">{{ formModel.requestMethod }}</a-tag>
                <a-tag v-if="formModel.requestMethod == 'DELETE'" color="red">{{ formModel.requestMethod }}</a-tag>
              </a-descriptions-item>
              <a-descriptions-item label="目标数据">
                <AceEditor v-model="formModel.targetData" :css="{ width: '100%', height: '200px' }" lang="json" />
              </a-descriptions-item>
              <a-descriptions-item label="目标请求Header">
                <AceEditor v-model="formModel.requestHeaders" :css="{ width: '100%', height: '100px' }" lang="json" />
              </a-descriptions-item>
              <a-descriptions-item label="目标解密数据">
                <AceEditor v-model="formModel.targetDecryptData" :css="{ width: '100%', height: '200px' }" lang="json" />
              </a-descriptions-item>
            </a-descriptions>
          </a-col>
        </a-row>
      </a-form>
    </div>
  </a-modal>
</template>

<script lang="ts" setup>
  import { Message } from '@arco-design/web-vue';
  import { executeData, getById } from '@/api/task-instance';
  import useLoading from '@/hooks/loading';

  const generateFormModel = () => {
    return {
      id: null,
      taskId: null,
      taskName: null,
      rpcType: null,
      requestUrl: null,
      requestFormat: null,
      requestMethod: null,
      requestHeaders: '',
      targetData: '',
      targetDecryptData: '',
    };
  };

  const props = defineProps({
    visible: {
      type: Boolean,
      required: true,
      default: () => false,
    },
    title: {
      type: String,
      required: true,
      default: () => {
        return '编辑';
      },
    },
    data: {
      type: Object,
      required: false,
    },
  });

  const emit = defineEmits(['event']);
  const modalVisible = ref(props.visible);
  const formRef = ref();
  const modalSize = ref({
    modalWith: '800px',
    modalHeight: '500px',
  });
  const modalWith = () => {
    const { innerWidth, innerHeight } = window;
    let computeWith: number = innerWidth * 0.7;
    if (computeWith > 1000) {
      computeWith = 1000;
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
  const formModel = ref<any>(generateFormModel());
  const { loading, setLoading } = useLoading(false);
  const okButtonProps = ref({
    loading,
  });

  const initFormData = async (data: any) => {
    if (data !== undefined && data !== null) {
      if (data.id !== undefined && data.id !== null) {
        try {
          setLoading(true);
          const result = await getById({ id: data.id });

          formModel.value.id = result.id;
          formModel.value.taskId = result.taskId;
          formModel.value.taskName = result.taskName;
          formModel.value.rpcType = result.rpcType;
          formModel.value.requestUrl = result.requestUrl;
          formModel.value.requestFormat = result.requestFormat;
          formModel.value.requestMethod = result.requestMethod;
          formModel.value.requestHeaders = result.requestHeaders || '';
          formModel.value.targetData = result.targetData || '';
          formModel.value.targetDecryptData = result.targetDecryptData || '';
        } catch (error) {
          Message.error('获取任务实例数据失败');
          console.error('Error fetching task instance data:', error);
          // 降级处理：使用传入的数据
          formModel.value = data;
          formModel.value.id = data.id;
          formModel.value.taskId = data.taskId;
          formModel.value.taskName = data.taskName;
          formModel.value.rpcType = data.rpcType;
          formModel.value.requestUrl = data.requestUrl;
          formModel.value.requestFormat = data.requestFormat;
          formModel.value.requestMethod = data.requestMethod;
          formModel.value.requestHeaders = data.requestHeaders || '';
          formModel.value.targetData = data.targetData || '';
          formModel.value.targetDecryptData = data.targetDecryptData || '';
        } finally {
          setLoading(false);
        }
      } else {
        // 没有 id 的情况，直接使用传入的数据
        formModel.value = data;
      }
    }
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
    try {
      if (res === undefined) {
        const submitData = formModel.value;
        const data = await executeData(submitData);
        if (data) {
          Message.success('操作成功');
          done(true);
        } else {
          Message.error('操作失败');
          done(false);
        }
      } else {
        done(false);
      }
      // eslint-disable-next-line @typescript-eslint/no-unused-vars
    } catch (e) {
      done(false);
    } finally {
      setLoading(false);
      handleClose();
      emit('event', 'search');
    }
  };
  watch(
    () => props.visible,
    async (newValue) => {
      modalVisible.value = newValue;
      if (newValue && props.data) {
        await initFormData(props.data);
      }
    },
    {
      deep: true,
      immediate: true,
    },
  );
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
