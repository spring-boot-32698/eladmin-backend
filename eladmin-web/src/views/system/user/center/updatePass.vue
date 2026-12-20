<template>
  <div style="display: inline-block">
    <el-dialog v-model="dialog" :close-on-click-modal="false" :before-close="cancel" :title="title" append-to-body width="460px">
      <el-form ref="form" :model="form" :rules="rules" size="small" label-width="84px">
        <el-form-item :label="$t('system.user.center.updatePass.oldPassword')" prop="oldPass">
          <el-input v-model="form.oldPass" type="password" show-password autocomplete="current-password" :placeholder="$t('system.user.center.updatePass.enterCurrentPassword')" style="width: 100%;" />
        </el-form-item>
        <el-form-item :label="$t('common.newPassword')" prop="newPass">
          <el-input v-model="form.newPass" type="password" show-password autocomplete="new-password" :placeholder="$t('system.user.center.updatePass.enterNewPassword620')" style="width: 100%;" />
        </el-form-item>
        <el-form-item :label="$t('system.user.center.updatePass.confirmPassword')" prop="confirmPass">
          <el-input v-model="form.confirmPass" type="password" show-password autocomplete="new-password" :placeholder="$t('system.user.center.updatePass.enterNewPasswordAgain')" style="width: 100%;" />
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
import { updatePass } from '@/api/system/user'
import { t as $t } from '@/i18n'
export default {
  data() {
    const confirmPass = (rule, value, callback) => {
      if (value) {
        if (this.form.newPass !== value) {
          callback(new Error($t('system.user.center.updatePass.twoPasswordsDoNotMatch')))
        } else {
          callback()
        }
      } else {
        callback(new Error($t('system.user.center.updatePass.enterPasswordAgain')))
      }
    }
    return {
      loading: false,
      dialog: false,
      title: $t('common.changePassword'),
      form: { oldPass: '', newPass: '', confirmPass: '' },
      rules: {
        oldPass: [
          { required: true, message: $t('system.user.center.updatePass.enterOldPassword'), trigger: 'blur' }
        ],
        newPass: [
          { required: true, message: $t('system.user.center.updatePass.enterNewPassword'), trigger: 'blur' },
          { min: 6, max: 20, message: $t('system.user.center.updatePass.lengthMust620Characters'), trigger: 'blur' }
        ],
        confirmPass: [
          { required: true, validator: confirmPass, trigger: 'blur' }
        ]
      }
    }
  },
  methods: {
    cancel() {
      this.resetForm()
    },
    doSubmit() {
      this.$refs['form'].validate((valid) => {
        if (valid) {
          this.loading = true
          updatePass(this.form).then(() => {
            this.resetForm()
            this.$notify({
              title: $t('system.user.center.updatePass.passwordChangedSuccessfullyLogAgain'),
              type: 'success',
              duration: 1500
            })
            setTimeout(() => {
              useUserStore().LogOut().catch(() => {}).finally(() => {
                location.reload() // 重新实例化 vue-router 对象
              })
            }, 1500)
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
      this.dialog = false
      if (this.$refs['form']) {
        this.$refs['form'].resetFields()
      }
      this.form = { oldPass: '', newPass: '', confirmPass: '' }
    }
  }
}
</script>

<style scoped>
</style>
