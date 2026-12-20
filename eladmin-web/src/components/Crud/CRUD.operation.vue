<template>
  <div class="crud-opts">
    <span class="crud-opts-left">
      <!--左侧插槽-->
      <slot name="left" />
      <el-button
        v-if="crud.optShow.add"
        v-permission="permission.add"
        class="filter-item"
        size="small"
        type="primary"
        plain
        icon="Plus"
        @click="crud.toAdd"
      >
        {{ $t('components.crud.crudOperation.add') }}
      </el-button>
      <el-button
        v-if="crud.optShow.edit"
        v-permission="permission.edit"
        class="filter-item"
        size="small"
        type="success"
        plain
        icon="Edit"
        :disabled="crud.selections.length !== 1"
        @click="crud.toEdit(crud.selections[0])"
      >
        {{ $t('common.edit') }}
      </el-button>
      <el-button
        v-if="crud.optShow.del"
        v-permission="permission.del"
        class="filter-item"
        type="danger"
        plain
        icon="Delete"
        size="small"
        :loading="crud.delAllLoading"
        :disabled="crud.selections.length === 0"
        @click="toDelete(crud.selections)"
      >
        {{ $t('common.delete') }}
      </el-button>
      <!--导出前插槽-->
      <slot name="beforeDownload" />
      <el-button
        v-if="crud.optShow.download"
        :loading="crud.downloadLoading"
        :disabled="!crud.loading && !crud.data.length"
        class="filter-item"
        size="small"
        type="warning"
        plain
        icon="Download"
        @click="crud.doExport"
      >{{ $t('common.export') }}</el-button>
      <!--右侧-->
      <slot name="right" />
    </span>
    <div class="crud-opts-right">
      <el-tooltip :content="crud.props.searchToggle ? $t('components.crud.crudOperation.hideSearch') : $t('components.crud.crudOperation.showSearch')" placement="top">
        <el-button
          size="small"
          circle
          icon="Search"
          @click="toggleSearch()"
        />
      </el-tooltip>
      <el-tooltip :content="$t('common.refresh')" placement="top">
        <el-button
          size="small"
          circle
          icon="Refresh"
          @click="crud.refresh()"
        />
      </el-tooltip>
      <el-popover
        placement="bottom-end"
        :width="170"
        trigger="click"
        popper-class="crud-columns-popover"
      >
        <template #reference>
          <span class="crud-columns-trigger">
            <el-tooltip :content="$t('components.crud.crudOperation.columns')" placement="top">
              <el-button
                size="small"
                circle
                icon="Grid"
              />
            </el-tooltip>
          </span>
        </template>
        <div class="crud-columns-header">
          <el-checkbox
            v-model="allColumnsSelected"
            :indeterminate="allColumnsSelectedIndeterminate"
            @change="handleCheckAllChange"
          >
            {{ $t('components.crud.crudOperation.selectAll') }}
          </el-checkbox>
        </div>
        <div class="crud-columns-list">
          <el-checkbox
            v-for="item in tableColumns"
            :key="item.property"
            v-model="item.visible"
            class="crud-column-item"
            @change="handleCheckedTableColumnsChange(item)"
          >
            {{ item.label }}
          </el-checkbox>
        </div>
      </el-popover>
    </div>
  </div>
</template>
<script>
import { markRaw } from 'vue'
import CRUD, { crud } from '@crud/crud'

