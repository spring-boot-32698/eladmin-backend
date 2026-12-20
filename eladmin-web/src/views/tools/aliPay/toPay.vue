<template>
  <div>
    <el-form ref="form" :model="form" :rules="rules" style="margin-top: 6px;" size="small" label-width="100px">
      <el-form-item :label="$t('tools.aliPay.toPay.productName')" prop="subject">
        <el-input v-model="form.subject" :placeholder="$t('tools.aliPay.toPay.eGTestOrder')" style="width: 420px; max-width: 100%;" />
      </el-form-item>
      <el-form-item :label="$t('tools.aliPay.toPay.price')" prop="totalAmount">
        <el-input v-model="form.totalAmount" :placeholder="$t('tools.aliPay.toPay.eG001')" style="width: 420px; max-width: 100%;" />
        <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.aliPay.toPay.allowedTestRange05000') }}</span>
      </el-form-item>
      <el-form-item :label="$t('tools.aliPay.toPay.productDescription')" prop="body">
        <el-input v-model="form.body" :placeholder="$t('tools.aliPay.toPay.enterProductDescription')" style="width: 420px; max-width: 100%;" :rows="6" type="textarea" />
      </el-form-item>
      <el-form-item label="">
        <el-button :loading="loading" size="small" type="primary" @click="doSubmit">{{ $t('tools.aliPay.toPay.pay') }}</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script>
import { toAliPay } from '@/api/tools/alipay'

import { t as $t } from '@/i18n'
export default {
  name: 'ToPay',
  data() {
    const validateAmount = (rule, value, callback) => {
      const text = value === undefined || value === null ? '' : String(value).trim()
      if (!/^\d+(\.\d{1,2})?$/.test(text)) {
        callback(new Error($t('tools.aliPay.toPay.enterValidAmountWithUp')))
        return
      }
      const num = Number(text)
      if (!Number.isFinite(num) || num <= 0 || num > 5000) {
        callback(new Error($t('tools.aliPay.toPay.testAmountMustGreaterThan')))
        return
      }
      callback()
    }
    return {
      newWin: null,
      loading: false,
      form: { subject: '', totalAmount: '', body: '' },
      rules: {
        subject: [
          { required: true, message: $t('tools.aliPay.toPay.productNameRequired'), trigger: 'blur' }
        ],
        totalAmount: [
          { required: true, message: $t('tools.aliPay.toPay.priceRequired'), trigger: 'blur' },
          { validator: validateAmount, trigger: 'blur' }
        ],
        body: [
          { required: true, message: $t('tools.aliPay.toPay.productDescriptionRequired'), trigger: 'blur' }
        ]
      }
    }
  },
  methods: {
    closePendingWindow() {
      if (this.newWin && !this.newWin.closed) {
        this.newWin.close()
      }
      this.newWin = null
    },
    doSubmit() {
      this.$refs['form'].validate((valid) => {
        if (valid) {
          this.loading = true
          // 在用户点击事件同步栈中预开窗口，避免异步返回后被浏览器拦截
          this.newWin = window.open()
          const isMobile = /(Android|iPhone|iPad|iPod|iOS)/i.test(navigator.userAgent)
          const url = isMobile ? 'aliPay/toPayAsWeb' : 'aliPay/toPayAsPC'
          toAliPay(url, {
            subject: this.form.subject.trim(),
            totalAmount: String(this.form.totalAmount).trim(),
            body: this.form.body.trim()
          }).then(res => {
            this.loading = false
            if (res && this.newWin && !this.newWin.closed) {
              this.newWin.location.href = res
              this.newWin = null
            } else if (res) {
              this.newWin = null
              this.$message.warning($t('tools.aliPay.toPay.newWindowWasBlockedBy'))
              window.location.href = res
            } else {
              this.closePendingWindow()
            }
          }).catch(() => {
            this.loading = false
            this.closePendingWindow()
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
</style>
