<template>
  <el-form ref="form" :model="form" :rules="rules" style="margin-top: 6px;" size="small" label-width="110px">
    <el-form-item :label="$t('tools.email.config.senderEmail')" prop="fromUser">
      <el-input v-model="form.fromUser" :placeholder="$t('tools.email.config.eGExampleQqCom')" style="width: 420px; max-width: 100%;" />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.email.config.senderEmailAddressUsedSend') }}</span>
    </el-form-item>
    <el-form-item :label="$t('tools.email.config.senderName')" prop="user">
      <el-input v-model="form.user" :placeholder="$t('tools.email.config.enterSenderDisplayName')" style="width: 420px; max-width: 100%;" />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.email.config.senderDisplayNameSeenBy') }}</span>
    </el-form-item>
    <el-form-item :label="$t('tools.email.config.smtpAccount')" prop="authUser">
      <el-input v-model="form.authUser" :placeholder="$t('tools.email.config.leaveEmptyLogWithFull')" style="width: 420px; max-width: 100%;" />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.email.config.fillWhenSeparateLoginName') }}</span>
    </el-form-item>
    <el-form-item :label="$t('tools.email.config.smtpPassword')" prop="pass" :required="!passConfigured">
      <el-input
        v-model="form.pass"
        type="password"
        autocomplete="new-password"
        :placeholder="passConfigured ? $t('tools.email.config.configuredLeaveEmptyKeepSaved') : $t('tools.email.config.enterSmtpPasswordAuthorizationCode')"
        style="width: 420px; max-width: 100%;"
      />
      <span style="color: #9ca3af; margin-left: 10px;">{{ passConfigured ? $t('tools.email.config.credentialConfiguredLeaveEmptyKeep') : $t('tools.email.config.firstSetupEnterSmtpPassword') }}</span>
    </el-form-item>
    <el-form-item :label="$t('tools.email.config.smtpHost')" prop="host">
      <el-input v-model="form.host" :placeholder="$t('tools.email.config.eGSmtpQqCom')" style="width: 420px; max-width: 100%;" />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.email.config.smtpHostMailServer') }}</span>
    </el-form-item>
    <el-form-item :label="$t('common.encryption')" prop="securityType">
      <el-radio-group v-model="form.securityType" @change="handleSecurityChange">
        <el-radio-button value="SSL">{{ $t('tools.email.config.sslUsually465') }}</el-radio-button>
        <el-radio-button value="STARTTLS">{{ $t('tools.email.config.starttlsUsually587') }}</el-radio-button>
        <el-radio-button value="NONE">{{ $t('tools.email.config.noneUsually25') }}</el-radio-button>
      </el-radio-group>
    </el-form-item>
    <el-form-item :label="$t('tools.email.config.smtpPort')" prop="port">
      <el-input v-model="form.port" :placeholder="$t('tools.email.config.eG465')" style="width: 420px; max-width: 100%;" />
      <span style="color: #9ca3af; margin-left: 10px;">{{ $t('tools.email.config.mustInteger165535Matching') }}</span>
    </el-form-item>
    <el-form-item label="">
      <el-button :loading="loading" size="small" type="primary" @click="doSubmit">{{ $t('common.saveConfig') }}</el-button>
    </el-form-item>
  </el-form>
</template>

<script>
import { get, update } from '@/api/tools/email'

import { t as $t } from '@/i18n'
const DEFAULT_PORTS = {
  SSL: '465',
  STARTTLS: '587',
  NONE: '25'
}

export default {
  name: 'Config',
  data() {
    const validatePass = (rule, value, callback) => {
      if (!value && !this.passConfigured) {
        callback(new Error($t('tools.email.config.enterSmtpPasswordAuthorizationCode')))
      } else {
        callback()
      }
    }
    const validatePort = (rule, value, callback) => {
      const text = value === undefined || value === null ? '' : String(value).trim()
      if (!/^[1-9]\d*$/.test(text)) {
        callback(new Error($t('tools.email.config.smtpPortMustIntegerBetween')))
        return
      }
      const num = Number(text)
      if (num < 1 || num > 65535) {
        callback(new Error($t('tools.email.config.smtpPortMustIntegerBetween')))
        return
      }
      callback()
    }
    return {
      loading: false,
      passConfigured: false,
      form: {
        fromUser: '',
        user: '',
        authUser: '',
        pass: '',
        host: '',
        securityType: 'SSL',
        port: '465'
      },
      rules: {
        fromUser: [
          { required: true, message: $t('tools.email.config.enterSenderEmail'), trigger: 'blur' },
          { type: 'email', message: $t('common.enterValidEmailAddress'), trigger: 'blur' }
        ],
        user: [
          { required: true, message: $t('tools.email.config.enterSenderName'), trigger: 'blur' }
        ],
        pass: [
          { validator: validatePass, trigger: 'blur' }
        ],
        host: [
          { required: true, message: $t('tools.email.config.smtpHostRequired'), trigger: 'blur' }
        ],
        port: [
          { required: true, message: $t('tools.email.config.smtpPortRequired'), trigger: 'blur' },
          { validator: validatePort, trigger: 'blur' }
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
        this.passConfigured = Boolean(data.passConfigured)
        this.form = Object.assign(
          {
            fromUser: '',
            user: '',
            authUser: '',
            pass: '',
            host: '',
            securityType: 'SSL',
            port: '465'
          },
          data,
          {
            pass: '',
            securityType: data.securityType || 'SSL',
            port: data.port || '465'
          }
        )
      })
    },
    handleSecurityChange(mode) {
      const currentPort = String(this.form.port || '').trim()
      if (!currentPort || Object.values(DEFAULT_PORTS).includes(currentPort)) {
        this.form.port = DEFAULT_PORTS[mode] || '465'
      }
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
