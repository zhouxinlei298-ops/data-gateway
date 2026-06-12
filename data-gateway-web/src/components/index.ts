import { App } from 'vue';
import { use } from 'echarts/core';
import { CanvasRenderer } from 'echarts/renderers';
import { BarChart, LineChart, PieChart, RadarChart } from 'echarts/charts';
import { GridComponent, TooltipComponent, LegendComponent, DataZoomComponent, GraphicComponent } from 'echarts/components';

// 从组件库引入可复用组件（新迁移的组件）
import {
  SvgIcon,
  Number,
  Email,
  AceEditor,
  IconComponent,
  Chart,
  Breadcrumb,
  PTable,
  SelectDS,
  SelectTree,
  SelectAreaTree,
  TreeOrg,
  QueryForm as QueryFormBase,
  EditForm as EditFormBase,
  EditModal as EditModalBase,
  ArcoUpload,
  createDependenciesWrapper,
} from '@sparkzxl/ui-components';

// 应用特定的组件保留在项目中
import CustomUpload from './CustomUpload/index.vue';
import ImportModal from './ImportModal/index.vue';

use([
  CanvasRenderer,
  BarChart,
  LineChart,
  PieChart,
  RadarChart,
  GridComponent,
  TooltipComponent,
  LegendComponent,
  DataZoomComponent,
  GraphicComponent,
]);

// 使用工厂函数创建带依赖的包装组件

// EditForm 包装器（带所有组件）
const EditForm = createDependenciesWrapper({
  component: EditFormBase,
  name: 'EditForm',
  dependencies: {
    components: {
      customUpload: {
        component: CustomUpload,
        getProps: (field: any) => ({
          type: field.fileType,
          accept: field.fileAccept,
          limit: field.fileLimit ?? 1,
        }),
      },
    },
  },
  withSlots: true,
});
// 添加标记，用于区分包装版和原始版
(EditForm as any).isWrapped = true;

// QueryForm 包装器（带所有组件）
const QueryForm = createDependenciesWrapper({
  component: QueryFormBase,
  name: 'QueryForm',
  dependencies: {
    components: {},
  },
  withSlots: true,
});

// EditModal 包装器（传入包装后的 EditForm，支持依赖注入）
const EditModal = createDependenciesWrapper({
  component: EditModalBase,
  name: 'EditModal',
  dependencies: {
    formComponent: EditForm, // 使用包装后的 EditForm，包含 CustomUpload、ChunkUpload 等依赖
  },
  withSlots: true, // EditModal 需要支持插槽透传
});

export default {
  install(Vue: App) {
    // 从组件库注册的组件
    Vue.component('SvgIcon', SvgIcon);
    Vue.component('Number', Number);
    Vue.component('Email', Email);
    Vue.component('AceEditor', AceEditor);
    Vue.component('IconComponent', IconComponent);
    Vue.component('Chart', Chart);
    Vue.component('Breadcrumb', Breadcrumb);

    // 新迁移的组件
    Vue.component('PTable', PTable);
    Vue.component('SelectDS', SelectDS);
    Vue.component('SelectTree', SelectTree);
    Vue.component('SelectAreaTree', SelectAreaTree);
    Vue.component('TreeOrg', TreeOrg);
    Vue.component('QueryForm', QueryForm);
    Vue.component('EditForm', EditForm);
    Vue.component('EditModal', EditModal);
    Vue.component('ArcoUpload', ArcoUpload);

    // 应用特定的组件
    Vue.component('CIcon', IconComponent);
    Vue.component('CustomUpload', CustomUpload);
    Vue.component('ImportModal', ImportModal);
  },
};
