<template>
  <div class="login-form-container">
    <div class="login-form-wrapper">
      <div class="login-form-header">管理用户登录</div>

      <a-spin class="login-form-spin" :loading="loading">
        <a-form ref="loginForm" :model="formData" size="medium" @submit="handleSubmit">
          <a-form-item
            field="username"
            :rules="[{ required: true, message: translate('login.form.userName.errMsg') }]"
            :validate-trigger="['change', 'blur']"
            hide-label
          >
            <a-input v-model="formData.username" placeholder="请输入帐号" class="form-input">
              <template #prefix>
                <icon-user />
              </template>
            </a-input>
          </a-form-item>

          <a-form-item
            field="password"
            :rules="[{ required: true, message: translate('login.form.password.errMsg') }]"
            :validate-trigger="['change', 'blur']"
            hide-label
          >
            <a-input-password v-model="formData.password" autocomplete="new-password" placeholder="请输入密码" class="form-input">
              <template #prefix>
                <icon-lock />
              </template>
            </a-input-password>
          </a-form-item>

          <a-form-item :wrapper-col-props="{ span: 24 }">
            <a-button v-debounce:click="200" class="login-submit-btn" size="medium" type="primary" html-type="submit" :loading="loading">
              登 录
            </a-button>
          </a-form-item>
          <a-form-item :wrapper-col-props="{ span: 24 }">
            <a-link @click="handleForgotPassword">忘记密码？</a-link>
          </a-form-item>
        </a-form>
      </a-spin>

      <!-- 错误提示 -->
      <a-alert v-if="errorMessage" type="error" class="login-error-alert" :closable="true" @close="errorMessage = ''">
        {{ errorMessage }}
      </a-alert>
    </div>
  </div>
</template>

<script lang="ts" setup>
  import { LoginData } from '@/api/login';
  import useLoading from '@/hooks/loading';
  import { useUserStore } from '@/store';
  import { Notification } from '@arco-design/web-vue';
  import { ValidatedError } from '@arco-design/web-vue/es/form/interface';
  import { translate } from '@/locale';
  import { useRouter } from 'vue-router';
  import { timeFix } from '@/utils/util';
  import { HOME_ROUTE_NAME } from '@/router/constants';

  const formData = ref({
    username: '',
    password: '',
    code: '',
  });
  const { loading, setLoading } = useLoading();
  const userStore = useUserStore();
  const router = useRouter();
  const errorMessage = ref('');

  const handleSubmit: any = async ({ errors, values }: { errors: Record<string, ValidatedError> | undefined; values: LoginData }) => {
    if (!errors) {
      setLoading(true);
      errorMessage.value = '';
      try {
        const loginData = {
          username: values.username,
          password: values.password,
        };
        await userStore.login(loginData);
        const { redirect, ...othersQuery } = router.currentRoute.value.query;
        const routeRedirect = redirect as string;
        const redirectPath = routeRedirect === undefined ? HOME_ROUTE_NAME : routeRedirect;
        await router.push({
          name: redirectPath,
          query: {
            ...othersQuery,
          },
        });
        Notification.success({
          title: timeFix(),
          content: translate('login.form.login.success'),
          duration: 2 * 1000,
          closable: true,
        });
      } catch (err) {
        errorMessage.value = (err as Error).message;
      } finally {
        setLoading(false);
      }
    }
  };

  /**
   * 处理忘记密码
   */
  const handleForgotPassword = () => {
    // TODO: 实现忘记密码功能，可以跳转到找回密码页面或弹出密码重置对话框
    console.log('忘记密码功能待实现');
  };
</script>

<style lang="less" scoped>
  .login-form-container {
    background-color: var(--color-bg-2);
    position: absolute;
    width: 460px;
    top: 50%;
    left: 73%;
    transform: translate(-50%, -50%);
    border-radius: 8px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  }

  .login-form-wrapper {
    position: relative;
    width: 100%;
    height: 350px;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    align-items: center;
  }

  .login-form-spin {
    padding-top: 30px;
    width: 350px;
  }

  .login-form-header {
    color: var(--color-text-2);
    font-weight: 600;
    font-size: 18px;
    text-align: center;
    padding-top: 30px;
  }

  .form-input {
    height: 45px;
    width: 100%;
  }

  .login-submit-btn {
    width: 100%;
  }

  .login-error-alert {
    position: absolute;
    bottom: 10px;
    left: 30px;
    right: 30px;
  }
</style>