import { t as $t } from '@/i18n'
export default {
  mixins: [crud()],
  props: {
    permission: {
      type: Object,
      default: () => ({})
    },
    hiddenColumns: {
      type: Array,
      default: () => []
    },
    ignoreColumns: {
      type: Array,
      default: () => []
    }
  },
  data() {
    return {
      tableColumns: [],
      allColumnsSelected: true,
      allColumnsSelectedIndeterminate: false,
      ignoreNextTableColumnsChange: false
    }
  },
  watch: {
    'crud.props.table'() {
      this.$nextTick(() => {
        this.initTableColumns()
      })
    }
  },
  created() {
    if (this.crud.props.searchToggle === undefined) {
      this.crud.updateProp('searchToggle', true)
    }
    this._columnConfigMap = new Map()
    this._initialOrder = []
  },
  methods: {
    getStoreColumns(table) {
      if (!table || !table.store || !table.store.states) return []
      const raw = table.store.states._columns || table.store.states.columns
      return (raw && 'value' in raw ? raw.value : raw) || []
    },
    initTableColumns() {
      const table = this.crud.getTable()
      if (!table) {
        this.tableColumns = []
        return
      }
      const allCols = this.getStoreColumns(table)
      const columnFilter = e => e && e.type === 'default' && e.property && this.ignoreColumns.indexOf(e.property) === -1
      const filtered = allCols.filter(columnFilter)
      this._columnConfigMap = new Map()
      this._initialOrder = allCols.map(c => c.id)

      const columns = []
      filtered.forEach(config => {
        this._columnConfigMap.set(config.property, markRaw(config))
        columns.push({
          property: config.property,
          label: config.label,
          visible: true
        })
      })
      this.tableColumns = columns

      let hiddenCount = 0
      this.tableColumns.forEach(column => {
        if (this.hiddenColumns.indexOf(column.property) !== -1) {
          column.visible = false
          this.updateColumnVisible(column)
          hiddenCount++
        }
      })
      if (hiddenCount > 0) {
        this.allColumnsSelected = false
        this.allColumnsSelectedIndeterminate = hiddenCount < this.tableColumns.length
      }
    },
    toDelete(datas) {
      this.$confirm($t('components.crud.crudOperation.sureWantDeleteLengthSelected', { length: datas.length }), $t('common.notice'), {
        confirmButtonText: $t('common.ok'),
        cancelButtonText: $t('common.cancel'),
        type: 'warning'
      }).then(() => {
        this.crud.doDelete(datas)
      }).catch(() => {})
    },
    handleCheckAllChange(val) {
      if (val === false) {
        this.allColumnsSelected = true
        return
      }
      this.tableColumns.forEach(column => {
        if (!column.visible) {
          column.visible = true
          this.updateColumnVisible(column)
        }
      })
      this.allColumnsSelected = val
      this.allColumnsSelectedIndeterminate = false
    },
    handleCheckedTableColumnsChange(item) {
      let totalCount = 0
      let selectedCount = 0
      this.tableColumns.forEach(column => {
        ++totalCount
        selectedCount += column.visible ? 1 : 0
      })
      if (selectedCount === 0) {
        this.crud.notify($t('components.crud.crudOperation.selectAtLeastOneColumn'), CRUD.NOTIFICATION_TYPE.WARNING)
        this.$nextTick(() => {
          item.visible = true
        })
        return
      }
      this.allColumnsSelected = selectedCount === totalCount
      this.allColumnsSelectedIndeterminate = selectedCount !== totalCount && selectedCount !== 0
      this.updateColumnVisible(item)
    },
    updateColumnVisible(item) {
      const table = this.crud.getTable()
      const columnConfig = this._columnConfigMap && this._columnConfigMap.get(item.property)
      if (!table || !table.store || !columnConfig) {
        return
      }
      if (item.visible) {
        const currentCols = this.getStoreColumns(table)
        const targetOriginIdx = this._initialOrder.indexOf(columnConfig.id)
        let insertIndex = currentCols.length
        for (let i = 0; i < currentCols.length; i++) {
          const curOriginIdx = this._initialOrder.indexOf(currentCols[i].id)
          if (curOriginIdx !== -1 && targetOriginIdx !== -1 && curOriginIdx > targetOriginIdx) {
            insertIndex = i
            break
          }
        }
        table.store.commit('insertColumn', columnConfig, null, insertIndex)
      } else {
        table.store.commit('removeColumn', columnConfig, null)
      }
      if (typeof table.doLayout === 'function') {
        this.$nextTick(() => table.doLayout())
      }
    },
    toggleSearch() {
      this.crud.props.searchToggle = !this.crud.props.searchToggle
    }
  }
}
</script>

<style>
  .crud-opts {
    padding: 4px 0 6px;
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
  }
  .crud-opts .crud-opts-left {
    display: inline-flex;
    align-items: center;
    flex-wrap: wrap;
    row-gap: 8px;
  }
  .crud-opts .crud-opts-left .filter-item {
    margin-bottom: 0;
  }
  .crud-opts .crud-opts-right {
    margin-left: auto;
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }
  .crud-opts .crud-opts-right .crud-columns-trigger {
    display: inline-flex;
  }
  .crud-opts .crud-opts-right .el-button {
    width: var(--app-control-height, 32px);
    height: var(--app-control-height, 32px);
    padding: 0;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: #4b5563;
    border-color: #e5e7eb;
  }
  .crud-columns-header {
    padding-bottom: 8px;
    margin-bottom: 8px;
    border-bottom: 1px solid #f0f2f5;
  }
  .crud-columns-list {
    display: flex;
    flex-direction: column;
    gap: 6px;
    max-height: 260px;
    overflow-y: auto;
  }
  .crud-column-item {
    margin-right: 0 !important;
  }
</style>
