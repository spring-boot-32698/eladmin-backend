<template>
  <el-form ref="form" :model="form" :rules="rules" style="margin-top: 6px;" size="small" label-width="110px">
    <el-form-item :label="$t('tools.aliPay.config.appId')" prop="appId">
      <el-input v-model="form.appId" :placeholder="$t('tools.aliPay.config.enterAlipayOpenPlatformApp')" style="width: 460px; max-width: 100%;" />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.aliPay.config.appIdCreatedOpenPlatform') }}</span>
    </el-form-item>
    <el-form-item :label="$t('common.gatewayUrl')" prop="gatewayUrl">
      <el-input
        v-model="form.gatewayUrl"
        placeholder="https://openapi-sandbox.dl.alipaydev.com/gateway.do"
        style="width: 460px; max-width: 100%;"
      />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.aliPay.config.sandboxGatewayByDefaultSwitch') }}</span>
    </el-form-item>
    <el-form-item :label="$t('tools.aliPay.config.appPrivateKey')" prop="privateKey" :required="!privateKeyConfigured">
      <el-input
        v-model="form.privateKey"
        type="password"
        autocomplete="new-password"
        :placeholder="privateKeyConfigured ? $t('tools.aliPay.config.encryptedLeaveEmptyKeepExisting') : $t('tools.aliPay.config.enterPkcs8Rsa2AppPrivate')"
        style="width: 460px; max-width: 100%;"
      />
      <span style="color: #9ca3af; margin-left: 10px;">{{ privateKeyConfigured ? $t('tools.aliPay.config.storedEncryptedLeaveEmptyKeep') : $t('tools.aliPay.config.pemHeadersFootersLineBreaks') }}</span>
    </el-form-item>
    <el-form-item :label="$t('common.alipayPublicKey')" prop="publicKey">
      <el-input
        v-model="form.publicKey"
        type="textarea"
        :rows="3"
        :placeholder="$t('tools.aliPay.config.pasteAlipayPublicKeyFrom')"
        style="width: 460px; max-width: 100%;"
      />
    </el-form-item>
    <el-form-item :label="$t('tools.aliPay.config.returnUrl2')" prop="returnUrl">
      <el-input v-model="form.returnUrl" :placeholder="$t('tools.aliPay.config.eGHttpsExampleCom2')" style="width: 460px; max-width: 100%;" />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.aliPay.config.pageBuyerRedirectedAfterPayment') }}</span>
    </el-form-item>
    <el-form-item :label="$t('tools.aliPay.config.notifyUrl2')" prop="notifyUrl">
      <el-input v-model="form.notifyUrl" :placeholder="$t('tools.aliPay.config.eGHttpsExampleCom')" style="width: 460px; max-width: 100%;" />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.aliPay.config.alipayServerAsynchronousNotificationEndpoint') }}</span>
    </el-form-item>
    <el-form-item :label="$t('tools.aliPay.config.partnerPid')" prop="sysServiceProviderId">
      <el-input v-model="form.sysServiceProviderId" :placeholder="$t('tools.aliPay.config.leaveEmptyNormalMerchants')" style="width: 460px; max-width: 100%;" />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.aliPay.config.onlyIsvPartnerCommissionIntegrations') }}</span>
    </el-form-item>
    <el-form-item label="">
      <el-button :loading="loading" size="small" type="primary" @click="doSubmit">{{ $t('common.saveConfig') }}</el-button>
    </el-form-item>
  </el-form>
</template>

<script>
import { get, update } from '@/api/tools/alipay'

import { t as $t } from '@/i18n'
const SANDBOX_GATEWAY = 'https://openapi-sandbox.dl.alipaydev.com/gateway.do'

export default {
  name: 'Config',
  data() {
    const validatePrivateKey = (rule, value, callback) => {
      if (!value && !this.privateKeyConfigured) {
        callback(new Error($t('tools.aliPay.config.enterAppPrivateKey')))
      } else {
        callback()
      }
    }
    const validateGatewayUrl = (rule, value, callback) => {
      const text = value === undefined || value === null ? '' : String(value).trim()
      if (!/^https:\/\/\S+/i.test(text)) {
        callback(new Error($t('tools.aliPay.config.gatewayUrlMustStartWith')))
        return
      }
      callback()
    }
    const validateHttpUrl = (label) => (rule, value, callback) => {
      const text = value === undefined || value === null ? '' : String(value).trim()
      if (!/^https?:\/\/\S+/i.test(text)) {
        callback(new Error(label + $t('tools.aliPay.config.mustStartWithHttpHttps')))
        return
      }
      callback()
    }
    return {
      loading: false,
      privateKeyConfigured: false,
      form: {
        appId: '',
        gatewayUrl: SANDBOX_GATEWAY,
        privateKey: '',
        publicKey: '',
        returnUrl: '',
        notifyUrl: '',
        sysServiceProviderId: '',
        signType: 'RSA2',
        charset: 'UTF-8',
        format: 'JSON'
      },
      rules: {
        appId: [
          { required: true, message: $t('tools.aliPay.config.enterAppId'), trigger: 'blur' }
        ],
        gatewayUrl: [
          { required: true, message: $t('tools.aliPay.config.gatewayUrlRequired'), trigger: 'blur' },
          { validator: validateGatewayUrl, trigger: 'blur' }
        ],
        privateKey: [
          { validator: validatePrivateKey, trigger: 'blur' }
        ],
        publicKey: [
          { required: true, message: $t('tools.aliPay.config.alipayPublicKeyRequired'), trigger: 'blur' }
        ],
        returnUrl: [
          { required: true, message: $t('tools.aliPay.config.returnUrlRequired'), trigger: 'blur' },
          { validator: validateHttpUrl($t('tools.aliPay.config.returnUrl')), trigger: 'blur' }
        ],
        notifyUrl: [
          { required: true, message: $t('tools.aliPay.config.notifyUrlRequired'), trigger: 'blur' },
          { validator: validateHttpUrl($t('tools.aliPay.config.notifyUrl')), trigger: 'blur' }
        ]
      }
    }
  },
  created() {
    this.init()
  },
  methods: {
    init() {
      get().then(res => {
        const data = res || {}
        const gateway = data.gatewayUrl || SANDBOX_GATEWAY
        this.privateKeyConfigured = Boolean(data.privateKeyConfigured)
        this.form = Object.assign(
          {
            appId: '',
            gatewayUrl: SANDBOX_GATEWAY,
            privateKey: '',
            publicKey: '',
            returnUrl: '',
            notifyUrl: '',
            sysServiceProviderId: '',
            signType: 'RSA2',
            charset: 'UTF-8',
            format: 'JSON'
          },
          data,
          { privateKey: '', gatewayUrl: gateway }
        )
      })
    },
    doSubmit() {
      this.$refs['form'].validate((valid) => {
        if (valid) {
          this.loading = true
          update(this.form).then(() => {
            this.$notify({
              title: $t('common.updatedSuccessfully2'),
              type: 'success',
              duration: 2500
            })
            this.loading = false
            this.init()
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
</style>
