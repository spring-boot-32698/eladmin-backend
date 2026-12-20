<template>
  <el-dropdown trigger="click" class="lang-select" @command="setLocale">
    <div class="lang-trigger" :title="$t('components.langSelect.switchLanguage')">
      <svg class="lang-icon" viewBox="0 0 24 24" aria-hidden="true">
        <path
          fill="currentColor"
          d="M12.87 15.07l-2.54-2.51.03-.03A17.52 17.52 0 0 0 14.07 6H17V4h-7V2H8v2H1v2h11.17C11.5 7.92 10.44 9.75 9 11.35 8.07 10.32 7.3 9.19 6.69 8h-2c.73 1.63 1.73 3.17 2.98 4.56l-5.09 5.02L4 19l5-5 3.11 3.11.76-2.04zM18.5 10h-2L12 22h2l1.12-3h4.75L21 22h2l-4.5-12zm-2.62 7l1.62-4.33L19.12 17h-3.24z"
        />
      </svg>
      <span v-if="showLabel" class="lang-label">{{ currentLabel }}</span>
    </div>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item v-for="item in languages" :key="item.value" :command="item.value" :disabled="item.value === locale">
          {{ item.label }}
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script>
import { LANGUAGES, getLocale, setLocale } from '@/i18n'

export default {
  name: 'LangSelect',
  props: {
    showLabel: { type: Boolean, default: false }
  },
  data() {
    return {
      languages: LANGUAGES.map(({ value, label }) => ({ value, label })),
      locale: getLocale()
    }
  },
  computed: {
    currentLabel() {
      return (this.languages.find(l => l.value === this.locale) || {}).label
    }
  },
  methods: {
    setLocale
  }
}
</script>

<style scoped>
.lang-select {
  height: 100%;
  color: inherit;
}
.lang-trigger {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 100%;
  cursor: pointer;
  outline: none;
}
.lang-icon {
  width: 18px;
  height: 18px;
}
.lang-label {
  font-size: 13px;
}
</style>
