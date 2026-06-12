<template>
  <a-modal
    v-model:visible="modalVisible"
    :width="1100"
    title-align="start"
    title="查看任务实例日志"
    :hide-cancel="true"
    ok-text="关闭"
    @ok="handleClose"
    @cancel="handleClose"
  >
    <div :style="{ maxHeight: modalSize.modalHeight }">
      <a-card title="请求日志列表">
        <PTable
          :scrollbar="true"
          :scroll="tableScroll"
          :data="tableData"
          pagination
          :total="pageTotal"
          :page-param="pageParam"
          :loading="loading"
          :config="tableConfig"
          @update:page="updatePageParam"
          @event="handleEvent"
        />
      </a-card>
    </div>
  </a-modal>
</template>

<script lang="ts" setup>
  import useLoading from '@/hooks/loading';
  import jsonConfig from '@/pageconfig/task-instance-log.json';
  import { page } from '@/api/task-instance-log';
  import useEventHandle from '@/hooks/eventHandler';
  import { PageParam } from '@/types/global';

  const props = defineProps({
    visible: {
      type: Boolean,
      required: true,
      default: () => false,
    },
    data: {
      type: Object,
      required: false,
    },
  });

  const emit = defineEmits(['event']);
  const tableScroll = {
    y: (window.innerHeight * (100 - 55)) / 100,
  };
  const { loading, setLoading } = useLoading(true);
  const modalVisible = ref(props.visible);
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
  const queryParam = ref({
    instanceId: '',
  });
  const pageParam = ref<PageParam>({ current: 1, size: 10 });
  const { tableConfig } = jsonConfig;
  const tableData = ref<any[]>([]);
  const pageTotal = ref<number>(0);
  const fetchData = async () => {
    setLoading(true);
    const pageData = await page(pageParam.value, queryParam.value);
    setLoading(false);
    tableData.value = pageData.records;
    pageTotal.value = Number.parseInt(pageData.total, 10);
  };
  const initData = (data: any) => {
    if (data !== undefined && data !== null) {
      queryParam.value.instanceId = data.id;
      fetchData();
    }
  };
  const updatePageParam = (value: any) => {
    pageParam.value = value;
    fetchData();
  };
  const search = () => {
    fetchData();
  };
  const handleEvent = useEventHandle({
    search,
  });
  const handleClose = () => {
    emit('event', 'close', false);
  };
  watchEffect(() => {
    // 在这里，你可以访问watchedValue的最新值
    if (props.visible) {
      initData(props.data);
    }
    modalVisible.value = props.visible;
  });
</script>

<style scoped lang="less">
  .general-card {
    border-radius: 4px;
    border: none;
    max-height: 500px;
    overflow-y: auto;
  }
</style>
