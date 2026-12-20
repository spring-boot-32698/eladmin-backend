<template>
  <el-tabs v-model="activeName" style="padding: 8px 20px 16px;">
    <el-tab-pane :label="$t('common.parameters2')" name="first">
      <Config />
    </el-tab-pane>
    <el-tab-pane :label="$t('tools.aliPay.paymentTest')" name="second">
      <ToPay />
    </el-tab-pane>
    <el-tab-pane :label="$t('common.guide')" name="third">
      <div class="alipay-guide">
        <el-alert
          type="info"
          :title="$t('tools.aliPay.configurePrivateKeyEncryptionKey')"
          :closable="false"
          show-icon
          class="guide-alert"
        >
          <template #default>
            <span class="guide-alert-text">
              {{ $t('tools.aliPay.backendProcessMustConfiguredWith') }}
              <code class="guide-code">ALIPAY_CREDENTIAL_KEY</code>
              {{ $t('tools.aliPay.defaultsReusing') }} <code class="guide-code">SMTP_CREDENTIAL_KEY</code>{{ $t('tools.aliPay.whenNotSetSeparatelyAfter') }}
            </span>
          </template>
        </el-alert>

        <div class="guide-section">
          <div class="guide-title">{{ $t('tools.aliPay.gatewayURLsEnvironments') }}</div>
          <el-table :data="gatewayRows" size="small" border class="guide-table">
            <el-table-column :label="$t('tools.aliPay.environment')" width="150">
              <template #default="{ row }">
                <el-tag :type="row.tagType" size="small">{{ row.label }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="$t('common.gatewayUrl')" min-width="310">
              <template #default="{ row }">
                <code class="guide-code">{{ row.gateway }}</code>
              </template>
            </el-table-column>
            <el-table-column prop="remark" :label="$t('common.description2')" min-width="250" />
          </el-table>
        </div>

        <div class="guide-section">
          <div class="guide-title">{{ $t('tools.aliPay.integrationNotes') }}</div>
          <div class="guide-card">
            <ul class="guide-list">
              <li>
                <span class="guide-label">{{ $t('tools.aliPay.sandbox') }}</span>
                <span>
                  {{ $t('tools.aliPay.go') }}
                  <a class="guide-link" href="https://open.alipay.com/develop/sandbox/app" target="_blank" rel="noopener noreferrer">{{ $t('tools.aliPay.alipayOpenPlatformSandboxConsole') }}</a>
                  {{ $t('tools.aliPay.getSandbox') }} <code class="guide-code">APPID</code>{{ $t('tools.aliPay.keysSandboxBuyerAccountSandbox') }}
                </span>
              </li>
              <li>
                <span class="guide-label">{{ $t('tools.aliPay.keys') }}</span>
                <span>
                  {{ $t('tools.aliPay.alipayPublicKeyMustPlatform') }}<strong>{{ $t('common.alipayPublicKey') }}</strong>{{ $t('tools.aliPay.notAppPublicKeyGenerated') }}
                </span>
              </li>
              <li>
                <span class="guide-label">{{ $t('tools.aliPay.partnerPid') }}</span>
                <span>
                  <code class="guide-code">sysServiceProviderId</code> {{ $t('tools.aliPay.optionalOnlyRequiredIsvPartner') }}
                </span>
              </li>
              <li>
                <span class="guide-label">{{ $t('tools.aliPay.aPIsCallbacks') }}</span>
                <span>
                  {{ $t('tools.aliPay.desktopMobileCall') }}
                  <code class="guide-code">POST /api/aliPay/toPayAsPC</code>
                  {{ $t('common.and') }}
                  <code class="guide-code">POST /api/aliPay/toPayAsWeb</code>
                  {{ $t('tools.aliPay.respectivelyNotifyEndpoint') }}
                  <code class="guide-code">POST /api/aliPay/notify</code>
                  {{ $t('tools.aliPay.mustPubliclyReachableProductionAfter') }} <code class="guide-code">app_id</code> {{ $t('tools.aliPay.idempotentlyCheckAmountPaymentStatus') }}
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
import ToPay from './toPay'

import { t as $t } from '@/i18n'
export default {
  name: 'AliPay',
  components: { Config, ToPay },
  data() {
    return {
      activeName: 'second',
      gatewayRows: [
        {
          label: $t('tools.aliPay.sandboxTesting'),
          tagType: 'success',
          gateway: 'https://openapi-sandbox.dl.alipaydev.com/gateway.do',
          remark: $t('tools.aliPay.useCredentialsIssuedByOpen')
        },
        {
          label: $t('tools.aliPay.production'),
          tagType: 'primary',
          gateway: 'https://openapi.alipay.com/gateway.do',
          remark: $t('tools.aliPay.onlyProductionAppsThatHave')
        }
      ]
    }
  }
}
</script>

<style scoped>
.alipay-guide {
  max-width: 960px;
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

.guide-link {
  color: #1677ff;
  text-decoration: underline;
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
