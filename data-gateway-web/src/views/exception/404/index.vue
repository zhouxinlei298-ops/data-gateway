<template>
  <div class="container">
    <div class="content">
      <img style="width: 300px" alt="avatar" src="@/assets/images/404.png" />
      <div class="title">{{ translate('exception.result.404.description') }}</div>
      <div class="operation-row">
        <a-button key="again" style="margin-right: 16px" @click="refresh">
          {{ translate('exception.result.404.retry') }}
        </a-button>
        <a-button key="back" type="primary" @click="back">
          {{ translate('exception.result.404.back') }}
        </a-button>
      </div>
    </div>
  </div>
</template>

<script lang="ts">
  import { useRouter } from 'vue-router';
  import { HOME_ROUTE_NAME } from '@/router/constants';
  import { translate } from '@/locale';

  export default defineComponent({
    setup() {
      const router = useRouter();
      const back = () => {
        router.push({ name: HOME_ROUTE_NAME });
      };
      const refresh = () => {
        window.location.reload();
      };
      return {
        back,
        refresh,
        translate,
      };
    },
  });
</script>

<style scoped lang="less">
  .content {
    position: absolute;
    top: 40%;
    left: 47%;
    margin-left: -95px;
    margin-top: -121px;
    text-align: center;
  }
  .title {
    color: var(--color-text-2);
    font-size: 14px;
    line-height: 1.5715;
    text-align: center;
    padding-bottom: 20px;
  }
</style>
