import globalComponents from '@/components';
import ArcoVue from '@arco-design/web-vue';
import ArcoVueIcon from '@arco-design/web-vue/es/icon';
import { createApp } from 'vue';
import App from './App.vue';
import directive from './directive';
import i18n from './locale';
import router from './router';
import store from './store';
import defaultSettings from '@/config/setting.config';
import { requestSecure } from '@sparkzxl/ui-components';
// Arco Design 完整样式
import '@arco-design/web-vue/dist/arco.css';
// 自定义样式
import '@/assets/style/index.less';
import 'virtual:svg-icons-register';
// 组件库样式（已排除 ArcoDesign 样式）
import '@sparkzxl/ui-components/dist/style.css';

// 性能监控 (仅在非开发环境启用)
if (import.meta.env.PROD) {
  import('@/utils/performance').then(({ initPerformanceMonitoring }) => {
    initPerformanceMonitoring({
      autoReport: false, // 生产环境可通过环境变量控制是否上报
    });
  });
}

// 初始化请求模块配置
requestSecure.init({
  baseUrl: import.meta.env.VITE_APP_BASE_API,
  tokenHeader: defaultSettings.tokenHeader,
  tokenType: 'Bearer',
  defaultTenantId: defaultSettings.tenantId,
  loginUrl: '/login',
  logoutUrl: '/api/oauth/logout',
  globalHeaders: {},
  timeout: 15000,
});

const app = createApp(App);

app.use(ArcoVue, {});
app.use(ArcoVueIcon);

app.use(router);
app.use(store);
app.use(i18n);
app.use(globalComponents);
app.use(directive);
app.mount('#app');
