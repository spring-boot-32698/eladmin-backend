<template>
  <div class="app-container">
    <!--工具栏-->
    <div class="head-container">
      <div v-if="crud.props.searchToggle">
        <el-input
          v-model="query.blurry"
          clearable
          size="small"
          :placeholder="$t('system.notice.searchByTitleContent')"
          style="width: 210px;"
          class="filter-item"
          @keyup.enter="crud.toQuery"
        />
        <el-select
          v-model="query.type"
          clearable
          size="small"
          :placeholder="$t('common.type')"
          class="filter-item"
          style="width: 100px;"
          @change="crud.toQuery"
        >
          <el-option :label="$t('common.notification')" value="NOTICE" />
          <el-option :label="$t('common.announcement')" value="ANNOUNCEMENT" />
        </el-select>
        <el-select
          v-model="query.level"
          clearable
          size="small"
          :placeholder="$t('common.level')"
          class="filter-item"
          style="width: 100px;"
          @change="crud.toQuery"
        >
          <el-option :label="$t('common.normal')" value="NORMAL" />
          <el-option :label="$t('common.important')" value="IMPORTANT" />
          <el-option :label="$t('common.urgent')" value="URGENT" />
        </el-select>
        <el-select
          v-model="query.status"
          clearable
          size="small"
          :placeholder="$t('common.status')"
          class="filter-item"
          style="width: 105px;"
          @change="crud.toQuery"
        >
          <el-option :label="$t('system.notice.draft')" value="DRAFT" />
          <el-option :label="$t('system.notice.published')" value="PUBLISHED" />
          <el-option :label="$t('system.notice.withdrawn')" value="REVOKED" />
        </el-select>
        <date-range-picker v-model="query.createTime" class="date-item" />
        <rrOperation />
      </div>
      <crudOperation :permission="permission" />
    </div>

    <!--新增/编辑通知公告弹窗-->
    <el-dialog
      append-to-body
      :close-on-click-modal="false"
      :before-close="crud.cancelCU"
      :model-value="crud.status.cu > 0"
      :title="crud.status.title"
      top="6vh"
      width="780px"
    >
      <el-form ref="form" :model="form" :rules="rules" size="small" label-width="84px">
        <el-form-item :label="$t('common.title')" prop="title">
          <el-input v-model.trim="form.title" :placeholder="$t('system.notice.enterNotificationAnnouncementTitle')" maxlength="150" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="$t('common.type')" prop="type">
              <el-radio-group v-model="form.type">
                <el-radio value="NOTICE">{{ $t('common.notification') }}</el-radio>
                <el-radio value="ANNOUNCEMENT">{{ $t('common.announcement') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('system.notice.importance')" prop="level">
              <el-select v-model="form.level" style="width: 100%;" :placeholder="$t('system.notice.selectImportance')">
                <el-option :label="$t('common.normal')" value="NORMAL" />
                <el-option :label="$t('common.important')" value="IMPORTANT" />
                <el-option :label="$t('common.urgent')" value="URGENT" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="$t('system.notice.audience')" prop="targetType">
          <el-radio-group v-model="form.targetType" @change="handleTargetTypeChange">
            <el-radio value="ALL">{{ $t('system.notice.allUsers') }}</el-radio>
            <el-radio value="USER">{{ $t('system.notice.specificUsers') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.targetType === 'USER'" :label="$t('system.notice.recipients2')" prop="targetUserIds">
          <el-select
            v-model="form.targetUserIds"
            multiple
            filterable
            remote
            reserve-keyword
            :loading="userSearchLoading"
            :remote-method="handleSearchUsers"
            style="width: 100%;"
            :placeholder="$t('system.notice.searchByUsernameNicknameSelect')"
          >
            <el-option
              v-for="item in userOptions"
              :key="item.id"
              :label="formatUserOption(item)"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('system.notice.content')" prop="content" style="margin-bottom: 0;">
          <div class="notice-editor-wrap">
            <wang-editor
              v-if="crud.status.cu > 0"
              v-model="form.content"
              :editor-height="300"
              @update:model-value="handleEditorInput"
            />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :disabled="crud.status.cu === 2 || savePublishLoading" link @click="crud.cancelCU">{{ $t('common.cancel') }}</el-button>
          <el-button
            :loading="crud.status.cu === 2"
            :disabled="savePublishLoading"
            :plain="canSaveAndPublish"
            type="primary"
            @click="crud.submitCU"
          >{{ $t('system.notice.saveDraft') }}</el-button>
          <el-button
            v-if="canSaveAndPublish"
            :loading="savePublishLoading"
            :disabled="crud.status.cu === 2"
            type="primary"
            @click="handleSaveAndPublish"
          >{{ $t('system.notice.savePublish') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!--预览弹窗-->
    <el-dialog
      v-model="previewVisible"
      :title="previewData ? previewData.title : $t('system.notice.notificationPreview')"
      width="680px"
      append-to-body
    >
      <div v-loading="previewLoading" class="notice-preview-box">
        <template v-if="previewData">
          <div class="preview-meta">
            <el-tag :type="previewData.type === 'ANNOUNCEMENT' ? 'primary' : 'info'" size="small" effect="plain">
              {{ typeLabel(previewData.type) }}
            </el-tag>
            <el-tag :type="levelTagType(previewData.level)" size="small" effect="plain">
              {{ levelLabel(previewData.level) }}
            </el-tag>
            <el-tag :type="statusTagType(previewData.status)" size="small" effect="plain">
              {{ statusLabel(previewData.status) }}
            </el-tag>
            <span class="meta-item">{{ $t('system.notice.audience2') }}{{ targetLabel(previewData) }}</span>
            <span class="meta-item">{{ $t('system.notice.publishedAt') }}{{ previewData.publishTime || '-' }}</span>
          </div>
          <div v-if="previewData.targetType === 'USER' && previewData.targetUsers && previewData.targetUsers.length" class="preview-receivers">
            <span class="receiver-label">{{ $t('system.notice.recipients') }}</span>
            <el-tag
              v-for="u in previewData.targetUsers"
              :key="u.id"
              size="small"
              type="info"
              effect="plain"
              class="receiver-tag"
            >
              {{ formatUserOption(u) }}
            </el-tag>
          </div>
          <div class="preview-content notice-rich-content" v-html="sanitizeRichHtml($tv(previewData.content))" />
        </template>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" size="small" @click="previewVisible = false">{{ $t('common.close') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!--已读用户明细弹窗-->
    <el-dialog
      v-model="readersVisible"
      :width="readersHistory ? '760px' : '680px'"
      append-to-body
      @closed="handleReadersClosed"
    >
      <template #header>
        <div class="readers-dialog-title">
          <span class="readers-title-main">{{ $t('system.notice.readBy') }}</span>
          <span v-if="readersNotice" class="readers-title-notice" :title="readersNotice.title">
            {{ $tv(readersNotice.title) }}
          </span>
          <span v-if="readersNotice && !readersHistory" class="readers-title-count">
            {{ readersHeaderCountText }}
          </span>
        </div>
      </template>
      <div class="readers-toolbar">
        <el-input
          v-model.trim="readersQuery.blurry"
          clearable
          size="small"
          :placeholder="$t('system.notice.searchByUsernameNickname')"
          style="width: 240px;"
          @keyup.enter="handleReadersSearch"
          @clear="handleReadersSearch"
        />
        <el-button size="small" type="primary" icon="Search" @click="handleReadersSearch">{{ $t('common.search') }}</el-button>
        <el-button size="small" icon="RefreshLeft" @click="resetReadersQuery">{{ $t('common.reset') }}</el-button>
        <el-checkbox v-model="readersHistory" @change="handleReadersSearch">{{ $t('system.notice.includePreviousReads') }}</el-checkbox>
      </div>
      <el-table
        v-loading="readersLoading"
        :data="readersList"
        max-height="380"
        :empty-text="$t('system.notice.noOneHasReadYet')"
        style="width: 100%;"
      >
        <el-table-column type="index" :index="getReaderRowIndex" :label="$t('common.no')" width="56" />
        <el-table-column :show-overflow-tooltip="true" prop="username" min-width="120" :label="$t('common.username')">
          <template #default="scope">
            {{ scope.row.username || (scope.row.userId ? $t('system.notice.userUserId', { userId: scope.row.userId }) : '-') }}
          </template>
        </el-table-column>
        <el-table-column :show-overflow-tooltip="true" prop="nickName" min-width="110" :label="$t('common.nickname')">
          <template #default="scope">
            {{ $tv(scope.row.nickName) || '-' }}
          </template>
        </el-table-column>
        <el-table-column :show-overflow-tooltip="true" prop="deptName" min-width="110" :label="$t('system.notice.department')">
          <template #default="scope">
            {{ $tv(scope.row.deptName) || '-' }}
          </template>
        </el-table-column>
        <el-table-column v-if="readersHistory" prop="publishVersion" width="85" :label="$t('system.notice.round')">
          <template #default="scope">{{ scope.row.publishVersion || $t('system.notice.initialVersion') }}</template>
        </el-table-column>
        <el-table-column :show-overflow-tooltip="true" prop="readTime" width="165" :label="$t('system.notice.readAt')">
          <template #default="scope">
            {{ scope.row.readTime || '-' }}
          </template>
        </el-table-column>
      </el-table>
      <div class="readers-pagination">
        <el-pagination
          background
          :total="readersTotal"
          :current-page="readersPage + 1"
          :page-size="readersSize"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="handleReadersSizeChange"
          @current-change="handleReadersPageChange"
        />
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" size="small" @click="readersVisible = false">{{ $t('common.close') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!--表格渲染-->
    <el-table
      ref="table"
      v-loading="crud.loading"
      :data="crud.data"
      style="width: 100%;"
      @selection-change="crud.selectionChangeHandler"
    >
      <el-table-column type="selection" width="48" :selectable="checkboxT" />
      <el-table-column type="index" :index="crud.getRowIndex" :label="$t('common.no')" width="54" />
      <el-table-column :show-overflow-tooltip="true" prop="title" min-width="180" :label="$t('common.title')">
        <template #default="scope">
          <span class="notice-title-link" @click="openPreview(scope.row.id)">
            {{ $tv(scope.row.title) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="type" width="72" :label="$t('common.type')" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.type === 'ANNOUNCEMENT' ? 'primary' : 'info'" size="small" effect="plain">
            {{ typeLabel(scope.row.type) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="level" width="72" :label="$t('common.level')" align="center">
        <template #default="scope">
          <el-tag :type="levelTagType(scope.row.level)" size="small" effect="plain">
            {{ levelLabel(scope.row.level) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column width="92" :label="$t('system.notice.audience')" align="center">
        <template #default="scope">
          <span>{{ targetLabel(scope.row) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="status" width="80" :label="$t('common.status')" align="center">
        <template #default="scope">
          <el-tag :type="statusTagType(scope.row.status)" size="small" effect="plain">
            {{ statusLabel(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="readCount" width="86" :label="$t('system.notice.reads')" align="center">
        <template #default="scope">
          <span
            v-if="scope.row.status !== 'DRAFT' || (scope.row.readCount || 0) > 0"
            :class="(scope.row.readCount || 0) > 0 ? 'read-count-link' : 'read-count-empty'"
            :title="$t('system.notice.clickViewUsersWhoHave')"
            @click.stop="openReadersDialog(scope.row)"
          >
            {{ formatReadCountText(scope.row) }}
          </span>
          <span v-else class="read-count-draft">
            {{ formatReadCountText(scope.row) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column :show-overflow-tooltip="true" prop="createBy" width="84" :label="$t('system.notice.createdBy')" />
      <el-table-column :show-overflow-tooltip="true" prop="publishTime" width="160" :label="$t('common.publishedAt')">
        <template #default="scope">
          {{ scope.row.publishTime || '-' }}
        </template>
      </el-table-column>
      <el-table-column
        v-if="checkPer(['notice:list', 'notice:edit', 'notice:del', 'notice:publish'])"
        :label="$t('common.actions')"
        width="248"
        align="center"
        fixed="right"
      >
        <template #default="scope">
          <div class="table-action-group">
            <el-button size="small" link icon="View" @click="openPreview(scope.row.id)">{{ $t('common.preview') }}</el-button>
            <el-popover
              v-if="scope.row.status !== 'PUBLISHED'"
              :ref="el => setPopoverRef('pub-' + scope.row.id, el)"
              v-permission="['notice:publish']"
              placement="top"
              popper-class="confirm-popover"
            >
              <div class="confirm-popover-body">
                <el-icon class="confirm-popover-icon"><WarningFilled /></el-icon>
                <span class="confirm-popover-msg">{{ $t('system.notice.publishPush') }}{{ $tv(scope.row.title) }}{{ $t('system.notice.now') }}</span>
              </div>
              <div class="confirm-popover-actions">
                <el-button size="small" @click="closePopover('pub-' + scope.row.id)">{{ $t('common.cancel') }}</el-button>
                <el-button
                  :loading="actionRowId === scope.row.id"
                  type="primary"
                  size="small"
                  @click="handlePublish(scope.row)"
                >
                  {{ $t('common.ok') }}
                </el-button>
              </div>
              <template #reference>
                <el-button size="small" link icon="Promotion">{{ $t('system.notice.publish') }}</el-button>
              </template>
            </el-popover>
            <el-popover
              v-else
              :ref="el => setPopoverRef('rev-' + scope.row.id, el)"
              v-permission="['notice:publish']"
              placement="top"
              popper-class="confirm-popover"
            >
              <div class="confirm-popover-body">
                <el-icon class="confirm-popover-icon"><WarningFilled /></el-icon>
                <span class="confirm-popover-msg">{{ $t('system.notice.withdrawNotification') }}{{ $tv(scope.row.title) }}{{ $t('system.notice.usersWillNoLongerSee') }}</span>
              </div>
              <div class="confirm-popover-actions">
                <el-button size="small" @click="closePopover('rev-' + scope.row.id)">{{ $t('common.cancel') }}</el-button>
                <el-button
                  :loading="actionRowId === scope.row.id"
                  type="primary"
                  size="small"
                  @click="handleRevoke(scope.row)"
                >
                  {{ $t('common.ok') }}
                </el-button>
              </div>
              <template #reference>
                <el-button size="small" link icon="RefreshLeft" style="color: #d97706;">{{ $t('system.notice.withdraw') }}</el-button>
              </template>
            </el-popover>
            <el-button
              v-permission="['notice:edit']"
              size="small"
              link
              icon="Edit"
              :disabled="scope.row.status === 'PUBLISHED'"
              @click="crud.toEdit(scope.row)"
            >{{ $t('common.edit2') }}</el-button>
            <el-popover
              :ref="el => setPopoverRef('del-' + scope.row.id, el)"
              v-permission="['notice:del']"
              placement="top"
              popper-class="confirm-popover"
            >
              <div class="confirm-popover-body">
                <el-icon class="confirm-popover-icon"><WarningFilled /></el-icon>
                <span class="confirm-popover-msg">{{ $t('system.notice.sureWantDeleteNotification') }}</span>
              </div>
              <div class="confirm-popover-actions">
                <el-button size="small" @click="closePopover('del-' + scope.row.id)">{{ $t('common.cancel') }}</el-button>
                <el-button
                  :loading="crud.dataStatus[crud.getDataId(scope.row)].delete === 2"
                  type="primary"
                  size="small"
                  @click="handleRowDelete(scope.row)"
                >
                  {{ $t('common.ok') }}
                </el-button>
              </div>
              <template #reference>
                <el-button
                  size="small"
                  link
                  icon="Delete"
                  :disabled="scope.row.status === 'PUBLISHED'"
                  :style="scope.row.status === 'PUBLISHED' ? '' : 'color: #f53f3f;'"
                >{{ $t('common.delete') }}</el-button>
              </template>
            </el-popover>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!--分页组件-->
    <pagination />
  </div>
</template>

<script>
import crudNotice, { createAndPublish, getDetail, getNoticeReaders, publishNotice, revokeNotice, searchNoticeUsers, updateAndPublish } from '@/api/system/notice'
import DateRangePicker from '@/components/DateRangePicker'
import WangEditor from '@/components/WangEditor/index'
import { hasRichTextContent, sanitizeRichHtml } from '@/utils/sanitizeHtml'
import CRUD, { presenter, header, form } from '@crud/crud'
import crudOperation from '@crud/CRUD.operation'
import pagination from '@crud/Pagination'
import rrOperation from '@crud/RR.operation'

import { t as $t } from '@/i18n'
const defaultForm = {
  id: null,
  title: null,
  type: 'NOTICE',
  level: 'NORMAL',
  content: '',
  targetType: 'ALL',
  targetUserIds: []
}

export default {
  name: 'Notice',
  components: { DateRangePicker, WangEditor, crudOperation, pagination, rrOperation },
  cruds() {
    return CRUD({
      title: $t('system.notice.notifications'),
      url: 'api/notices',
      sort: 'id,desc',
      crudMethod: { ...crudNotice }
    })
  },
  mixins: [presenter(), header(), form(defaultForm)],
  data() {
    const validateTargetUsers = (rule, value, callback) => {
      if (this.form.targetType === 'USER' && (!Array.isArray(value) || value.length === 0)) {
        callback(new Error($t('system.notice.selectAtLeastOneRecipient')))
      } else {
        callback()
      }
    }
    const validateContent = (rule, value, callback) => {
      if (!hasRichTextContent(value)) {
        callback(new Error($t('system.notice.enterContent')))
      } else {
        callback()
      }
    }
    return {
      userOptions: [],
      userSearchLoading: false,
      actionRowId: null,
      savePublishLoading: false,
      contentTouched: false,
      noticeEditRequest: 0,
      previewVisible: false,
      previewLoading: false,
      previewData: null,
      readersVisible: false,
      readersHistory: false,
      readersRequest: 0,
      readersLoading: false,
      readersNotice: null,
      readersList: [],
      readersTotal: 0,
      readersPage: 0,
      readersSize: 10,
      readersQuery: {
        blurry: ''
      },
      rules: {
        title: [
          { required: true, message: $t('system.notice.enterNotificationTitle'), trigger: 'blur' }
        ],
        type: [
          { required: true, message: $t('system.notice.selectNotificationType'), trigger: 'change' }
        ],
        level: [
          { required: true, message: $t('system.notice.selectImportance'), trigger: 'change' }
        ],
        targetType: [
          { required: true, message: $t('system.notice.selectAudience'), trigger: 'change' }
        ],
        targetUserIds: [
          { validator: validateTargetUsers, trigger: 'change' }
        ],
        content: [
          { required: true, validator: validateContent, trigger: 'change' }
        ]
      },
      permission: {
        add: ['notice:add'],
        edit: ['notice:edit'],
        del: ['notice:del']
      }
    }
  },
  computed: {
    canSaveAndPublish() {
      if (this.crud.status.edit > 0) {
        return this.checkPer(['notice:edit']) && this.checkPer(['notice:publish'])
      }
      return this.checkPer(['notice:add']) && this.checkPer(['notice:publish'])
    },
    readersHeaderCountText() {
      if (!this.readersNotice) {
        return ''
      }
      const read = this.readersNotice.readCount || 0
      if (this.readersNotice.targetType === 'USER') {
        return $t('system.notice.readReadP1', { read, p1: this.readersNotice.targetCount || 0 })
      }
      return $t('system.notice.readByRead', { read })
    }
  },
  created() {
    this.popoverRefs = {}
    this.crud.optShow = {
      add: true,
      edit: true,
      del: true,
      download: false,
      reset: true
    }
  },
  methods: {
    [CRUD.HOOK.beforeToAdd]() {
      this.noticeEditRequest += 1
      this.contentTouched = false
      this.form.targetUserIds = []
      this.loadUserOptions('')
      this.$nextTick(() => {
        if (this.$refs.form) {
          this.$refs.form.clearValidate()
        }
      })
    },
    [CRUD.HOOK.beforeToEdit](crud, row) {
      const requestId = ++this.noticeEditRequest
      this.contentTouched = false
      this.form.targetUserIds = Array.isArray(row && row.targetUserIdList) ? [...row.targetUserIdList] : []
      this.loadUserOptions('')
      if (row && row.id && row.targetType === 'USER') {
        // 列表已提供正文和接收人 ID，详情只用来补齐已选用户的显示名称。
        getDetail(row.id).then(detail => {
          if (detail && this.noticeEditRequest === requestId && this.crud.status.edit === CRUD.STATUS.PREPARED) {
            this.mergeUserOptions(detail.targetUsers)
          }
        }).catch(() => {})
      }
    },
    sanitizeRichHtml,
    handleEditorInput(val) {
      if (!this.contentTouched && !hasRichTextContent(val)) {
        return
      }
      this.contentTouched = true
      if (this.$refs.form) {
        this.$refs.form.validateField('content')
      }
    },
    [CRUD.HOOK.beforeSubmit]() {
      if (this.form.targetType !== 'USER') {
        this.form.targetUserIds = []
      }
    },
    checkboxT(row) {
      return row.status !== 'PUBLISHED'
    },
    typeLabel(type) {
      return type === 'ANNOUNCEMENT' ? $t('common.announcement') : $t('common.notification')
    },
    levelLabel(level) {
      if (level === 'URGENT') {
        return $t('common.urgent')
      }
      if (level === 'IMPORTANT') {
        return $t('common.important')
      }
      return $t('common.normal')
    },
    levelTagType(level) {
      if (level === 'URGENT') {
        return 'danger'
      }
      if (level === 'IMPORTANT') {
        return 'warning'
      }
      return 'info'
    },
    statusLabel(status) {
      if (status === 'PUBLISHED') {
        return $t('system.notice.published')
      }
      if (status === 'REVOKED') {
        return $t('system.notice.withdrawn')
      }
      return $t('system.notice.draft')
    },
    statusTagType(status) {
      if (status === 'PUBLISHED') {
        return 'success'
      }
      if (status === 'REVOKED') {
        return 'warning'
      }
      return 'info'
    },
    targetLabel(row) {
      if (!row) {
        return '-'
      }
      if (row.targetType === 'USER') {
        const cnt = row.targetCount || (Array.isArray(row.targetUserIdList) ? row.targetUserIdList.length : 0)
        return $t('system.notice.cntSpecificUserS', { cnt })
      }
      return $t('system.notice.allUsers')
    },
    formatUserOption(item) {
      if (!item) {
        return ''
      }
      const nick = item.nickName ? `（${item.nickName}）` : ''
      const dept = item.deptName ? ` - ${item.deptName}` : ''
      return `${item.username}${nick}${dept}`
    },
    handleTargetTypeChange(val) {
      if (val === 'USER' && this.userOptions.length === 0) {
        this.loadUserOptions('')
      }
      if (val === 'ALL') {
        this.form.targetUserIds = []
      }
    },
    handleSearchUsers(query) {
      this.loadUserOptions(query)
    },
    loadUserOptions(blurry) {
      this.userSearchLoading = true
      searchNoticeUsers(blurry).then(res => {
        this.userSearchLoading = false
        this.mergeUserOptions(res, !blurry)
      }).catch(() => {
        this.userSearchLoading = false
      })
    },
    mergeUserOptions(list, replace = false) {
      const next = Array.isArray(list) ? list : []
      if (replace) {
        const selectedIds = new Set(Array.isArray(this.form.targetUserIds) ? this.form.targetUserIds : [])
        const preserved = this.userOptions.filter(opt => selectedIds.has(opt.id) && !next.some(n => n.id === opt.id))
        this.userOptions = [...preserved, ...next]
        return
      }
      const merged = [...this.userOptions]
      next.forEach(item => {
        if (item && item.id && !merged.some(existing => existing.id === item.id)) {
          merged.push(item)
        }
      })
      this.userOptions = merged
    },
    openPreview(id) {
      if (!id) {
        return
      }
      this.previewVisible = true
      this.previewLoading = true
      this.previewData = null
      getDetail(id).then(res => {
        this.previewData = res || null
        this.previewLoading = false
      }).catch(() => {
        this.previewLoading = false
      })
    },
    formatReadCountText(row) {
      if (!row) {
        return '0'
      }
      const read = row.readCount || 0
      if (row.targetType === 'USER') {
        return `${read} / ${row.targetCount || 0}`
      }
      return String(read)
    },
    openReadersDialog(row) {
      if (!row || !row.id) {
        return
      }
      this.readersNotice = row
      this.readersHistory = false
      this.readersQuery.blurry = ''
      this.readersPage = 0
      this.readersList = []
      this.readersTotal = 0
      this.readersVisible = true
      this.loadReadersList()
    },
    handleReadersSearch() {
      this.readersPage = 0
      this.loadReadersList()
    },
    resetReadersQuery() {
      this.readersHistory = false
      this.readersQuery.blurry = ''
      this.readersPage = 0
      this.loadReadersList()
    },
    handleReadersClosed() {
      this.readersRequest += 1
      this.readersLoading = false
      this.readersHistory = false
      this.readersQuery.blurry = ''
      this.readersList = []
      this.readersTotal = 0
      this.readersNotice = null
    },
    loadReadersList() {
      if (!this.readersNotice || !this.readersNotice.id) {
        return
      }
      const requestId = ++this.readersRequest
      this.readersLoading = true
      const blurry = this.readersQuery.blurry ? this.readersQuery.blurry.trim() : ''
      const params = {
        page: this.readersPage,
        size: this.readersSize,
        history: this.readersHistory
      }
      if (blurry) {
        params.blurry = blurry
      }
      getNoticeReaders(this.readersNotice.id, params).then(res => {
        if (requestId !== this.readersRequest) {
          return
        }
        this.readersList = Array.isArray(res && res.content) ? res.content : []
        const total = Number(res && res.totalElements) || 0
        this.readersTotal = total
        if (!blurry && !params.history && this.readersNotice && this.readersNotice.readCount !== total) {
          this.readersNotice.readCount = total
        }
        this.readersLoading = false
      }).catch(() => {
        if (requestId !== this.readersRequest) {
          return
        }
        this.readersList = []
        this.readersTotal = 0
        this.readersLoading = false
      })
    },
    handleReadersPageChange(val) {
      this.readersPage = val - 1
      this.loadReadersList()
    },
    handleReadersSizeChange(val) {
      this.readersSize = val
      this.readersPage = 0
      this.loadReadersList()
    },
    getReaderRowIndex(index) {
      return this.readersPage * this.readersSize + index + 1
    },
    handleSaveAndPublish() {
      if (this.savePublishLoading || this.crud.status.cu === 2 || !this.$refs.form) {
        return
      }
      this.contentTouched = true
      this.$refs.form.validate(valid => {
        if (!valid) {
          return
        }
        const isEdit = this.crud.status.edit > 0
        const payload = {
          id: isEdit ? this.form.id : null,
          title: this.form.title,
          type: this.form.type,
          level: this.form.level,
          content: this.form.content,
          targetType: this.form.targetType,
          targetUserIds: this.form.targetType === 'USER' && Array.isArray(this.form.targetUserIds)
            ? [...this.form.targetUserIds]
            : []
        }
        this.savePublishLoading = true
        const req = isEdit ? updateAndPublish(payload) : createAndPublish(payload)
        req.then(() => {
          this.savePublishLoading = false
          this.crud.cancelCU()
          this.$notify({
            title: $t('system.notice.publishedSuccessfully'),
            type: 'success',
            duration: 2500
          })
          this.crud.toQuery()
        }).catch(() => {
          this.savePublishLoading = false
        })
      })
    },
    setPopoverRef(key, el) {
      if (!this.popoverRefs) {
        this.popoverRefs = {}
      }
      if (el) {
        this.popoverRefs[key] = el
      } else {
        delete this.popoverRefs[key]
      }
    },
    closePopover(key) {
      const pop = this.popoverRefs && this.popoverRefs[key]
      if (!pop) return
      if (typeof pop.hide === 'function') {
        pop.hide()
      } else if (typeof pop.doClose === 'function') {
        pop.doClose()
      }
    },
    handlePublish(row) {
      if (!row || !row.id) {
        return
      }
      this.actionRowId = row.id
      publishNotice(row.id).then(() => {
        this.actionRowId = null
        this.closePopover('pub-' + row.id)
        this.$notify({
          title: $t('system.notice.publishedSuccessfully'),
          type: 'success',
          duration: 2500
        })
        this.crud.toQuery()
      }).catch(() => {
        this.actionRowId = null
      })
    },
    handleRevoke(row) {
      if (!row || !row.id) {
        return
      }
      this.actionRowId = row.id
      revokeNotice(row.id).then(() => {
        this.actionRowId = null
        this.closePopover('rev-' + row.id)
        this.$notify({
          title: $t('system.notice.withdrawnSuccessfully'),
          type: 'success',
          duration: 2500
        })
        this.crud.toQuery()
      }).catch(() => {
        this.actionRowId = null
      })
    },
    handleRowDelete(row) {
      this.closePopover('del-' + row.id)
      this.crud.doDelete(row)
    }
  }
}
</script>

<style lang="scss" scoped>
.notice-title-link {
  color: var(--theme-color, #1677ff);
  cursor: pointer;

  &:hover {
    text-decoration: underline;
  }
}

.read-count-link {
  cursor: pointer;
  color: var(--theme-color, #1677ff);
  border-bottom: 1px dashed currentColor;
  padding-bottom: 1px;
  font-variant-numeric: tabular-nums;
  transition: opacity 0.15s ease;

  &:hover {
    opacity: 0.8;
  }
}

.read-count-empty {
  cursor: pointer;
  font-size: 12.5px;
  color: #94a3b8;
  font-variant-numeric: tabular-nums;
  transition: color 0.15s ease;

  &:hover {
    color: var(--theme-color, #1677ff);
  }
}

.read-count-draft {
  color: #94a3b8;
  font-variant-numeric: tabular-nums;
}

.readers-dialog-title {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  padding-right: 28px;

  .readers-title-main {
    flex-shrink: 0;
    font-size: 16px;
    font-weight: 600;
    color: #1f2937;
  }

  .readers-title-notice {
    flex: 1;
    min-width: 0;
    font-size: 13px;
    color: #64748b;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .readers-title-count {
    flex-shrink: 0;
    font-size: 12px;
    font-weight: 500;
    color: var(--theme-color, #1677ff);
    background: #eff6ff;
    padding: 2px 8px;
    border-radius: 10px;
    font-variant-numeric: tabular-nums;
  }
}

.readers-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.readers-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.notice-preview-box {
  min-height: 80px;
}

.preview-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f2f5;

  .meta-item {
    font-size: 12.5px;
    color: #64748b;
  }
}

.preview-receivers {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  padding: 8px 10px;
  background: #f8fafc;
  border-radius: 6px;

  .receiver-label {
    font-size: 12.5px;
    color: #64748b;
  }
}

.preview-content {
  margin-top: 14px;
}

.notice-editor-wrap {
  width: 100%;
  line-height: normal;

  :deep(> div) {
    border-color: #dcdfe6 !important;
    border-radius: 6px;
    overflow: hidden;
  }

  :deep(.w-e-bar) {
    border-bottom-color: #ebeef5 !important;
  }
}

.notice-rich-content {
  font-size: 14px;
  line-height: 1.75;
  color: #1f2937;
  word-break: break-word;

  :deep(p) {
    margin: 0 0 10px;
    &:last-child {
      margin-bottom: 0;
    }
  }

  :deep(h1),
  :deep(h2),
  :deep(h3),
  :deep(h4) {
    margin: 14px 0 8px;
    font-weight: 600;
    color: #111827;
    line-height: 1.4;
  }

  :deep(ul),
  :deep(ol) {
    margin: 6px 0 10px;
    padding-left: 22px;
  }

  :deep(blockquote) {
    margin: 10px 0;
    padding: 8px 14px;
    border-left: 3px solid var(--theme-color, #1677ff);
    background: #f8fafc;
    color: #475569;
    border-radius: 0 6px 6px 0;
  }

  :deep(pre) {
    margin: 10px 0;
    padding: 12px 14px;
    background: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 6px;
    overflow-x: auto;
    font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
    font-size: 13px;
  }

  :deep(code) {
    padding: 2px 5px;
    background: #f1f5f9;
    border-radius: 4px;
    font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
    font-size: 12.5px;
  }

  :deep(pre code) {
    padding: 0;
    background: transparent;
  }

  :deep(table) {
    width: 100%;
    border-collapse: collapse;
    margin: 10px 0;
    font-size: 13px;
  }

  :deep(th),
  :deep(td) {
    border: 1px solid #e2e8f0;
    padding: 6px 10px;
    text-align: left;
  }

  :deep(th) {
    background: #f8fafc;
    font-weight: 600;
  }

  :deep(img) {
    max-width: 100%;
    height: auto;
    border-radius: 6px;
    display: inline-block;
    margin: 4px 0;
  }

  :deep(a) {
    color: var(--theme-color, #1677ff);
    text-decoration: underline;
  }
}
</style>
