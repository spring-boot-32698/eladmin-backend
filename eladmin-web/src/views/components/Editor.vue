<template>
  <div class="app-container">
    <p class="warn-content">
      {{ $t('components.editor.richTextEditorBased') }}
      <el-link type="primary" href="https://www.wangeditor.com/v5/getting-started.html" target="_blank">wangEditor</el-link>
    </p>
    <el-row :gutter="10">
      <wang-editor v-model="editorContent" style="width: 100%; height: 500px; overflow-y: hidden;" />
    </el-row>
  </div>
</template>

<script>
import WangEditor from '@/components/WangEditor/index.vue'

import { t as $t } from '@/i18n'
export default {
  name: 'Editor',
  components: { WangEditor },
  data() {
    return {
      editorContent: $t('components.editor.moreHelpSeeOfficialDocumentation')
    }
  }
}
</script>
