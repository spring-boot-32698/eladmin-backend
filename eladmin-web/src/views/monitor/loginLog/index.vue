<template>
  <div class="app-container">
    <!--工具栏-->
    <div class="head-container">
      <div v-if="crud.props.searchToggle">
        <el-input
          v-model="query.blurry"
          clearable
          size="small"
          :placeholder="$t('monitor.loginLog.searchByUsernameIpLocation')"
          style="width: 230px;"
          class="filter-item"
          @keyup.enter="crud.toQuery"
        />
        <el-select
          v-model="query.status"
          clearable
          size="small"
          :placeholder="$t('common.loginStatus')"
          class="filter-item"
          style="width: 110px;"
          @change="crud.toQuery"
        >
          <el-option :label="$t('common.success')" :value="true" />
          <el-option :label="$t('common.failure')" :value="false" />
        </el-select>
        <date-range-picker v-model="query.createTime" class="date-item" />
        <rrOperation />
      </div>
      <crudOperation>
        <template #left>
          <el-button
            v-permission="['loginLog:del']"
            class="filter-item"
            type="danger"
            plain
            icon="Delete"
            size="small"
            :loading="crud.delAllLoading"
            @click="confirmClearAll"
          >
            {{ $t('common.clear') }}
          </el-button>
        </template>
        <template #right>
          <el-button
            v-permission="['loginLog:unlock']"
            class="filter-item"
            type="primary"
            plain
            icon="Unlock"
            size="small"
            :loading="unlockPromptLoading"
            @click="handleUnlockByInput"
          >
            {{ $t('monitor.loginLog.unlockAccount') }}
          </el-button>
        </template>
      </crudOperation>
    </div>

    <!--表格渲染-->
    <el-table
      ref="table"
      v-loading="crud.loading"
      :data="crud.data"
      style="width: 100%;"
    >
      <el-table-column type="index" :index="crud.getRowIndex" :label="$t('common.no')" width="64" />
      <el-table-column :show-overflow-tooltip="true" prop="username" min-width="115" :label="$t('common.username')">
        <template #default="scope">
          <div class="login-user-cell">
            <span>{{ scope.row.username || '-' }}</span>
            <el-tag v-if="scope.row.locked" type="danger" size="small" effect="plain">{{ $t('monitor.loginLog.locked') }}</el-tag>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="status" width="88" :label="$t('common.loginStatus')" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.status ? 'success' : 'danger'" size="small" effect="plain">
            {{ scope.row.status ? $t('common.success') : $t('common.failure') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :show-overflow-tooltip="true" prop="requestIp" width="128" :label="$t('common.loginIp')" />
      <el-table-column :show-overflow-tooltip="true" prop="address" min-width="150" :label="$t('common.loginLocation')">
        <template #default="scope">
          {{ scope.row.address || '-' }}
        </template>
      </el-table-column>
      <el-table-column :show-overflow-tooltip="true" prop="browser" min-width="140" :label="$t('common.browser')" />
      <el-table-column :show-overflow-tooltip="true" prop="os" min-width="145" :label="$t('common.os')" />
      <el-table-column :show-overflow-tooltip="true" prop="msg" min-width="130" :label="$t('common.message')" />
      <el-table-column :show-overflow-tooltip="true" prop="createTime" width="166" :label="$t('common.loginTime')" />
      <el-table-column
        v-if="checkPer(['loginLog:unlock'])"
        :label="$t('common.actions')"
        width="88"
        align="center"
        fixed="right"
      >
        <template #default="scope">
          <el-popover
            v-if="scope.row.locked"
            :ref="el => setPopoverRef('unlock-' + scope.row.id, el)"
            placement="top"
            popper-class="confirm-popover"
          >
            <div class="confirm-popover-body">
              <el-icon class="confirm-popover-icon"><WarningFilled /></el-icon>
              <span class="confirm-popover-msg">{{ $t('monitor.loginLog.unlockLoginLockAccount') }}{{ scope.row.username }}{{ $t('monitor.loginLog.text') }}</span>
            </div>
            <div class="confirm-popover-actions">
              <el-button size="small" @click="closePopover('unlock-' + scope.row.id)">{{ $t('common.cancel') }}</el-button>
              <el-button
                :loading="unlockingRowId === scope.row.id"
                type="primary"
                size="small"
                @click="handleRowUnlock(scope.row)"
              >
                {{ $t('common.ok') }}
              </el-button>
            </div>
            <template #reference>
              <el-button size="small" link icon="Unlock">{{ $t('monitor.loginLog.unlock') }}</el-button>
            </template>
          </el-popover>
          <el-button v-else size="small" link icon="Unlock" disabled>{{ $t('monitor.loginLog.unlock') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!--分页组件-->
    <pagination />
  </div>
</template>

<script>
import { clearAll, unlockAccount } from '@/api/monitor/loginLog'
import DateRangePicker from '@/components/DateRangePicker'
import CRUD, { presenter, header } from '@crud/crud'
import crudOperation from '@crud/CRUD.operation'
import pagination from '@crud/Pagination'
import rrOperation from '@crud/RR.operation'

import { t as $t } from '@/i18n'
export default {
  name: 'LoginLog',
  components: { DateRangePicker, crudOperation, pagination, rrOperation },
  cruds() {
    return CRUD({
      title: $t('common.loginLogs'),
      url: 'api/login-logs',
      sort: 'id,desc'
    })
  },
  mixins: [presenter(), header()],
  data() {
    return {
      unlockingRowId: null,
      unlockPromptLoading: false
    }
  },
  created() {
    this.popoverRefs = {}
    this.crud.optShow = {
      add: false,
      edit: false,
      del: false,
      download: true,
      reset: true
    }
  },
  methods: {
    setPopoverRef(key, el) {
      if (!this.popoverRefs) this.popoverRefs = {}
      if (el) {
        this.popoverRefs[key] = el
      } else {
        delete this.popoverRefs[key]
      }
    },
    closePopover(key) {
      const pop = this.popoverRefs && this.popoverRefs[key]
      if (!pop) return
      if (typeof pop.hide === 'function') pop.hide()
      else if (typeof pop.doClose === 'function') pop.doClose()
    },
    confirmClearAll() {
      this.$confirm($t('monitor.loginLog.sureWantClearAllLogin'), $t('common.notice'), {
        confirmButtonText: $t('common.ok'),
        cancelButtonText: $t('common.cancel'),
        type: 'warning'
      }).then(() => {
        this.crud.delAllLoading = true
        clearAll().then(() => {
          this.crud.delAllLoading = false
          this.crud.dleChangePage(1)
          this.$notify({
            title: $t('monitor.loginLog.clearedSuccessfully'),
            type: 'success',
            duration: 2500
          })
          this.crud.toQuery()
        }).catch(() => {
          this.crud.delAllLoading = false
        })
      }).catch(() => {})
    },
    handleRowUnlock(row) {
      if (!row || !row.username) {
        return
      }
      this.unlockingRowId = row.id
      unlockAccount(row.username).then(() => {
        this.unlockingRowId = null
        this.closePopover('unlock-' + row.id)
        this.$notify({
          title: $t('monitor.loginLog.unlockedSuccessfully'),
          type: 'success',
          duration: 2500
        })
        this.crud.toQuery()
      }).catch(() => {
        this.unlockingRowId = null
      })
    },
    handleUnlockByInput() {
      this.$prompt($t('monitor.loginLog.enterUsernameUnlock'), $t('monitor.loginLog.unlockAccount'), {
        confirmButtonText: $t('common.ok'),
        cancelButtonText: $t('common.cancel'),
        inputPlaceholder: $t('monitor.loginLog.eGAdmin'),
        inputValidator: val => (val && val.trim().length > 0) || $t('common.enterUsername')
      }).then(({ value }) => {
        const username = value.trim()
        this.unlockPromptLoading = true
        unlockAccount(username).then(() => {
          this.unlockPromptLoading = false
          this.$notify({
            title: $t('monitor.loginLog.unlockedSuccessfully'),
            type: 'success',
            duration: 2500
          })
          this.crud.toQuery()
        }).catch(() => {
          this.unlockPromptLoading = false
        })
      }).catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
.login-user-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
</style>
