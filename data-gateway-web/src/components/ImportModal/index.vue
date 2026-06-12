<template>
  <a-modal
    v-model:visible="modalVisible"
    :width="600"
    title-align="start"
    :title="title"
    ok-text="确定"
    cancel-text="关闭"
    :ok-loading="loading"
    @cancel="handleCancel"
  >
    <a-spin :loading="loading" :tip="loadingTip" style="width: 100%">
      <!-- 额外参数插槽 -->
      <slot name="extra-params"></slot>
      <CustomUpload
        v-model="fileData"
        :draggable="true"
        list-type="text"
        type="import"
        :action="action"
        :limit="1"
        :accept="accept"
        :data="extraParams"
        @loading="handleLoadingChange"
      />
    </a-spin>
  </a-modal>
</template>

<script lang="ts" setup>
  import CustomUpload from '@/components/CustomUpload/index.vue';

  interface Props {
    visible?: boolean;
    title?: string;
    action: string;
    accept?: string;
    loadingTip?: string;
    extraParams?: Record<string, any>;
  }

  const props = withDefaults(defineProps<Props>(), {
    visible: false,
    title: '导入配置',
    accept: '.json',
    loadingTip: '正在导入...',
    extraParams: () => ({}),
  });

  const emit = defineEmits<{
    'update:visible': [value: boolean];
    'success': [];
  }>();

  const loading = ref(false);
  const fileData = ref<any>('');

  const modalVisible = computed({
    get: () => props.visible,
    set: (val) => emit('update:visible', val),
  });

  const handleLoadingChange = (value: boolean) => {
    loading.value = value;
    if (!value) {
      // 导入完成
      emit('success');
      emit('update:visible', false);
      fileData.value = '';
    }
  };

  const handleCancel = () => {
    emit('update:visible', false);
    fileData.value = '';
  };

  // 当弹窗关闭时重置文件数据
  watch(modalVisible, (newVal) => {
    if (!newVal) {
      fileData.value = '';
    }
  });
</script>
