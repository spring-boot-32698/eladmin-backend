<template>
  <div style="display: inline-block;">
    <el-dialog v-model="dialog" :close-on-click-modal="false" :before-close="cancel" :title="title" append-to-body width="460px">
      <el-form ref="form" :model="form" :rules="rules" size="small" label-width="84px">
        <el-form-item :label="$t('system.user.center.updateEmail.newEmail')" prop="email">
          <div class="email-code-row">
            <el-input v-model="form.email" autocomplete="email" :placeholder="$t('system.user.center.updateEmail.enterNewEmailAddress')" />
            <el-button :loading="codeLoading" :disabled="isDisabled" size="small" class="code-btn" @click="sendCode">{{ buttonName }}</el-button>
          </div>
        </el-form-item>
        <el-form-item :label="$t('common.captcha')" prop="code">
          <el-input v-model="form.code" :placeholder="$t('system.user.center.updateEmail.enterEmailVerificationCode')" style="width: 100%;" />
        </el-form-item>
        <el-form-item :label="$t('system.user.center.updateEmail.currentPassword')" prop="pass">
          <el-input v-model="form.pass" type="password" show-password autocomplete="current-password" :placeholder="$t('system.user.center.updateEmail.enterCurrentLoginPassword')" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button link @click="cancel">{{ $t('common.cancel') }}</el-button>
          <el-button :loading="loading" type="primary" @click="doSubmit">{{ $t('common.confirm') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { useUserStore } from '@/store'
import { validEmail } from '@/utils/validate'
import { updateEmail } from '@/api/system/user'
import { resetEmail } from '@/api/system/code'
import { t as $t } from '@/i18n'
export default {
  props: {
    email: {
      type: String,
      default: ''
    }
  },
  data() {
    const validMail = (rule, value, callback) => {
      if (value === '' || value === null) {
        callback(new Error($t('system.user.center.updateEmail.newEmailRequired')))
      } else if (value === this.email) {
        callback(new Error($t('system.user.center.updateEmail.newEmailCannotSameAs')))
      } else if (validEmail(value)) {
        callback()
      } else {
        callback(new Error($t('system.user.center.updateEmail.invalidEmailFormat')))
      }
    }
    return {
      loading: false,
      dialog: false,
      title: $t('common.changeEmail'),
      form: { pass: '', email: '', code: '' },
      codeLoading: false,
      buttonName: $t('system.user.center.updateEmail.getCode'),
      isDisabled: false,
      time: 60,
      timer: null,
      rules: {
        pass: [
          { required: true, message: $t('system.user.center.updateEmail.currentPasswordRequired'), trigger: 'blur' }
        ],
        email: [
          { required: true, validator: validMail, trigger: 'blur' }
        ],
        code: [
          { required: true, message: $t('common.captchaRequired'), trigger: 'blur' }
        ]
      }
    }
  },
  beforeUnmount() {
    this.clearTimer()
  },
  methods: {
    cancel() {
      this.resetForm()
    },
    clearTimer() {
      if (this.timer) {
        window.clearInterval(this.timer)
        this.timer = null
      }
    },
    sendCode() {
      if (!this.$refs['form'] || this.codeLoading || this.isDisabled) {
        return
      }
      this.$refs['form'].validateField('email', valid => {
        if (!valid) {
          return
        }
        this.codeLoading = true
        this.buttonName = $t('system.user.center.updateEmail.sendingCode')
        resetEmail(this.form.email).then(() => {
          this.$message({
            showClose: true,
            message: $t('system.user.center.updateEmail.sentSuccessfullyCodeValid5'),
            type: 'success'
          })
          this.codeLoading = false
          this.isDisabled = true
          this.clearTimer()
          this.buttonName = this.time-- + $t('system.user.center.updateEmail.sUntilResend')
          this.timer = window.setInterval(() => {
            this.buttonName = this.time + $t('system.user.center.updateEmail.sUntilResend')
            --this.time
            if (this.time < 0) {
              this.buttonName = $t('system.user.center.updateEmail.resend')
              this.time = 60
              this.isDisabled = false
              this.clearTimer()
            }
          }, 1000)
        }).catch(() => {
          this.codeLoading = false
          this.buttonName = $t('system.user.center.updateEmail.getCode')
        })
      })
    },
    doSubmit() {
      this.$refs['form'].validate((valid) => {
        if (valid) {
          this.loading = true
          updateEmail(this.form).then(() => {
            this.loading = false
            this.resetForm()
            this.$notify({
              title: $t('system.user.center.updateEmail.emailChangedSuccessfully'),
              type: 'success',
              duration: 1500
            })
            useUserStore().GetInfo().then(() => {})
          }).catch(() => {
            this.loading = false
          })
        } else {
          return false
        }
      })
    },
    resetForm() {
      this.loading = false
      this.codeLoading = false
      this.dialog = false
      if (this.$refs['form']) {
        this.$refs['form'].resetFields()
      }
      this.clearTimer()
      this.time = 60
      this.buttonName = $t('system.user.center.updateEmail.getCode')
      this.isDisabled = false
      this.form = { pass: '', email: '', code: '' }
    }
  }
}
</script>

<style scoped>
.email-code-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
}

.code-btn {
  flex-shrink: 0;
}
</style>
