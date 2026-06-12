<template>
  <a-modal
    :visible="visible"
    :width="520"
    :ok-text="'确认'"
    :cancel-text="'取消'"
    :ok-button-props="{ status: 'danger' }"
    :unmount-on-close="true"
    @before-ok="handleConfirm"
    @cancel="handleCancel"
    @update:visible="$emit('update:visible', $event)"
  >
    <template #title>
      <div class="danger-modal-title"><icon-exclamation-circle-fill /> 警告：危险操作！</div>
    </template>
    <div class="danger-modal-content">
      <a-typography-title :heading="6"
        >您即将删除租户[<span class="danger-info">{{ tenantId }}</span
        >]</a-typography-title
      >
      <p>这将导致：</p>
      <ul>
        <li>[✓] 数据永久丢失</li>
        <li>[✓] 相关关联信息被清除</li>
        <li>[✓] 无法通过任何方式恢复</li>
      </ul>
      <p>请输入 <span class="danger-text">"DELETE"</span> 确认您的操作。</p>
      <a-input v-model="deleteConfirmValue" placeholder="请输入DELETE" />
    </div>
  </a-modal>
</template>

<script lang="ts" setup>
  import { Message } from '@arco-design/web-vue';
  import { deleteById } from '@/api/tenant';

  const props = defineProps({
    visible: {
      type: Boolean,
      required: true,
    },
    tenantId: {
      type: [String, Number],
      default: '',
    },
    rowId: {
      type: [String, Number],
      required: true,
    },
  });

  const emit = defineEmits(['update:visible', 'success']);

  const deleteConfirmValue = ref('');

  const handleConfirm = async () => {
    if (deleteConfirmValue.value !== 'DELETE') {
      Message.error('请输入 DELETE 确认删除操作');
      return false;
    }
    const data = await deleteById({ id: props.rowId });
    if (data) {
      Message.success('删除成功');
      emit('success');
      emit('update:visible', false);
      return true;
    }
    Message.error({
      content: '删除失败',
      duration: 2 * 1000,
    });
    return false;
  };

  const handleCancel = () => {
    deleteConfirmValue.value = '';
  };
</script>

<style scoped lang="less">
  // 危险操作 Modal 样式
  :deep(.arco-modal-header) {
    border-bottom: 2px solid rgb(var(--red-5));
    padding-bottom: 8px;
  }

  .danger-modal-title {
    font-size: 16px;
    font-weight: bold;
  }

  .danger-modal-content {
    line-height: 1.8;

    p {
      margin-bottom: 12px;
    }

    ul {
      margin-left: 20px;
      margin-bottom: 12px;
    }
  }

  .arco-icon-exclamation-circle-fill {
    color: rgb(var(--warning-6));
  }

  .danger-info {
    color: rgb(var(--red-6));
  }

  .danger-text {
    color: rgb(var(--red-6));
    text-decoration: underline;
  }
</style>
