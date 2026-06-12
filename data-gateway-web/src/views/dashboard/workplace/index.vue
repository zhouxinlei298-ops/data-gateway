<template>
  <div class="container">
    <div class="left-side">
      <div class="panel">
        <Banner />
        <DataPanel :value="countData" />
        <ApplicationData />
      </div>
      <a-row style="margin-top: 16px">
        <a-col :flex="1" class="panel" style="margin-right: 16px">
          <ContentChart />
        </a-col>
        <a-col :flex="1" class="panel">
          <CateforiesPercent />
        </a-col>
      </a-row>
    </div>
    <div class="right-side">
      <div class="panel moduler-wrap">
        <QuickOperation />
      </div>
      <div class="panel" style="margin-top: 16px">
        <Announcement />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { ref } from 'vue';
  import { workspaceCount } from '@/api/workspace';
  import Banner from './components/banner.vue';
  import DataPanel from './components/data-panel.vue';
  import ContentChart from './components/content-chart.vue';
  import ApplicationData from './components/applicationData.vue';
  import CateforiesPercent from './components/categories-percent.vue';
  import QuickOperation from './components/quick-operation.vue';
  import Announcement from './components/announcement.vue';

  const countData = ref();
  const fetchData = async () => {
    countData.value = await workspaceCount();
  };
  fetchData();
</script>

<style lang="less" scoped>
  .container {
    background-color: var(--color-bg-6);
    display: flex;
    height: calc(100vh - 20vh);
    overflow-y: auto;
  }

  .left-side {
    flex: 1;
  }

  .right-side {
    width: 280px;
    margin-left: 16px;
  }

  .panel {
    background-color: var(--color-bg-2);
    border-radius: 4px;
    height: 360px;
  }
  :deep(.panel-border) {
    margin-bottom: 0;
    border-bottom: 1px solid rgb(var(--gray-2));
  }
  .moduler-wrap {
    height: 360px;
    border-radius: 4px;
    background-color: var(--color-bg-2);
    :deep(.text) {
      font-size: 12px;
      text-align: center;
      color: rgb(var(--gray-8));
    }

    :deep(.wrapper) {
      margin-bottom: 8px;
      text-align: center;
      cursor: pointer;

      &:last-child {
        .text {
          margin-bottom: 0;
        }
      }
      &:hover {
        .icon {
          color: rgb(var(--arcoblue-6));
          background-color: #e8f3ff;
        }
        .text {
          color: rgb(var(--arcoblue-6));
        }
      }
    }

    :deep(.icon) {
      display: inline-block;
      width: 32px;
      height: 32px;
      margin-bottom: 4px;
      color: rgb(var(--dark-gray-1));
      line-height: 32px;
      font-size: 16px;
      text-align: center;
      background-color: rgb(var(--gray-1));
      border-radius: 4px;
    }
  }
</style>
