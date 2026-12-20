<template>
  <div class="app-container">
    <!--工具栏-->
    <div class="head-container">
      <div v-if="crud.props.searchToggle">
        <!-- 搜索 -->
        <el-input v-model="query.blurry" clearable size="small" :placeholder="$t('system.menu.searchByTitlePermissionComponent')" style="width: 260px;" class="filter-item" @keyup.enter="crud.toQuery" />
        <el-select v-model="query.type" clearable size="small" :placeholder="$t('common.type')" style="width: 105px;" class="filter-item" @change="crud.toQuery">
          <el-option :value="0" :label="$t('common.directory')" />
          <el-option :value="1" :label="$t('common.menu')" />
          <el-option :value="2" :label="$t('common.button')" />
        </el-select>
        <date-range-picker v-model="query.createTime" class="date-item" />
        <rrOperation />
      </div>
      <el-alert
        v-if="!isAdmin"
        :title="$t('system.menu.menuStructurePermissionDefinitionsCan')"
        type="info"
        show-icon
        :closable="false"
        style="margin-bottom: 10px;"
      />
      <crudOperation :permission="isAdmin ? permission : readonlyPermission">
        <template #right>
          <el-button
            class="filter-item"
            size="small"
            plain
            icon="Sort"
            @click="toggleExpandAll"
          >{{ isExpandAll ? $t('common.collapseAll') : $t('common.expandAll') }}</el-button>
        </template>
      </crudOperation>
    </div>
    <!--表单渲染-->
    <el-dialog append-to-body :close-on-click-modal="false" :before-close="crud.cancelCU" :model-value="crud.status.cu > 0" :title="crud.status.title" width="600px">
      <el-form ref="form" :model="form" :rules="rules" size="small" label-width="80px">
        <el-row :gutter="16" style="display: flex; flex-wrap: wrap;">
          <el-col :span="24">
            <el-form-item :label="$t('system.menu.menuType')" prop="type">
              <el-radio-group v-model="form.type" size="small" @change="handleTypeOrFrameChange">
                <el-radio-button :value="0">{{ $t('common.directory') }}</el-radio-button>
                <el-radio-button :value="1">{{ $t('common.menu') }}</el-radio-button>
                <el-radio-button :value="2">{{ $t('common.button') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col v-if="form.type !== 2" :span="24">
            <el-form-item :label="$t('system.menu.menuIcon')" prop="icon">
              <el-popover
                placement="bottom-start"
                :width="480"
                trigger="click"
                @show="$refs['iconSelect'].reset()"
              >
                <IconSelect ref="iconSelect" @selected="selected" />
                <template #reference>
                  <el-input v-model="form.icon" style="width: 100%;" :placeholder="$t('system.menu.clickChooseIcon')" readonly>
                    <template #prefix>
                      <svg-icon v-if="form.icon" :icon-class="form.icon" class="el-input__icon" style="height: 32px;width: 16px;" />
                      <el-icon v-else class="el-input__icon"><Search /></el-icon>
                    </template>
                    <template v-if="form.icon" #suffix>
                      <el-icon class="el-input__icon menu-icon-clear" :title="$t('system.menu.clearIcon')" @click.stop="form.icon = ''"><CircleClose /></el-icon>
                    </template>
                  </el-input>
                </template>
              </el-popover>
            </el-form-item>
          </el-col>
          <el-col v-if="form.type !== 2" :span="12">
            <el-form-item :label="$t('system.menu.externalLink')" prop="iFrame">
              <el-radio-group v-model="form.iFrame" size="small" @change="handleTypeOrFrameChange">
                <el-radio-button :value="true">{{ $t('common.yes') }}</el-radio-button>
                <el-radio-button :value="false">{{ $t('common.no2') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col v-if="form.type !== 2" :span="12">
            <el-form-item :label="$t('system.menu.visible2')" prop="hidden">
              <el-radio-group v-model="form.hidden" size="small">
                <el-radio-button :value="false">{{ $t('common.yes') }}</el-radio-button>
                <el-radio-button :value="true">{{ $t('common.no2') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col v-if="form.type === 1 && !form.iFrame" :span="12">
            <el-form-item :label="$t('system.menu.cache2')" prop="cache">
              <el-radio-group v-model="form.cache" size="small">
                <el-radio-button :value="true">{{ $t('common.yes') }}</el-radio-button>
                <el-radio-button :value="false">{{ $t('common.no2') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col v-if="form.type === 1 && !form.iFrame" :span="12">
            <el-form-item :label="$t('system.menu.sort')" prop="menuSort">
              <el-input-number v-model.number="form.menuSort" :min="0" :max="999" controls-position="right" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="form.type === 0 || (form.type === 1 && form.iFrame) ? 24 : 12">
            <el-form-item :label="form.type === 2 ? $t('system.menu.buttonName') : $t('system.menu.menuTitle')" prop="title">
              <el-input v-model="form.title" :placeholder="form.type === 2 ? $t('system.menu.enterButtonName') : $t('system.menu.enterMenuTitle')" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.type === 2 || (form.type === 1 && !form.iFrame)" :span="12">
            <el-form-item :label="$t('system.menu.permission')" prop="permission">
              <el-input v-model="form.permission" :placeholder="$t('system.menu.eGUserList')" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.type !== 2" :span="12">
            <el-form-item :label="$t('system.menu.routePath')" prop="path">
              <el-input v-model="form.path" :placeholder="form.iFrame ? $t('system.menu.enterHttpHttpsLink') : $t('system.menu.enterRoutePath')" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.type === 0 || (form.type === 1 && form.iFrame) || form.type === 2" :span="12">
            <el-form-item :label="form.type === 2 ? $t('system.menu.sort2') : $t('system.menu.sort')" prop="menuSort">
              <el-input-number v-model.number="form.menuSort" :min="0" :max="999" controls-position="right" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.type === 1 && !form.iFrame" :span="12">
            <el-form-item :label="$t('system.menu.componentName')" prop="componentName">
              <el-input v-model="form.componentName" :placeholder="$t('system.menu.matchesNameFieldComponent')" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.type === 1 && !form.iFrame" :span="24">
            <el-form-item :label="$t('system.menu.componentPath')" prop="component">
              <el-input v-model="form.component" :placeholder="$t('system.menu.eGSystemUserIndex')" />
            </el-form-item>
          </el-col>
          <el-col :span="form.type === 2 ? 12 : 24">
            <el-form-item :label="$t('system.menu.parent')" prop="pid" style="margin-bottom: 0;">
              <el-tree-select
                v-model="form.pid"
                :data="superiorOptions"
                :props="{ value: 'id', label: data => $tv(data.label), children: 'children' }"
                node-key="id"
                :default-expanded-keys="[0]"
                check-strictly
                :clearable="false"
                style="width: 100%;"
                :placeholder="$t('common.selectParent')"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button link @click="crud.cancelCU">{{ $t('common.cancel') }}</el-button>
          <el-button :loading="crud.status.cu === 2" type="primary" @click="crud.submitCU">{{ $t('common.confirm') }}</el-button>
        </div>
      </template>
    </el-dialog>
    <!--表格渲染-->
    <el-table
      ref="table"
      v-loading="crud.loading"
      :data="crud.data"
      :tree-props="{ children: 'children', hasChildren: '_hasChildren' }"
      row-key="id"
      @expand-change="handleExpandChange"
      @select="crud.selectChange"
      @select-all="crud.selectAllChange"
      @selection-change="crud.selectionChangeHandler"
    >
      <el-table-column :selectable="() => isAdmin" type="selection" width="48" />
      <el-table-column :show-overflow-tooltip="true" :label="$t('system.menu.menuTitle')" min-width="180" prop="title" :formatter="$tvCell" />
      <el-table-column prop="type" :label="$t('common.type')" width="76" align="center">
        <template #default="scope">
          <el-tag size="small" :type="getMenuTypeTag(scope.row.type)">
            {{ getMenuTypeLabel(scope.row.type) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="icon" :label="$t('system.menu.icon')" align="center" width="64">
        <template #default="scope">
          <svg-icon v-if="scope.row.type !== 2 && scope.row.icon" :icon-class="scope.row.icon" />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="menuSort" width="66" align="center" :label="$t('common.sort')">
        <template #default="scope">
          {{ scope.row.menuSort }}
        </template>
      </el-table-column>
      <el-table-column :show-overflow-tooltip="true" prop="permission" min-width="130" :label="$t('system.menu.permission')">
        <template #default="scope">
          {{ scope.row.permission || '-' }}
        </template>
      </el-table-column>
      <el-table-column :show-overflow-tooltip="true" prop="component" min-width="160" :label="$t('system.menu.componentPath')">
        <template #default="scope">
          {{ scope.row.type === 1 && scope.row.component ? scope.row.component : '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="iFrame" align="center" :label="$t('system.menu.external')" width="68">
        <template #default="scope">
          <span v-if="scope.row.type === 2">-</span>
          <span v-else>{{ scope.row.iFrame ? $t('common.yes') : $t('common.no2') }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="cache" align="center" :label="$t('system.menu.cache')" width="68">
        <template #default="scope">
          <span v-if="scope.row.type !== 1 || scope.row.iFrame">-</span>
          <span v-else>{{ scope.row.cache ? $t('common.yes') : $t('common.no2') }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="hidden" align="center" :label="$t('system.menu.visible')" width="72">
        <template #default="scope">
          <span v-if="scope.row.type === 2">-</span>
          <el-tag v-else size="small" :type="scope.row.hidden ? 'info' : 'success'">
            {{ scope.row.hidden ? $t('system.menu.hidden') : $t('system.menu.shown') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :show-overflow-tooltip="true" prop="createTime" :label="$t('common.createdAt')" width="165" />
      <el-table-column v-if="isAdmin && checkPer(['menu:add','menu:edit','menu:del'])" :label="$t('common.actions')" width="216" align="center" fixed="right">
        <template #default="scope">
          <div class="menu-row-actions">
            <el-button
              v-if="scope.row.type !== 2"
              v-permission="permission.add"
              size="small"
              link
              type="primary"
              icon="Plus"
              class="menu-add-child-btn"
              @click.stop="handleAddChild(scope.row)"
            >{{ $t('common.addChild') }}</el-button>
            <udOperation
              :data="scope.row"
              :permission="permission"
              :msg="$t('common.sureWantDeleteChildNodes')"
            />
          </div>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script>
import crudMenu from '@/api/system/menu'
import IconSelect from '@/components/IconSelect/index.vue'
import CRUD, { presenter, header, form, crud } from '@crud/crud'
import rrOperation from '@crud/RR.operation.vue'
import crudOperation from '@crud/CRUD.operation.vue'
import udOperation from '@crud/UD.operation.vue'
import DateRangePicker from '@/components/DateRangePicker/index.vue'
import { useUserStore } from '@/store'

import { t as $t } from '@/i18n'
// crud交由presenter持有
const defaultForm = { id: null, title: null, menuSort: 999, path: null, component: null, componentName: null, iFrame: false, roles: [], pid: 0, icon: null, cache: false, hidden: false, type: 0, permission: null }
export default {
  name: 'Menu',
  components: { IconSelect, crudOperation, rrOperation, udOperation, DateRangePicker },
  cruds() {
    return CRUD({
      title: $t('common.menu'),
      url: 'api/menus',
      query: { blurry: '', type: null, createTime: null },
      crudMethod: { ...crudMenu }
    })
  },
  mixins: [presenter(), header(), form(defaultForm), crud()],
  data() {
    return {
      isExpandAll: false,
      expandedRowIds: [],
      pendingExpandParentId: null,
      autoExpandParentId: null,
      isSyncingExpand: false,
      fullMenuTree: [],
      permission: {
        add: ['menu:add'],
        edit: ['menu:edit'],
        del: ['menu:del']
      },
      readonlyPermission: {
        add: ['__DISABLED__'],
        edit: ['__DISABLED__'],
        del: ['__DISABLED__']
      },
      rules: {
        title: [
          { required: true, message: $t('system.menu.enterTitleButtonName'), trigger: 'blur' }
        ],
        path: [
          {
            validator: (rule, value, callback) => {
              if (this.form.type === 2) {
                callback()
                return
              }
              const trimmed = value ? value.trim() : ''
              if (!trimmed) {
                callback(new Error($t('system.menu.enterAddress')))
                return
              }
              if (this.form.iFrame && !/^https?:\/\//i.test(trimmed)) {
                callback(new Error($t('system.menu.externalLinksMustStartWith')))
                return
              }
              callback()
            },
            trigger: 'blur'
          }
        ],
        permission: [
          {
            validator: (rule, value, callback) => {
              const trimmed = value ? value.trim() : ''
              if (!trimmed) {
                callback()
                return
              }
              const lower = trimmed.toLowerCase()
              if (lower === 'admin' || lower === 'super_admin' || lower.startsWith('role_')) {
                callback(new Error($t('system.menu.permissionCannotUseReservedValue')))
                return
              }
              callback()
            },
            trigger: 'blur'
          }
        ]
      }
    }
  },
  computed: {
    user() {
      return useUserStore().user
    },
    isAdmin() {
      return Boolean(this.user && this.user.isAdmin) || this.checkRole(['super_admin'])
    },
    superiorOptions() {
      const excludeId = this.form && this.form.id != null ? this.form.id : null
      const filterNodes = nodes => {
        if (!Array.isArray(nodes)) {
          return []
        }
        const res = []
        nodes.forEach(item => {
          if (!item || item.type === 2 || (excludeId != null && item.id === excludeId)) {
            return
          }
          const copy = {
            id: item.id,
            label: item.label || item.title
          }
          const children = filterNodes(item.children)
          if (children.length > 0) {
            copy.children = children
          }
          res.push(copy)
        })
        return res
      }
      const root = { id: 0, label: $t('system.menu.topLevel') }
      const children = filterNodes(this.fullMenuTree)
      if (children.length > 0) {
        root.children = children
      }
      return [root]
    }
  },
  methods: {
    hasActiveFilter() {
      return Boolean(
        (this.query.blurry && this.query.blurry.trim()) ||
        (this.query.type !== null && this.query.type !== '' && this.query.type !== undefined) ||
        (Array.isArray(this.query.createTime) && this.query.createTime.length > 0)
      )
    },
    loadFullMenuTree() {
      crudMenu.getMenusFullTree().then(res => {
        this.fullMenuTree = Array.isArray(res) ? res : []
      }).catch(() => { })
    },
    getMenuTypeLabel(type) {
      if (type === 0) {
        return $t('common.directory')
      }
      if (type === 1) {
        return $t('common.menu')
      }
      return $t('common.button')
    },
    getMenuTypeTag(type) {
      if (type === 0) {
        return 'primary'
      }
      if (type === 1) {
        return 'success'
      }
      return 'info'
    },
    findAncestorPathIds(rows, targetId, trail = []) {
      if (!Array.isArray(rows) || targetId === null || targetId === undefined) {
        return []
      }
      for (let i = 0; i < rows.length; i++) {
        const row = rows[i]
        if (!row) continue
        const nextTrail = [...trail, row.id]
        if (row.id === targetId) {
          return nextTrail
        }
        const matched = this.findAncestorPathIds(row.children, targetId, nextTrail)
        if (matched.length > 0) {
          return matched
        }
      }
      return []
    },
    handleExpandChange(row, expanded) {
      this.crud.expandChangeHandler(row, expanded)
      if (this.isSyncingExpand || !row || row.id == null) {
        return
      }
      if (expanded) {
        if (!this.expandedRowIds.includes(row.id)) {
          this.expandedRowIds = [...this.expandedRowIds, row.id]
        }
      } else {
        this.isExpandAll = false
        this.expandedRowIds = this.expandedRowIds.filter(id => id !== row.id)
      }
    },
    toggleExpandAll() {
      this.isExpandAll = !this.isExpandAll
      if (!this.$refs.table) {
        return
      }
      const nextExpandedIds = []
      const walk = rows => {
        if (!Array.isArray(rows)) {
          return
        }
        rows.forEach(row => {
          if (row && Array.isArray(row.children) && row.children.length > 0) {
            if (this.isExpandAll) {
              nextExpandedIds.push(row.id)
            }
            this.$refs.table.toggleRowExpansion(row, this.isExpandAll)
            walk(row.children)
          }
        })
      }
      this.isSyncingExpand = true
      try {
        walk(this.crud.data)
      } finally {
        this.isSyncingExpand = false
      }
      this.expandedRowIds = nextExpandedIds
    },
    handleAddChild(row) {
      if (!row || row.type === 2) {
        return
      }
      this.crud.toAdd()
      this.$nextTick(() => {
        this.form.pid = row.id
        this.form.type = row.type === 0 ? 1 : 2
        if (this.$refs.form) {
          this.$refs.form.clearValidate()
        }
      })
    },
    handleTypeOrFrameChange() {
      this.$nextTick(() => {
        if (this.$refs.form) {
          this.$refs.form.clearValidate()
        }
      })
    },
    [CRUD.HOOK.beforeToAdd]() {
      if (this.fullMenuTree.length === 0) {
        this.loadFullMenuTree()
      }
    },
    [CRUD.HOOK.beforeToEdit](crud, form) {
      if (this.fullMenuTree.length === 0) {
        this.loadFullMenuTree()
      }
      form.type = form.type == null ? 0 : Number(form.type)
      form.iFrame = Boolean(form.iFrame)
      form.cache = Boolean(form.cache)
      form.hidden = Boolean(form.hidden)
      if (form.pid == null) {
        form.pid = 0
      }
    },
    [CRUD.HOOK.afterValidateCU](crud) {
      const f = crud.form
      f.title = f.title ? f.title.trim() : null
      f.path = f.path ? f.path.trim() : null
      f.component = f.component ? f.component.trim() : null
      f.componentName = f.componentName ? f.componentName.trim() : null
      f.permission = f.permission ? f.permission.trim() : null
      f.icon = f.icon ? f.icon.trim() : null
      if (f.type === 2) {
        f.icon = null
        f.path = null
        f.component = null
        f.componentName = null
        f.iFrame = false
        f.cache = false
        f.hidden = false
      } else if (f.type === 0) {
        f.permission = null
        f.component = null
        f.componentName = null
        f.cache = false
      } else if (f.iFrame) {
        f.permission = null
        f.component = null
        f.componentName = null
        f.cache = false
      }
      return true
    },
    [CRUD.HOOK.beforeSubmit]() {
      const pid = this.form.pid
      this.pendingExpandParentId = pid != null && pid !== 0 ? pid : null
      return true
    },
    [CRUD.HOOK.afterRefresh]() {
      const hasFilter = this.hasActiveFilter()
      if (!hasFilter) {
        this.fullMenuTree = Array.isArray(this.crud.data) ? this.crud.data : []
      }
      this.$nextTick(() => {
        if (this.autoExpandParentId != null) {
          const pathIds = this.findAncestorPathIds(this.crud.data, this.autoExpandParentId)
          if (pathIds.length > 0) {
            this.expandedRowIds = Array.from(new Set([...this.expandedRowIds, ...pathIds]))
          }
          this.autoExpandParentId = null
        }
        if (!this.$refs.table) {
          return
        }
        const containerIds = []
        const walk = rows => {
          if (!Array.isArray(rows)) {
            return
          }
          rows.forEach(row => {
            if (row && Array.isArray(row.children) && row.children.length > 0) {
              containerIds.push(row.id)
              const shouldExpand = this.isExpandAll || hasFilter || this.expandedRowIds.includes(row.id)
              this.$refs.table.toggleRowExpansion(row, shouldExpand)
              walk(row.children)
            }
          })
        }
        this.isSyncingExpand = true
        try {
          walk(this.crud.data)
        } finally {
          this.isSyncingExpand = false
        }
        if (this.isExpandAll) {
          this.expandedRowIds = containerIds
        } else if (!hasFilter) {
          this.expandedRowIds = this.expandedRowIds.filter(id => containerIds.includes(id))
        }
      })
    },
    [CRUD.HOOK.afterSubmit]() {
      if (this.pendingExpandParentId != null) {
        this.autoExpandParentId = this.pendingExpandParentId
      }
      this.pendingExpandParentId = null
      this.fullMenuTree = []
    },
    [CRUD.HOOK.afterAddError]() {
      this.pendingExpandParentId = null
    },
    [CRUD.HOOK.afterEditError]() {
      this.pendingExpandParentId = null
    },
    [CRUD.HOOK.afterDelete]() {
      this.fullMenuTree = []
    },
    // 选中图标
    selected(name) {
      this.form.icon = name
    }
  }
}
</script>

<style lang="scss" scoped>
 :deep(.el-input-number .el-input__inner) {
    text-align: left;
  }

  .menu-icon-clear {
    cursor: pointer;
    color: #c0c4cc;

    &:hover {
      color: #909399;
    }
  }

  .menu-row-actions {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    white-space: nowrap;

    .menu-add-child-btn {
      font-size: 13px;
      padding: 2px 3px;
      margin-left: 0;
    }
  }
</style>
