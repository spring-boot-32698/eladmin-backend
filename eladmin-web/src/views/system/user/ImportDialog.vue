<template>
  <el-dialog
    v-model="dialogVisible"
    append-to-body
    :close-on-click-modal="false"
    :close-on-press-escape="!uploading"
    :show-close="!uploading"
    :title="$t('system.user.importDialog.importUsers')"
    width="540px"
    class="user-import-dialog"
    @closed="handleClosed"
  >
    <!-- 上传与配置视图 -->
    <div v-if="!importResult" class="import-body">
      <div class="template-strip">
        <div class="template-strip-left">
          <div class="template-icon">
            <el-icon><Document /></el-icon>
          </div>
          <div class="template-copy">
            <div class="template-title">{{ $t('system.user.importDialog.standardImportTemplate') }}</div>
            <div class="template-desc">{{ $t('system.user.importDialog.organizeDataAccordingTemplateHeader') }}</div>
          </div>
        </div>
        <el-button
          size="small"
          type="primary"
          plain
          icon="Download"
          :loading="templateLoading"
          @click="handleDownloadTemplate"
        >
          {{ $t('system.user.importDialog.downloadTemplate') }}
        </el-button>
      </div>

      <!-- 拖拽上传区 / 已选文件卡片 -->
      <el-upload
        ref="upload"
        class="import-uploader"
        :class="{ 'is-has-file': Boolean(selectedFile) }"
        action=""
        drag
        :auto-upload="false"
        :show-file-list="false"
        :disabled="uploading"
        accept=".xlsx,.xls"
        :on-change="handleFileChange"
      >
        <div v-if="!selectedFile" class="dropzone-inner">
          <div class="dropzone-icon-wrap">
            <el-icon><Upload /></el-icon>
          </div>
          <div class="dropzone-title">
            {{ $t('system.user.importDialog.dragExcelFileHere') }} <span class="dropzone-link">{{ $t('system.user.importDialog.clickChooseFile') }}</span>
          </div>
          <div class="dropzone-hint">{{ $t('system.user.importDialog.supportsXlsxXlsUp5') }}</div>
        </div>
        <div v-else class="selected-file-card" @click.stop>
          <div class="file-badge">
            <el-icon><Tickets /></el-icon>
          </div>
          <div class="file-meta">
            <div class="file-name" :title="selectedFile.name">{{ selectedFile.name }}</div>
            <div class="file-size">{{ formatFileSize(selectedFile.size) }}</div>
          </div>
          <div class="file-actions">
            <el-button
              link
              type="primary"
              size="small"
              :disabled="uploading"
              @click="triggerReselect"
            >
              {{ $t('system.user.importDialog.chooseAgain') }}
            </el-button>
            <el-button
              link
              type="danger"
              size="small"
              class="file-remove-btn"
              :disabled="uploading"
              @click="clearFile"
            >
              {{ $t('system.user.importDialog.remove') }}
            </el-button>
          </div>
        </div>
      </el-upload>

      <!-- 覆盖更新选项 -->
      <div class="import-option-box" :class="{ 'is-disabled': !canUpdate }">
        <el-checkbox v-model="updateSupport" :disabled="!canUpdate || uploading">
          <span class="option-label">{{ $t('system.user.importDialog.overwriteExistingUsers') }}</span>
        </el-checkbox>
        <div class="option-desc">
          <template v-if="canUpdate">
            {{ $t('system.user.importDialog.matchedByUsernameOnlyBasic') }}
          </template>
          <template v-else>
            {{ $t('system.user.importDialog.currentAccountNotAuthorizedEdit') }}
          </template>
        </div>
      </div>
    </div>

    <!-- 导入结果汇总视图 -->
    <div v-else class="import-result">
      <div
        class="result-banner"
        :class="importResult.failureCount === 0 ? 'is-success' : (successCount > 0 ? 'is-partial' : 'is-error')"
      >
        <el-icon class="result-banner-icon">
          <CircleCheck v-if="importResult.failureCount === 0" />
          <Warning v-else-if="successCount > 0" />
          <CircleClose v-else />
        </el-icon>
        <div class="result-banner-text">
          <div class="result-banner-title">{{ resultTitle }}</div>
          <div class="result-banner-sub">
            {{ $t('system.user.importDialog.parsed') }} {{ importResult.totalCount }} {{ $t('system.user.importDialog.validRecordSAdded') }} {{ importResult.createdCount }} {{ $t('system.user.importDialog.updated') }} {{ importResult.updatedCount }} {{ $t('system.user.importDialog.failed') }} {{ importResult.failureCount }} {{ $t('system.user.importDialog.text2') }}
          </div>
        </div>
      </div>

      <div class="result-metrics">
        <div class="metric-item">
          <span class="metric-label">{{ $t('common.addedSuccessfully') }}</span>
          <span class="metric-value is-created">{{ importResult.createdCount }}</span>
        </div>
        <div class="metric-item">
          <span class="metric-label">{{ $t('system.user.importDialog.overwriteUpdate') }}</span>
          <span class="metric-value is-updated">{{ importResult.updatedCount }}</span>
        </div>
        <div class="metric-item">
          <span class="metric-label">{{ $t('system.user.importDialog.importFailed') }}</span>
          <span class="metric-value" :class="{ 'is-failed': importResult.failureCount > 0 }">
            {{ importResult.failureCount }}
          </span>
        </div>
      </div>

      <div v-if="importResult.errors && importResult.errors.length > 0" class="error-list-wrap">
        <div class="error-list-header">{{ $t('system.user.importDialog.failureDetails') }} {{ importResult.errors.length }} {{ $t('system.user.importDialog.total') }}</div>
        <el-table
          :data="importResult.errors"
          size="small"
          border
          max-height="220"
          class="error-detail-table"
        >
          <el-table-column :label="$t('system.user.importDialog.row2')" width="76" align="center">
            <template #default="scope">
              {{ $t('system.user.importDialog.row') }} {{ scope.row.rowNum }} {{ $t('system.user.importDialog.text') }}
            </template>
          </el-table-column>
          <el-table-column :label="$t('common.username')" width="116" show-overflow-tooltip>
            <template #default="scope">
              {{ scope.row.username || '-' }}
            </template>
          </el-table-column>
          <el-table-column prop="reason" :label="$t('system.user.importDialog.reason')" min-width="200" show-overflow-tooltip />
        </el-table>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <template v-if="!importResult">
          <el-button size="small" :disabled="uploading" @click="dialogVisible = false">{{ $t('common.cancel') }}</el-button>
          <el-button
            size="small"
            type="primary"
            :disabled="!selectedFile"
            :loading="uploading"
            @click="handleSubmit"
          >
            {{ uploading ? $t('system.user.importDialog.importing') : $t('system.user.importDialog.startImport') }}
          </el-button>
        </template>
        <template v-else>
          <el-button size="small" @click="resetToUpload">{{ $t('system.user.importDialog.importMore') }}</el-button>
          <el-button size="small" type="primary" @click="dialogVisible = false">{{ $t('system.user.importDialog.done') }}</el-button>
        </template>
      </div>
    </template>
  </el-dialog>
