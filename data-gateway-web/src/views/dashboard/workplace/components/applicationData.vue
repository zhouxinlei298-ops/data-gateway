<template>
  <a-spin :loading="loading" style="width: 100%">
    <a-card
      :bordered="false"
      :header-style="{ paddingBottom: '0', border: 0 }"
      :body-style="{
        padding: '10px 20px 0 20px',
      }"
      :title="translate('workplace.appData')"
    >
      <template #extra>
        <a-link @click="jumpApplicationList()">{{ translate('workplace.viewMore') }}</a-link>
      </template>
      <a-row>
        <div v-for="(item, index) in applicationData" :key="item.appId">
          <a-card v-if="index <= 2" class="card-wrap" :bordered="true" hoverable>
            <a-card-meta style="height: 162px">
              <template #title>
                <CIcon type="iconfont" icon="icon-icon-yingyong" :size="15" style="margin-right: 4px" />
                <a-typography-text style="padding-right: 10px">
                  {{ item.appName }}
                </a-typography-text>
                <a-tag v-if="item.status == true" size="small" color="green">
                  <template #icon>
                    <icon-check-circle-fill />
                  </template>
                  <span>{{ item.statusName }}</span>
                </a-tag>
                <a-tag v-else size="small" color="red">
                  <template #icon>
                    <icon-check-circle-fill />
                  </template>
                  <span>{{ item.statusName }}</span>
                </a-tag>
              </template>
              <template #description>
                <a-row style="padding-top: 10px">
                  <a-col>
                    <a-descriptions :column="1">
                      <a-descriptions-item label="应用类型">
                        <a-tag>{{ item.appType }}</a-tag>
                      </a-descriptions-item>
                    </a-descriptions>
                  </a-col>
                </a-row>
              </template>
            </a-card-meta>
          </a-card>
        </div>
      </a-row>
    </a-card>
  </a-spin>
</template>

<script setup lang="ts">
  import useLoading from '@/hooks/loading';
  import { useRouter } from 'vue-router';
  import { applicationList } from '@/api/application';
  import { translate } from '@/locale';

  const { loading, setLoading } = useLoading(true);
  const applicationData = ref<any[]>([]);
  const router = useRouter();
  const loadApplicationList = async () => {
    applicationData.value = await applicationList({});
    setLoading(false);
  };
  loadApplicationList();
  const jumpApplicationList = async () => {
    await router.push({ name: 'ApplicationManagement' });
  };
</script>

<style scoped lang="less">
  .general-card {
    height: 180px;
  }
  .card-wrap {
    height: 100px;
    width: 250px;
    transition: all 0.3s;
    margin-right: 10px;
    border-radius: 4px;
    margin-top: 10px;
  }
</style>
