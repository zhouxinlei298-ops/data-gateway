<template>
  <a-modal
    v-model:visible="modalVisible"
    :width="modalWidth"
    title-align="start"
    :title="title"
    ok-text="确定"
    cancel-text="关闭"
    :on-before-ok="handleBeforeOk"
    @cancel="handleClose"
  >
    <div :style="{ maxHeight: modalHeight }">
      <a-form
        ref="formRef"
        :model="formModel"
        :label-col-props="{ span: 6 }"
        :wrapper-col-props="{ span: 18 }"
        auto-label-width
        label-align="right"
      >
        <a-row :gutter="16" justify="start">
          <a-col :span="12">
            <a-form-item field="apiName" label="接口名称" required>
              <a-input v-model="formModel.apiName" placeholder="请输入接口名称" disabled />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="modelDataId" label="字段选择" required>
              <SelectDS v-model="formModel.modelDataId" :datasource="modelDataDataSource" @change="fillFormData" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="fieldCode" label="字段编码" required>
              <a-input v-model="formModel.fieldCode" placeholder="请输入字段编码" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="fieldName" label="字段名称" required>
              <a-input v-model="formModel.fieldName" placeholder="请输入字段名称" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="fieldType" label="字段类型" required>
              <SelectDS v-model="formModel.fieldType" :datasource="fieldTypeDataSource" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="fieldPath" label="字段路径" required>
              <a-input v-model="formModel.fieldPath" placeholder="请输入字段路径（JSONPath格式）" />
            </a-form-item>
          </a-col>
          <!-- 请求字段特有的位置字段 -->
          <a-col v-if="fieldType === 'request'" :span="12">
            <a-form-item field="location" label="参数位置" required>
              <SelectDS v-model="formModel.location" :datasource="paramLocationDataSource" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="dataFormat" label="数据格式">
              <SelectDS v-model="formModel.dataFormat" :datasource="fieldDataFormatDataSource" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="defaultValue" label="默认值">
              <a-input v-model="formModel.defaultValue" placeholder="请输入默认值" />
            </a-form-item>
          </a-col>
          <!-- 请求字段特有的长度和数值约束字段 -->
          <template v-if="fieldType === 'request'">
            <a-col v-if="isNumericFieldType" :span="12">
              <a-form-item field="maxLength" label="最大长度">
                <a-input-number v-model="formModel.maxLength" :min="20" placeholder="请输入最大长度" />
              </a-form-item>
            </a-col>
            <a-col v-if="isNumericFieldType" :span="12">
              <a-form-item field="maximum" label="最大值">
                <a-input-number v-model="formModel.maximum" :precision="6" placeholder="请输入最大值" />
              </a-form-item>
            </a-col>
            <a-col v-if="isNumericFieldType" :span="12">
              <a-form-item field="minLength" label="最小长度">
                <a-input-number v-model="formModel.minLength" :min="1" placeholder="请输入最小长度" />
              </a-form-item>
            </a-col>
            <a-col v-if="isNumericFieldType" :span="12">
              <a-form-item field="minimum" label="最小值">
                <a-input-number v-model="formModel.minimum" :precision="6" placeholder="请输入最小值" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="enumValues" label="枚举值">
                <a-input v-model="formModel.enumValues" placeholder="请输入枚举值" />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="valueMappingId" label="值映射规则">
                <SelectDS
                  v-model="formModel.valueMappingId"
                  :datasource="valueMappingDataSource"
                  placeholder="请选择值映射规则"
                  allow-clear
                />
              </a-form-item>
            </a-col>
          </template>
          <a-col :span="12">
            <a-form-item field="version" label="版本号" required>
              <a-input v-model="formModel.version" placeholder="请输入版本号" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="description" label="参数描述:">
              <a-textarea
                v-model="formModel.description"
                :max-length="4000"
                allow-clear
                show-word-limit
                :auto-size="{
                  minRows: 1,
                  maxRows: 4,
                }"
              />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="required" label="是否必填" required>
              <a-switch v-model="formModel.required" :default-checked="false" type="round" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item field="status" label="状态" required>
              <a-switch v-model="formModel.status" :default-checked="true" type="round" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </div>
  </a-modal>