</template>

<script>
import { downloadImportTemplate, importUsers } from '@/api/system/user'
import { downloadFile } from '@/utils/index'

import { t as $t } from '@/i18n'
const MAX_FILE_SIZE = 5 * 1024 * 1024
const VALID_EXTENSIONS = ['xlsx', 'xls']

export default {
  name: 'UserImportDialog',
  props: {
    visible: {
      type: Boolean,
      default: false
    },
    canUpdate: {
      type: Boolean,
      default: false
    }
  },
  emits: ['update:visible', 'success'],
  data() {
    return {
      selectedFile: null,
      updateSupport: false,
      templateLoading: false,
      uploading: false,
      importResult: null
    }
  },
  computed: {
    dialogVisible: {
      get() {
        return this.visible
      },
      set(val) {
        this.$emit('update:visible', val)
      }
    },
    successCount() {
      if (!this.importResult) {
        return 0
      }
      return (this.importResult.createdCount || 0) + (this.importResult.updatedCount || 0)
    },
    resultTitle() {
      if (!this.importResult) {
        return ''
      }
      if (this.importResult.failureCount === 0) {
        return $t('system.user.importDialog.allUsersImportedSuccessfully')
      }
      return this.successCount > 0 ? $t('system.user.importDialog.someUsersWereImportedSuccessfully') : $t('system.user.importDialog.importFailedFixIssuesListed')
    }
  },
  methods: {
    handleDownloadTemplate() {
      this.templateLoading = true
      downloadImportTemplate().then(res => {
        downloadFile(res, $t('system.user.importDialog.userImportTemplate'), 'xlsx')
      }).catch(() => {
        // 错误提示已由全局拦截器处理
      }).finally(() => {
        this.templateLoading = false
      })
    },
    handleFileChange(file) {
      const raw = file && file.raw
      if (!raw) {
        return
      }
      const ext = this.getExtension(raw.name)
      if (!VALID_EXTENSIONS.includes(ext)) {
        this.$message.warning($t('system.user.importDialog.onlyXlsxXlsExcelFiles'))
        this.clearUploadInput()
        return
      }
      if (raw.size > MAX_FILE_SIZE) {
        this.$message.warning($t('system.user.importDialog.importFileCannotExceed5'))
        this.clearUploadInput()
        return
      }
      this.selectedFile = raw
    },
    triggerReselect() {
      const input = this.$refs.upload && this.$refs.upload.$el.querySelector('input[type="file"]')
      if (input) {
        input.value = ''
        input.click()
      }
    },
    clearFile() {
      this.selectedFile = null
      this.clearUploadInput()
    },
    clearUploadInput() {
      if (this.$refs.upload) {
        this.$refs.upload.clearFiles()
      }
    },
    handleSubmit() {
      if (!this.selectedFile || this.uploading) {
        return
      }
      this.uploading = true
      const allowUpdate = this.canUpdate && this.updateSupport
      importUsers(this.selectedFile, allowUpdate).then(res => {
        this.importResult = res
        const imported = (res.createdCount || 0) + (res.updatedCount || 0)
        if (imported > 0) {
          this.$emit('success', res)
        }
      }).catch(() => {
        // 错误提示已由全局拦截器处理
      }).finally(() => {
        this.uploading = false
      })
    },
    resetToUpload() {
      this.importResult = null
      this.selectedFile = null
      this.clearUploadInput()
    },
    handleClosed() {
      this.importResult = null
      this.selectedFile = null
      this.updateSupport = false
      this.uploading = false
      this.clearUploadInput()
    },
    getExtension(name) {
      if (!name || name.indexOf('.') === -1) {
        return ''
      }
      return name.substring(name.lastIndexOf('.') + 1).toLowerCase()
    },
    formatFileSize(size) {
      if (!size) {
        return '0 B'
      }
      if (size < 1024) {
        return size + ' B'
      }
      if (size < 1024 * 1024) {
        return (size / 1024).toFixed(1) + ' KB'
      }
      return (size / (1024 * 1024)).toFixed(2) + ' MB'
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.import-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.template-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}

.template-strip-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.template-icon {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: var(--theme-color-light, #eff6ff);
  color: var(--theme-color, #1677ff);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  flex-shrink: 0;
}

.template-copy {
  min-width: 0;
}

.template-title {
  font-size: 13px;
  font-weight: 600;
  color: #1f2937;
  line-height: 1.4;
}

.template-desc {
  margin-top: 2px;
  font-size: 12px;
  color: #64748b;
  line-height: 1.4;
}

.import-uploader {
  width: 100%;

  :deep(.el-upload) {
    width: 100%;
    display: block;
  }

  :deep(.el-upload-dragger) {
    width: 100%;
    height: auto;
    min-height: 158px;
    border-radius: 8px;
    border: 1px dashed #cbd5e1;
    background: #fcfdff;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 24px 20px;
    transition: border-color 0.2s ease, background-color 0.2s ease;

    &:hover,
    &.is-dragover {
      border-color: var(--theme-color, #1677ff);
      background: var(--theme-color-light, #f0f7ff);
    }
  }

  &.is-has-file {
    :deep(.el-upload-dragger) {
      min-height: auto;
      padding: 14px 16px;
      border-style: solid;
      border-color: #dbe3ee;
      background: #ffffff;
      cursor: default;

      &:hover {
        border-color: #cbd5e1;
        background: #ffffff;
      }
    }
  }
}

.dropzone-inner {
  text-align: center;
}

.dropzone-icon-wrap {
  width: 44px;
  height: 44px;
  margin: 0 auto 10px;
  border-radius: 50%;
  background: var(--theme-color-light, #eff6ff);
  color: var(--theme-color, #1677ff);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.dropzone-title {
  font-size: 14px;
  color: #334155;
  line-height: 1.5;
}

.dropzone-link {
  color: var(--theme-color, #1677ff);
  font-weight: 500;
}

.dropzone-hint {
  margin-top: 6px;
  font-size: 12px;
  color: #94a3b8;
}

.selected-file-card {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 12px;
  text-align: left;
}

.file-badge {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  background: #ecfdf5;
  color: #16a34a;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
}

.file-meta {
  flex: 1;
  min-width: 0;
}

.file-name {
  font-size: 13px;
  font-weight: 600;
  color: #1f2937;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-size {
  margin-top: 2px;
  font-size: 12px;
  color: #64748b;
  font-variant-numeric: tabular-nums;
}

.file-actions {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.file-remove-btn {
  color: #ef4444;

  &:hover {
    color: #dc2626;
  }
}

.import-option-box {
  padding: 12px 14px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  background: #ffffff;

  &.is-disabled {
    background: #f8fafc;
  }
}

.option-label {
  font-size: 13px;
  font-weight: 500;
  color: #1f2937;
}

.option-desc {
  margin-top: 4px;
  padding-left: 24px;
  font-size: 12px;
  color: #64748b;
  line-height: 1.5;
}

.import-result {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.result-banner {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px 14px;
  border-radius: 8px;
  border: 1px solid transparent;

  > .result-banner-icon {
    font-size: 18px;
    margin-top: 1px;
    flex-shrink: 0;
  }

  &.is-success {
    background: #f0fdf4;
    border-color: #bbf7d0;

    > .result-banner-icon {
      color: #16a34a;
    }
  }

  &.is-partial {
    background: #fffbeb;
    border-color: #fde68a;

    > .result-banner-icon {
      color: #d97706;
    }
  }

  &.is-error {
    background: #fef2f2;
    border-color: #fecaca;

    > .result-banner-icon {
      color: #dc2626;
    }
  }
}

.result-banner-title {
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
}

.result-banner-sub {
  margin-top: 2px;
  font-size: 12px;
  color: #475569;
  font-variant-numeric: tabular-nums;
}

.result-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.metric-item {
  padding: 10px 12px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.metric-label {
  font-size: 12px;
  color: #64748b;
}

.metric-value {
  font-size: 20px;
  font-weight: 600;
  color: #64748b;
  font-variant-numeric: tabular-nums;

  &.is-created {
    color: #16a34a;
  }

  &.is-updated {
    color: var(--theme-color, #1677ff);
  }

  &.is-failed {
    color: #dc2626;
  }
}

.error-list-header {
  margin-bottom: 8px;
  font-size: 12px;
  font-weight: 600;
  color: #475569;
}

.error-detail-table {
  :deep(.cell) {
    font-size: 12px;
  }
}
</style>
