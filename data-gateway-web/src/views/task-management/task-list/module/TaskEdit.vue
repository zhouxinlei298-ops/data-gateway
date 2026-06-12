<template>
  <a-modal
    v-model:visible="modalVisible"
    :width="modalWidth"
    title-align="start"
    :title="title"
    ok-text="提交"
    cancel-text="关闭"
    :on-before-ok="handleBeforeOk"
    :ok-button-props="okButtonProps"
    @cancel="handleClose"
  >
    <a-card
      title="任务配置"
      :bordered="false"
      :header-style="{ paddingBottom: '0', border: 0 }"
      :body-style="{
        padding: '10px 20px 0 20px',
      }"
      :style="{ marginTop: '-20px' }"
    >
      <template #title>
        <a-tooltip content="任务转换、字段映射，点击【核心流程】按钮" position="right">
          <span>任务配置</span>
        </a-tooltip>
      </template>
      <template #extra>
        <a-tag color="pinkpurple" bordered :style="{ cursor: 'pointer' }" @click="handleShowProcessImage">核心流程</a-tag>
        <!-- 图片预览弹窗 -->
        <a-image-preview v-model:visible="imagePreviewVisible" :src="processImageUrl" :default-scale="0.8" />
      </template>
      <div :style="{ maxHeight: modalHeight, textAlign: 'center' }">
        <a-steps type="arrow" :current="current" @change="setCurrent">
          <a-step description="填写任务配置信息">任务配置</a-step>
          <a-step description="对请求参数进行映射">请求映射</a-step>
          <a-step description="对响应参数进行映射">响应映射</a-step>
        </a-steps>
        <a-form
          ref="formRef"
          style="padding-top: 30px; height: 350px; overflow-y: auto; overflow-x: hidden"
          :model="formModel"
          :label-col-props="{ span: 6 }"
          :wrapper-col-props="{ span: 18 }"
          auto-label-width
          label-align="right"
        >
          <a-row v-if="current == 1" :gutter="16">
            <a-col :span="12">
              <a-form-item field="taskName" label="任务名称:" required>
                <a-input v-model="formModel.taskName" placeholder="请输入任务名称" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="sourceAppId" label="源应用:" required>
                <SelectDS v-model="formModel.sourceAppId" :datasource="applicationListDataSource" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="targetAppId" label="目标应用:" required>
                <SelectDS v-model="formModel.targetAppId" :datasource="applicationListDataSource" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="modelCode" label="接口模型:" required>
                <SelectDS v-model="formModel.modelCode" :datasource="modelFilterListDataSource" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="maxRetries" label="最大重试次数:" required>
                <Number v-model="formModel.maxRetries" placeholder="请输入最大重试次数" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="requestShouldReEncrypt" label="请求数据类型" required>
                <SelectDS v-model="formModel.requestShouldReEncrypt" :datasource="encryptStatusDataSource" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="responseShouldReEncrypt" label="响应数据类型" required>
                <SelectDS v-model="formModel.responseShouldReEncrypt" :datasource="encryptStatusDataSource" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="requestTransform" label="请求映射" required>
                <a-switch v-model="formModel.requestTransform" :default-checked="true" type="round" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="responseTransform" label="响应映射" required>
                <a-switch v-model="formModel.responseTransform" :default-checked="true" type="round" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="status" label="状态" required>
                <a-switch v-model="formModel.status" :default-checked="true" type="round" />
              </a-form-item>
            </a-col>
          </a-row>
          <FieldMappingConfig
            v-if="current == 2"
            mapping-type="request"
            :source-app-id="formModel.sourceAppId"
            :target-app-id="formModel.targetAppId"
            :model-code="formModel.modelCode"
            :table-config="requestTableConfig"
            :form-model="formModel"
            @add-mapping="addRequestData"
            @delete-mapping="deleteRequestData"
          />
          <FieldMappingConfig
            v-if="current == 3"
            mapping-type="response"
            :source-app-id="formModel.sourceAppId"
            :target-app-id="formModel.targetAppId"
            :model-code="formModel.modelCode"
            :table-config="responseTableConfig"
            :form-model="formModel"
            @add-mapping="addResponseData"
            @delete-mapping="deleteResponseData"
          />
        </a-form>
        <div style="padding-top: 10px">
          <a-space size="large">
            <a-button type="secondary" :disabled="current <= 1" @click="onPrev"> <IconLeft /> 上一步 </a-button>
            <a-button type="primary" :disabled="current >= 3" @click="onNext"> 下一步 <IconRight /> </a-button>
          </a-space>
        </div>
      </div>
    </a-card>
  </a-modal>
