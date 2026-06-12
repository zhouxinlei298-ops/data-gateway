<template>
  <a-spin :loading="loading" style="width: 100%">
    <a-card
      :bordered="false"
      :header-style="{ paddingBottom: '0', border: 0 }"
      :body-style="{
        padding: '10px 20px 0 20px',
      }"
    >
      <template #title>
        {{ translate('workplace.lastLoginLog') }}
      </template>
      <template #extra>
        <a-link @click="jumpLoginLogList()">{{ translate('workplace.viewMore') }}</a-link>
      </template>
      <a-space direction="vertical" :size="10" fill>
        <div class="divider-demo" style="height: 310px">
          <div v-for="(item, index) in lastLoginLogData" :key="index">
            <div class="flex-box">
              <span class="avatar"><CIcon type="iconfont" icon="icon-touxiang" :size="25" /></span>
              <div class="content">
                <a-typography-text type="primary">【{{ item.userName }}】</a-typography-text>
                <span>在{{ item.createdAt }} {{ item.description }}</span>
              </div>
            </div>
            <a-divider class="half-divider" />
          </div>
        </div>
      </a-space>
    </a-card>
  </a-spin>
</template>

<script setup lang="ts">
  import useLoading from '@/hooks/loading';
  import { useRouter } from 'vue-router';
  import { translate } from '@/locale';

  const { loading, setLoading } = useLoading();
  const router = useRouter();
  const fetchData = async () => {
    setLoading(false);
  };
  fetchData();
  const lastLoginLogData = ref<any[]>([]);
  const jumpLoginLogList = async () => {
    await router.push({ name: 'LoginLogManagement' });
  };
</script>

<style scoped lang="less">
  .divider-demo {
    box-sizing: border-box;
    margin-top: 5px;
    height: 50px;
  }
  .half-divider {
    left: 55px;
    width: calc(100% - 55px);
    min-width: auto;
    margin: 16px 0;
  }
  .flex-box {
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .flex-box .avatar {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 30px;
    height: 30px;
    margin-right: 16px;
    color: var(--color-text-2);
    font-size: 16px;
    background-color: var(--color-fill-3);
    border-radius: 50%;
  }
  .flex-box .content {
    flex: 1;
    color: var(--color-text-2);
    font-size: 12px;
    line-height: 20px;
    display: inline-block;
  }

  :deep(.arco-table-tr) {
    height: 44px;

    .arco-typography {
      margin-bottom: 0;
    }
  }

  .increases-cell {
    display: flex;
    align-items: center;

    span {
      margin-right: 4px;
    }
  }
</style>
