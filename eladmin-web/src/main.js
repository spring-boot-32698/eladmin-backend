import { createApp } from 'vue'
import Cookies from 'js-cookie'
import 'normalize.css/normalize.css'

import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

// 数据字典
import dict from './components/Dict'

// 权限指令与方法
import checkPer from '@/utils/permission'
import permission from './components/Permission'

import './assets/styles/element-variables.scss'
// global css
import './assets/styles/index.scss'

import { i18n, getElementLocale, tv, tvCell } from './i18n'
import App from './App.vue'
import store from './store'
import router from './router/routers'

import setupIcons from './assets/icons'
import { setupTableScrollbar } from './utils/tableScrollbar'
import './router/index' // permission control

const app = createApp(App)

// 注册 Element Plus 全部图标，方便动态图标与模板直接使用
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

function normalizeElementSize(rawSize) {
  if (rawSize === 'large' || rawSize === 'default' || rawSize === 'small') {
    return rawSize
  }
  return 'default'
}

const initialElementSize = normalizeElementSize(Cookies.get('size') || 'default')
document.documentElement.dataset.size = initialElementSize

app.use(i18n)
app.config.globalProperties.$tv = tv
app.config.globalProperties.$tvCell = tvCell
app.use(store)
app.use(router)
app.use(setupIcons)
app.use(checkPer)
app.use(permission)
app.use(dict)
app.use(ElementPlus, {
  locale: getElementLocale(),
  size: initialElementSize
})

app.mount('#app')
setupTableScrollbar()