</template>

<script lang="ts" setup>
  import { FormInstance } from '@arco-design/web-vue/es/form';
  import { Message } from '@arco-design/web-vue';
  import { getById as getRequestFieldById, save as saveRequest, update as updateRequest } from '@/api/api-request-field';
  import { getById as getResponseFieldById, save as saveResponse, update as updateResponse } from '@/api/api-response-field';
  import { getById as getModelDataById } from '@/api/api-model-data';
  import { dataSourceManager } from '@/utils/DataSourceManager';
  import { DatasourceConfig } from '@/types';

  const props = defineProps({
    fieldType: {
      type: String as PropType<'request' | 'response'>,
      required: true,
    },
    title: {
      type: String,
      required: true,
      default: '编辑',
    },
    data: {
      type: Object,
      required: false,
      default: () => ({}),
    },
    visible: {
      type: Boolean,
      required: true,
      default: false,
    },
  });
  const emit = defineEmits(['event']);

  // 根据 fieldType 获取默认表单模型
  const generateFormModel = () => {
    const baseModel = {
      id: null,
      modelDataId: null,
      apiId: null,
      apiName: null,
      fieldCode: null,
      fieldName: null,
      fieldType: null,
      fieldPath: null,
      dataFormat: null,
      required: false,
      defaultValue: null,
      description: null,
      version: '1.0',
      status: true,
    };

    if (props.fieldType === 'request') {
      return {
        ...baseModel,
        location: null,
        maxLength: null,
        minLength: null,
        maximum: null,
        minimum: null,
        enumValues: null,
        valueMappingId: null,
      };
    }
    return baseModel;
  };

  const formRef = ref<FormInstance>();
  const formModel: { [key: string]: any } = ref(generateFormModel());

  // 计算弹框尺寸
  const modalWidth = computed(() => {
    const { innerWidth } = window;
    return innerWidth > 1000 ? '1000px' : `${innerWidth * 0.7}px`;
  });

  const modalHeight = computed(() => {
    const { innerHeight } = window;
    return innerHeight > 660 ? '660px' : `${innerHeight * 0.6}px`;
  });

  const modalVisible = ref(false);

  // 定义所有数据源引用
  const modelDataDataSource = ref();
  const fieldTypeDataSource = ref();
  const paramLocationDataSource = ref();
  const fieldDataFormatDataSource = ref();
  const valueMappingDataSource = ref();

  // 根据 fieldType 获取对应的 API
  const getByIdApi = computed(() => {
    return props.fieldType === 'request' ? getRequestFieldById : getResponseFieldById;
  });

  const saveApi = computed(() => {
    return props.fieldType === 'request' ? saveRequest : saveResponse;
  });

  const updateApi = computed(() => {
    return props.fieldType === 'request' ? updateRequest : updateResponse;
  });

  const NUMERIC_FIELD_TYPES = ['NUMBER', 'BIG_DECIMAL', 'ARRAY_NUMBER', 'ARRAY_BIG_DECIMAL'];

  const isNumericFieldType = computed(() => {
    return NUMERIC_FIELD_TYPES.includes(formModel.value.fieldType);
  });

  const fillFormData = async (data: string) => {
    if (data) {
      const result = await getModelDataById({ id: data });
      formModel.value.fieldCode = result.fieldCode;
      formModel.value.fieldName = result.fieldName;
      formModel.value.fieldType = result.fieldType;
      formModel.value.fieldPath = result.fieldPath;
      if (result.dataFormat !== null) {
        formModel.value.dataFormat = result.dataFormat;
      }
      formModel.value.required = result.required;
      formModel.value.defaultValue = result.defaultValue;
      // 响应字段可能没有这些约束字段
      if (props.fieldType === 'request') {
        if (result.maxLength !== null) {
          formModel.value.maxLength = result.maxLength;
        }
        if (result.maximum !== null) {
          formModel.value.maximum = result.maximum;
        }
        if (result.minLength !== null) {
          formModel.value.minLength = result.minLength;
        }
        if (result.minimum !== null) {
          formModel.value.minimum = result.minimum;
        }
        if (result.enumValues !== null) {
          formModel.value.enumValues = result.enumValues;
        }
      }
      if (result.description !== null) {
        formModel.value.description = result.description;
      }
      if (result.version !== null) {
        formModel.value.version = result.version;
      }
    }
  };

  const initFormModel = async (data: any) => {
    // 重置表单模型
    formModel.value = generateFormModel();

    // 初始化表单数据
    if (data.id !== undefined && data.id !== null) {
      const getById = getByIdApi.value;
      const result = await getById({ id: data.id });
      formModel.value = result;
      // 确保location为字符串类型
      if (props.fieldType === 'request' && result.location !== null) {
        formModel.value.location = `${result.location}`;
      }
    } else {
      await fillFormData(data.modelDataId);
    }
    formModel.value.apiId = data.apiId;
    formModel.value.apiName = data.apiName;

    // 创建数据源（动态获取参数）
    const parameter = {
      modelCode: data.modelCode,
      dataType: props.fieldType,
      modelType: data.modelType,
      apiId: data.apiId,
      apiSource: props.fieldType,
      fieldCode: formModel.value.fieldCode,
    };

    // 创建modelDataDataSource（带动态参数）
    modelDataDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/api-model-data/filterList',
        parameter: JSON.stringify(parameter),
        method: 'post',
      } as DatasourceConfig,
      {
        convert: '{"key":"id","label":"fieldName","value":"id"}',
      },
    );

    // 创建fieldTypeDataSource
    fieldTypeDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"fieldType"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建paramLocationDataSource（仅请求字段）
    if (props.fieldType === 'request') {
      paramLocationDataSource.value = dataSourceManager.createHttpSource(
        {
          url: '/admin/dict/listByDataType',
          parameter: '{"dataType":"paramLocation"}',
          method: 'get',
        } as DatasourceConfig,
        {},
      );
    }

    // 创建fieldDataFormatDataSource
    fieldDataFormatDataSource.value = dataSourceManager.createHttpSource(
      {
        url: '/admin/dict/listByDataType',
        parameter: '{"dataType":"fieldDataFormat"}',
        method: 'get',
      } as DatasourceConfig,
      {},
    );

    // 创建valueMappingDataSource（仅请求字段）
    if (props.fieldType === 'request') {
      valueMappingDataSource.value = dataSourceManager.createHttpSource(
        {
          url: '/admin/value-mapping/list',
          parameter: '{"status":true}',
          method: 'post',
        } as DatasourceConfig,
        {
          convert: '{"key":"id","label":"mappingName","value":"id"}',
        },
      );
    }
  };

  const resetForm = () => {
    formRef.value?.resetFields();
    formRef.value?.clearValidate();
    formModel.value = generateFormModel();
  };

  defineExpose({
    resetForm,
  });

  const handleClose = () => {
    resetForm();
    emit('event', 'close', false);
  };

  const handleBeforeOk = async (done: (closed: boolean) => void) => {
    const res = await formRef.value?.validate();
    if (res === undefined) {
      const submitData = formModel.value;
      const save = saveApi.value;
      const update = updateApi.value;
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

  // 仅响应字段需要监听 modelDataId 变化
  if (props.fieldType === 'response') {
    watch(
      () => formModel.value.modelDataId,
      (newValue) => {
        fillFormData(newValue);
      },
      {
        deep: true,
        immediate: true,
      },
    );
  }
</script>

<style scoped lang="less">
  :deep(.arco-table-th) {
    &:last-child {
      .arco-table-th-item-title {
        margin-left: 16px;
      }
    }
  }
</style>
