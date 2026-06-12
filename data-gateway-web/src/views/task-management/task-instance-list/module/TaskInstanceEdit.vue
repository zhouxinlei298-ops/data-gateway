<template>
  <a-modal
    v-model:visible="modalVisible"
    :width="modalSize.modalWith"
    title-align="start"
    :title="title"
    ok-text="提交"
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
              <a-descriptions-item label="请求URL"> {{ formModel.requestUrl }} </a-descriptions-item>
              <a-descriptions-item label="请求格式"> {{ formModel.requestFormat }} </a-descriptions-item>
              <a-descriptions-item label="请求方法">
                <a-tag v-if="formModel.requestMethod == 'GET'" color="green">{{ formModel.requestMethod }}</a-tag>
                <a-tag v-if="formModel.requestMethod == 'POST'" color="orange">{{ formModel.requestMethod }}</a-tag>
                <a-tag v-if="formModel.requestMethod == 'PUT'" color="arcoblue">{{ formModel.requestMethod }}</a-tag>
                <a-tag v-if="formModel.requestMethod == 'DELETE'" color="red">{{ formModel.requestMethod }}</a-tag>
              </a-descriptions-item>
              <a-descriptions-item label="源数据">
                <AceEditor v-model="formModel.sourceData" :css="{ width: '100%', height: '200px' }" lang="json" />
              </a-descriptions-item>
              <a-descriptions-item label="源解密数据">
                <AceEditor v-model="formModel.sourceDecryptData" :css="{ width: '100%', height: '200px' }" lang="json" />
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
              <a-descriptions-item label="重试次数">
                {{ formModel.retryCount }}
              </a-descriptions-item>
              <a-descriptions-item label="状态">
                <a-tag v-if="formModel.status == 1" color="gray">{{ formModel.statusName }}</a-tag>
                <a-tag v-if="formModel.status == 2" color="green">{{ formModel.statusName }}</a-tag>
                <a-tag v-if="formModel.status == 3" color="arcoblue">{{ formModel.statusName }}</a-tag>
                <a-tag v-if="formModel.status == 4" color="red">{{ formModel.statusName }}</a-tag>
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
  import { save, update, getById } from '@/api/task-instance';
  import useLoading from '@/hooks/loading';
  import { formatDate } from '@/utils/tools';

  const generateFormModel = () => {
    return {
      id: null,
      month: formatDate(new Date(), 'YYYY-MM-DD'),
      taskId: null,
      taskName: null,
      rpcType: null,
      requestUrl: null,
      requestFormat: null,
      requestMethod: null,
      requestHeaders: '',
      sourceData: '',
      sourceDecryptData: '',
      targetData: '',
      targetDecryptData: '',
      retryCount: 0,
      status: 0,
      statusName: null,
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
          formModel.value.month = result.month || formatDate(new Date(), 'YYYY-MM-DD');
          formModel.value.taskId = result.taskId;
          formModel.value.taskName = result.taskName;
          formModel.value.rpcType = result.rpcType;
          formModel.value.requestUrl = result.requestUrl;
          formModel.value.requestFormat = result.requestFormat;
          formModel.value.requestMethod = result.requestMethod;
          formModel.value.requestHeaders = result.requestHeaders || '';
          formModel.value.sourceData = result.sourceData || '';
          formModel.value.sourceDecryptData = result.sourceDecryptData || '';
          formModel.value.targetData = result.targetData || '';
          formModel.value.targetDecryptData = result.targetDecryptData || '';
          formModel.value.retryCount = result.retryCount || 0;
          formModel.value.status = result.status || 0;
          formModel.value.statusName = result.statusName;
        } catch (error) {
          Message.error('获取任务实例数据失败');
          console.error('Error fetching task instance data:', error);
          formModel.value = data;
        } finally {
          setLoading(false);
        }
      } else {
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
    try {
      setLoading(true);
      const res = await formRef.value?.validate();
      if (res === undefined) {
        const submitData = formModel.value;
        const data = submitData.id !== null ? await update(submitData) : await save(submitData);
        if (data) {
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
    } catch (error) {
      Message.error('操作过程中发生错误');
      console.error('Error in handleBeforeOk:', error);
      done(false);
    } finally {
      setLoading(false);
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
