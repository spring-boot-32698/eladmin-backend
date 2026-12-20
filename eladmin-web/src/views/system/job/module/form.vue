<template>
  <el-dialog
    append-to-body
    :close-on-click-modal="false"
    :before-close="crud.cancelCU"
    :model-value="crud.status.cu > 0"
    :title="crud.status.title"
    width="500px"
  >
    <el-form
      ref="form"
      :model="form"
      :rules="rules"
      size="small"
      label-width="80px"
    >
      <el-form-item
        :label="$t('common.name')"
        prop="name"
      >
        <el-input
          v-model="form.name"
        />
      </el-form-item>
      <el-form-item :label="$t('common.jobCode')" prop="jobCode">
        <el-input v-model.trim="form.jobCode" maxlength="32" :placeholder="$t('system.job.module.form.eGHr')" />
      </el-form-item>
      <el-form-item
        :label="$t('common.sort')"
        prop="jobSort"
      >
        <el-input-number
          v-model.number="form.jobSort"
          :min="0"
          :max="999"
          controls-position="right"
          style="width: 100%;"
        />
      </el-form-item>
      <el-form-item
        v-if="form.pid !== 0"
        :label="$t('common.status')"
        prop="enabled"
      >
        <el-radio
          v-for="item in jobStatus"
          :key="item.id"
          v-model="form.enabled"
          :label="item.value === 'true'"
        >
          {{ item.label }}
        </el-radio>
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button
          link
          @click="crud.cancelCU"
        >
          {{ $t('common.cancel') }}
        </el-button>
        <el-button
          :loading="crud.status.cu === 2"
          type="primary"
          @click="crud.submitCU"
        >
          {{ $t('common.confirm') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script>
import { form } from '@crud/crud'

import { t as $t } from '@/i18n'
const defaultForm = {
  id: null,
  name: '',
  jobCode: '',
  jobSort: 999,
  enabled: true
}
export default {
  mixins: [form(defaultForm)],
  props: {
    jobStatus: {
      type: Array,
      required: true
    }
  },
  data() {
    return {
      rules: {
        name: [
          { required: true, message: $t('common.enterName'), trigger: 'blur' }
        ],
        jobCode: [
          { pattern: /^[A-Za-z][A-Za-z0-9_-]{0,31}$/, message: $t('system.job.module.form.startsWithLetterUp32'), trigger: 'blur' }
        ],
        jobSort: [
          { required: true, message: $t('common.enterSortNumber'), trigger: 'blur', type: 'number' }
        ]
      }
    }
  }
}
</script>

<style lang="scss" scoped>
 :deep(.el-input-number .el-input__inner) {
    text-align: left;
  }
</style>
