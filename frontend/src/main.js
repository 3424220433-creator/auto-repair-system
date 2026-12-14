import { createApp } from 'vue'
import { watchEffect } from 'vue'
import App from './App.vue'
import router from './router/index.js'
import { i18n, message } from './i18n.js'
import '@fontsource/barlow-condensed/latin-500.css'
import './styles.css'

watchEffect(() => {
  const title = router.currentRoute.value.meta.title
  document.title = title ? message(title) + ' · REVLINE' : 'REVLINE · Auto Care'
})
createApp(App).use(i18n).use(router).mount('#app')
