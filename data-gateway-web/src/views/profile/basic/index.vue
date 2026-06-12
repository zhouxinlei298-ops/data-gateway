<template>
  <div class="container">
    <a-space direction="vertical" :size="16" fill>
      <a-card class="general-card" :title="translate('basicProfile.title.form')">
        <template #extra>
          <a-space>
            <a-button>{{ translate('basicProfile.cancel') }}</a-button>
            <a-button type="primary">
              {{ translate('basicProfile.goBack') }}
            </a-button>
          </a-space>
        </template>
        <a-steps v-model:current="step" line-less class="steps">
          <a-step>{{ translate('basicProfile.steps.commit') }}</a-step>
          <a-step>{{ translate('basicProfile.steps.approval') }}</a-step>
          <a-step>{{ translate('basicProfile.steps.finish') }}</a-step>
        </a-steps>
      </a-card>
      <OperationLog />
    </a-space>
  </div>
</template>

<script lang="ts">
  import useLoading from '@/hooks/loading';
  import { queryProfileBasic, ProfileBasicRes } from '@/api/profile';
  import { translate } from '@/locale';
  import OperationLog from './components/operation-log.vue';

  export default defineComponent({
    components: {
      OperationLog,
    },
    setup() {
      const { loading, setLoading } = useLoading(true);
      const { loading: preLoading, setLoading: preSetLoading } = useLoading(true);
      const currentData = ref<ProfileBasicRes>({} as ProfileBasicRes);
      const preData = ref<ProfileBasicRes>({} as ProfileBasicRes);
      const step = ref(1);
      const fetchCurrentData = async () => {
        try {
          const { data } = await queryProfileBasic();
          currentData.value = data;
          step.value = 2;
        } catch (err) {
          // you can report use errorHandler or other
        } finally {
          setLoading(false);
        }
      };
      const fetchPreData = async () => {
        try {
          const { data } = await queryProfileBasic();
          preData.value = data;
        } catch (err) {
          // you can report use errorHandler or other
        } finally {
          preSetLoading(false);
        }
      };
      fetchCurrentData();
      fetchPreData();
      return {
        loading,
        preLoading,
        step,
        currentData,
        preData,
        translate,
      };
    },
  });
</script>

<style scoped lang="less">
  .container {
    padding: 0 20px 20px 20px;
  }

  .steps {
    max-width: 548px;
    margin: 0 auto 10px;
  }
</style>