</template>

<script lang="ts" setup>
  import { ButtonProps, Message } from '@arco-design/web-vue';
  import { getById, save, update } from '@/api/task';
  import jsonConfig from '@/pageconfig/field-mapping.json';
  import { dataSourceManager } from '@/utils/DataSourceManager'; // 引入数据源管理器
  import { DatasourceConfig } from '@/types';
  import FieldMappingConfig from './FieldMappingConfig.vue';
  import { cleanFieldMappingForSubmit, FieldMappingRow, normalizeFieldMapping } from './fieldMappingUtils';

  // 图片预览
  const imagePreviewVisible = ref(false);
  const processImageUrl = computed(() => new URL('@/assets/icons/transform-task-mapping-process.png', import.meta.url).href);

  const emit = defineEmits(['refresh', 'event']);

  const generateFormModel = () => {
    return {
      id: null,
      taskId: null,
      taskName: null,
      sourceAppId: null,
      targetAppId: null,
      modelCode: null,
      requestTransform: false,
      requestFieldMappingList: [],
      requestShouldReEncrypt: '1',
      responseShouldReEncrypt: '0',
      responseTransform: false,
      responseFieldMappingList: [],
      status: true,
      maxRetries: 5,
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
      default: () => {
        return {};
      },
    },
  });
  const { requestTableConfig } = jsonConfig;
  const { responseTableConfig } = jsonConfig;
  const formRef = ref();
  const formModel = ref<any>(generateFormModel());

  // 计算弹框宽度
  const modalWidth = computed(() => {
    const { innerWidth } = window;
    return innerWidth > 1000 ? '1000px' : `${innerWidth * 0.7}px`;
  });

  // 计算弹框高度
  const modalHeight = computed(() => {
    const { innerHeight } = window;
    return innerHeight > 660 ? '660px' : `${innerHeight * 0.6}px`;
  });

  const modalVisible = ref(false);
  const current = ref<number>(1);
  const okButtonProps = ref<ButtonProps>({
    disabled: true,
  });
  const setCurrent = (data: number) => {
    current.value = data;
  };

  const handleShowProcessImage = () => {
    imagePreviewVisible.value = true;
  };
  const onPrev = async () => {
    current.value = Math.max(1, current.value - 1);
  };
  const onNext = async () => {
    current.value = Math.max(1, current.value + 1);
    okButtonProps.value.disabled = current.value !== 3;
  };
  const addRequestData = async (data: FieldMappingRow) => {
    formModel.value.requestFieldMappingList = upsertFieldMapping(formModel.value.requestFieldMappingList, data);
  };

  const deleteRequestData = async (row: FieldMappingRow) => {
    const { requestFieldMappingList } = formModel.value;
    formModel.value.requestFieldMappingList = deleteFieldMapping(requestFieldMappingList, row);
  };
  const addResponseData = async (data: FieldMappingRow) => {
    formModel.value.responseFieldMappingList = upsertFieldMapping(formModel.value.responseFieldMappingList, data);
  };

  const deleteResponseData = async (row: FieldMappingRow) => {
    const { responseFieldMappingList } = formModel.value;
    formModel.value.responseFieldMappingList = deleteFieldMapping(responseFieldMappingList, row);
  };

  function upsertFieldMapping(list: FieldMappingRow[] = [], row: FieldMappingRow) {
    const normalized = normalizeFieldMapping(row, [], []);
    const index = list.findIndex((item) => {
      if (normalized.localId && item.localId) {
        return item.localId === normalized.localId;
      }
      return normalized.id && item.id === normalized.id;
    });

    if (index >= 0) {
      const nextList = [...list];
      nextList[index] = {
        ...nextList[index],
        ...normalized,
      };
      return nextList;
    }

    return [...list, normalized];
  }

  function deleteFieldMapping(list: FieldMappingRow[] = [], row: FieldMappingRow) {
    return list.filter((item) => {
      if (row.localId) {
        return item.localId !== row.localId;
      }
      if (row.id) {
        return item.id !== row.id;
      }
      return !(item.sourceFieldId === row.sourceFieldId && item.targetFieldId === row.targetFieldId);
    });
  }

  function normalizeFieldMappingList(list: FieldMappingRow[] = []) {
    return (list || []).map((item) => normalizeFieldMapping(item, [], []));
  }

  function buildSubmitData() {
    return {
      ...formModel.value,
      requestShouldReEncrypt: formModel.value.requestShouldReEncrypt === '1',
      responseShouldReEncrypt: formModel.value.responseShouldReEncrypt === '1',
      requestFieldMappingList: (formModel.value.requestFieldMappingList || []).map(cleanFieldMappingForSubmit),
      responseFieldMappingList: (formModel.value.responseFieldMappingList || []).map(cleanFieldMappingForSubmit),
    };
  }

  const applicationListDataSource = ref();
  const modelFilterListDataSource = ref();
  const encryptStatusDataSource = ref();

  const initFormModel = async (data: any) => {
    // 创建应用列表数据源
    applicationListDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/application/list',
        parameter: '{"status":"true"}',
        method: 'post',
      } as DatasourceConfig,
      {
        convert: '{"key":"appId","label":"appName","value":"appId"}',
      },
    );

    // 创建接口模型列表数据源
    modelFilterListDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/api-model/filterList',
        parameter: '{"status":"true"}',
        method: 'post',
      } as DatasourceConfig,
      {
        convert: '{"key":"id","label":"name","value":"code"}',
      },
    );
    // 创建encryptStatus数据源
    encryptStatusDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"shouldReEncrypt"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    if (data.id !== undefined && data.id !== null) {
      const result = await getById({ id: data.id });
      formModel.value.id = result.id;
      formModel.value.taskId = result.taskId;
      formModel.value.taskName = result.taskName;
      formModel.value.sourceAppId = result.sourceAppId;
      formModel.value.targetAppId = result.targetAppId;
      formModel.value.modelCode = result.sourceModelCode;
      formModel.value.requestTransform = result.requestTransform;
      formModel.value.requestFieldMappingList = normalizeFieldMappingList(result.requestFieldMappingList);
      formModel.value.requestShouldReEncrypt = result.requestShouldReEncrypt === true ? '1' : '0';
      formModel.value.responseShouldReEncrypt = result.responseShouldReEncrypt === true ? '1' : '0';
      formModel.value.responseTransform = result.responseTransform;
      formModel.value.responseFieldMappingList = normalizeFieldMappingList(result.responseFieldMappingList);
      formModel.value.status = result.status;
      formModel.value.maxRetries = result.maxRetries;
    }
  };
  const resetForm = () => {
    formRef.value?.resetFields();
    formRef.value?.clearValidate();
    formModel.value = generateFormModel();
    setCurrent(1);
    applicationListDataSource.value = undefined;
    modelFilterListDataSource.value = undefined;
    okButtonProps.value.disabled = true;
  };
  const handleClose = () => {
    resetForm();
    emit('event', 'close', false);
  };
  const handleBeforeOk = async (done: (closed: boolean) => void) => {
    const res = await formRef.value?.validate();
    if (res === undefined) {
      const submitData = buildSubmitData();
      const data = submitData.id !== null ? await update(submitData) : await save(submitData);
      if (data) {
        Message.success('操作成功');
        handleClose();
        emit('event', 'search');
        done(true);
      } else {
        Message.error('操作失败');
      }
    }
    done(false);
  };

  watch(
    () => props.visible,
    (newValue) => {
      modalVisible.value = newValue;
      if (newValue) {
        initFormModel(props.data);
      }
    },
    {
      deep: true,
      immediate: true,
    },
  );
</script>

<style scoped lang="less">
  :deep(.arco-table-th) {
    &:last-child {
      .arco-table-th-item-title {
        margin-left: 16px;
      }
    }
  }

  .actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .actions-outer {
    margin-top: 8px;
  }

  .action {
    cursor: pointer;
    padding: 4px;
    border-radius: 4px;
    transition: background-color 0.2s;

    &:hover {
      background-color: var(--color-fill-2);
    }
  }
</style>
