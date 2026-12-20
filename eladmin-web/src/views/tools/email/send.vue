<template>
  <div>
    <el-form ref="form" :model="form" :rules="rules" style="margin-top: 6px;" size="small" label-width="100px">
      <el-form-item :label="$t('tools.email.send.subject')" prop="subject">
        <el-input v-model="form.subject" style="width: 560px; max-width: 100%;" :placeholder="$t('tools.email.send.enterSubjectRequired')" />
      </el-form-item>
      <el-form-item :label="$t('tools.email.send.recipients')" prop="tos">
        <el-input v-model="form.tos" style="width: 560px; max-width: 100%;" :placeholder="$t('tools.email.send.enterRecipientAddressesSeparateMultiple')" />
      </el-form-item>
      <el-form-item :label="$t('tools.email.send.content')" prop="content">
        <div class="editor">
          <wang-editor v-model="form.content" :editor-height="360" />
        </div>
      </el-form-item>
      <el-form-item label="">
        <el-button :loading="loading" size="small" type="primary" @click="doSubmit">{{ $t('common.sendEmail') }}</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script>
import { send } from '@/api/tools/email'
import WangEditor from '@/components/WangEditor/index'
import { validEmail } from '@/utils/validate'

import { t as $t } from '@/i18n'
/**
 * 解析并去重收件人邮箱列表（支持逗号/分号分隔）
 */
function parseRecipients(raw) {
  if (!raw) {
    return []
  }
  const items = String(raw)
    .split(/[,，;；]+/)
    .map(item => item.trim())
    .filter(Boolean)
  return Array.from(new Set(items))
}

/**
 * 判断富文本内容是否包含实际文本或图片等可见内容
 */
function hasEditorContent(html) {
  if (!html) {
    return false
  }
  if (/<img\b/i.test(html)) {
    return true
  }
  const text = String(html)
    .replace(/<[^>]*>/g, '')
    .replace(/&nbsp;/gi, ' ')
    .trim()
  return text.length > 0
}

export default {
  name: 'Send',
  components: { WangEditor },
  data() {
    const validateRecipients = (rule, value, callback) => {
      const recipients = parseRecipients(value)
      if (recipients.length === 0) {
        callback(new Error($t('tools.email.send.recipientsRequired')))
        return
      }
      const invalid = recipients.find(email => !validEmail(email))
      if (invalid) {
        callback(new Error($t('tools.email.send.invalidRecipientEmail') + invalid))
        return
      }
      callback()
    }
    const validateContent = (rule, value, callback) => {
      if (!hasEditorContent(value)) {
        callback(new Error($t('tools.email.send.contentRequired')))
        return
      }
      callback()
    }
    return {
      loading: false,
      form: { subject: '', tos: '', content: '' },
      rules: {
        subject: [
          { required: true, message: $t('tools.email.send.subjectRequired'), trigger: 'blur' }
        ],
        tos: [
          { validator: validateRecipients, trigger: 'blur' }
        ],
        content: [
          { validator: validateContent, trigger: 'change' }
        ]
      }
    }
  },
  methods: {
    doSubmit() {
      this.$refs['form'].validate((valid) => {
        if (valid) {
          this.loading = true
          send({
            subject: this.form.subject.trim(),
            tos: parseRecipients(this.form.tos),
            content: this.form.content
          }).then(() => {
            this.$notify({
              title: $t('tools.email.send.sentSuccessfully'),
              type: 'success',
              duration: 2500
            })
            this.loading = false
          }).catch(() => {
            this.loading = false
          })
        } else {
          return false
        }
      })
    }
  }
}
</script>

<style scoped>
  .editor {
    text-align: left;
    width: 730px;
    max-width: 100%;
  }
</style>
