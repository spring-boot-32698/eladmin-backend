<template>
  <el-tabs v-model="activeName" style="padding: 8px 20px 16px;">
    <el-tab-pane :label="$t('tools.email.emailConfig')" name="first">
      <Config />
    </el-tab-pane>
    <el-tab-pane :label="$t('common.sendEmail')" name="second">
      <Send />
    </el-tab-pane>
    <el-tab-pane :label="$t('common.guide')" name="third">
      <div class="email-guide">
        <el-alert
          type="info"
          :title="$t('tools.email.configureEncryptionKeyBeforeEnabling')"
          :closable="false"
          show-icon
          class="guide-alert"
        >
          <template #default>
            <span class="guide-alert-text">
              {{ $t('tools.email.backendProcessEnvironmentMustProvide') }}
              <code class="guide-code">SMTP_CREDENTIAL_KEY</code>
              {{ $t('tools.email.afterSavingSmtpPasswordAuthorization') }}
            </span>
          </template>
        </el-alert>

        <div class="guide-section">
          <div class="guide-title">{{ $t('tools.email.encryptionPortQuickReference') }}</div>
          <el-table :data="protocolRows" size="small" border class="guide-table">
            <el-table-column :label="$t('common.encryption')" width="130">
              <template #default="{ row }">
                <el-tag :type="row.tagType" size="small">{{ row.label }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="$t('tools.email.commonPort')" width="100" align="center">
              <template #default="{ row }">
                <code class="guide-code">{{ row.port }}</code>
              </template>
            </el-table-column>
            <el-table-column prop="providers" :label="$t('tools.email.commonProviders')" min-width="240" />
            <el-table-column prop="remark" :label="$t('common.description2')" min-width="230" />
          </el-table>
        </div>

        <div class="guide-section">
          <div class="guide-title">{{ $t('tools.email.configurationSendingNotes') }}</div>
          <div class="guide-card">
            <ul class="guide-list">
              <li>
                <span class="guide-label">{{ $t('tools.email.senderHeader') }}</span>
                <span>
                  {{ $t('tools.email.senderNameSenderEmailCombined') }}
                  <code class="guide-code">{{ $t('tools.email.nameLtEmailGt') }}</code>
                  {{ $t('tools.email.asMail') }} <code class="guide-code">From</code> {{ $t('tools.email.header') }}
                </span>
              </li>
              <li>
                <span class="guide-label">{{ $t('tools.email.smtpAccount') }}</span>
                <span>
                  {{ $t('tools.email.leaveEmptyByDefaultSystem') }}<strong>{{ $t('tools.email.fullSenderEmail') }}</strong>{{ $t('tools.email.onlyFillServicesWithSeparate') }}
                </span>
              </li>
              <li>
                <span class="guide-label">{{ $t('tools.email.thirdPartyAuthorizationCode') }}</span>
                <span>
                  {{ $t('tools.email.qq163SimilarMailboxesEnable') }}<strong>{{ $t('tools.email.authorizationCode') }}</strong>{{ $t('tools.email.smtpPasswordNotWebmailLogin') }}
                </span>
              </li>
              <li>
                <span class="guide-label">{{ $t('tools.email.multipleRecipients') }}</span>
                <span>
                  {{ $t('tools.email.multipleRecipientAddressesCanSeparated') }}
                </span>
              </li>
            </ul>
          </div>
        </div>
      </div>
    </el-tab-pane>
  </el-tabs>
</template>

<script>
import Config from './config'
import Send from './send'

import { t as $t } from '@/i18n'
export default {
  name: 'Email',
  components: { Config, Send },
  data() {
    return {
      activeName: 'second',
      protocolRows: [
        {
          label: $t('tools.email.sslRecommended'),
          tagType: 'success',
          port: '465',
          providers: $t('tools.email.qqMail163MailAlibaba'),
          remark: $t('tools.email.implicitSslTlsConnectionPreferred')
        },
        {
          label: 'STARTTLS',
          tagType: 'primary',
          port: '587',
          providers: 'Gmail、Outlook / Microsoft 365、SendGrid、AWS SES',
          remark: $t('tools.email.plaintextHandshakeThenForcedUpgrade')
        },
        {
          label: $t('tools.email.none'),
          tagType: 'info',
          port: '25',
          providers: $t('tools.email.selfHostedSmtpRelayIntranet'),
          remark: $t('tools.email.onlyTrustedIntranetsNotRecommended')
        }
      ]
    }
  }
}
</script>

<style scoped>
.email-guide {
  max-width: 920px;
  padding: 8px 4px 16px;
}

.guide-alert {
  margin-bottom: 18px;
}

.guide-alert-text {
  font-size: 13px;
  line-height: 1.65;
  color: #334155;
}

.guide-section {
  margin-bottom: 18px;
}

.guide-section:last-child {
  margin-bottom: 0;
}

.guide-title {
  position: relative;
  padding-left: 10px;
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
  line-height: 20px;
}

.guide-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 3px;
  width: 3px;
  height: 14px;
  border-radius: 2px;
  background-color: #1677ff;
}

.guide-table {
  width: 100%;
}

.guide-card {
  background-color: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  padding: 14px 18px;
}

.guide-list {
  margin: 0;
  padding-left: 18px;
  color: #475569;
  font-size: 13px;
  line-height: 1.8;
}

.guide-list li + li {
  margin-top: 6px;
}

.guide-label {
  font-weight: 600;
  color: #1f2937;
}

.guide-code {
  display: inline-block;
  padding: 1px 6px;
  margin: 0 2px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  line-height: 1.4;
  color: #0f172a;
  background-color: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
}
</style>
