<template>
  <div class="app-container">
    <!--工具栏-->
    <div class="head-container">
      <div v-if="crud.props.searchToggle">
        <!-- 搜索 -->
        <el-input v-model="query.name" clearable size="small" :placeholder="$t('system.dept.searchByDepartmentName')" style="width: 200px;" class="filter-item" @keyup.enter="crud.toQuery" />
        <date-range-picker v-model="query.createTime" class="date-item" />
        <el-select v-model="query.enabled" clearable size="small" :placeholder="$t('common.status')" class="filter-item" style="width: 90px" @change="crud.toQuery">
          <el-option v-for="item in enabledTypeOptions" :key="item.key" :label="item.display_name" :value="item.key" />
        </el-select>
        <rrOperation />
      </div>
      <crudOperation :permission="permission">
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
    <!--表单组件-->
    <el-dialog append-to-body :close-on-click-modal="false" :before-close="crud.cancelCU" :model-value="crud.status.cu > 0" :title="crud.status.title" width="500px">
      <el-form ref="form" :model="form" :rules="rules" size="small" label-width="80px">
        <el-form-item :label="$t('system.dept.departmentName')" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item :label="$t('system.dept.sort')" prop="deptSort">
          <el-input-number
            v-model.number="form.deptSort"
            :min="0"
            :max="999"
            controls-position="right"
            style="width: 100%;"
          />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="$t('system.dept.topLevelDepartment')">
              <el-radio-group v-model="form.isTop" :disabled="parentLocked">
                <el-radio value="1">{{ $t('common.yes') }}</el-radio>
                <el-radio value="0">{{ $t('common.no2') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('common.status')" prop="enabled" label-width="56px">
              <el-radio-group v-model="form.enabled">
                <el-radio v-for="item in dict.dept_status" :key="item.id" :value="item.value">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="form.isTop === '0'" style="margin-bottom: 0;" :label="$t('system.dept.parentDepartment')" prop="pid">
          <el-input
            v-if="parentLocked"
            :model-value="$t('system.dept.currentParentOutsideAdjustableRange')"
            disabled
          />
          <el-tree-select
            v-else
            :key="deptSelectKey"
            v-model="form.pid"
            :data="depts"
            :cache-data="deptCacheData"
            :props="deptTreeProps"
            :default-expanded-keys="deptExpandedKeys"
            node-key="id"
            lazy
            :load="loadDepts"
            check-strictly
            clearable
            style="width: 100%;"
            :placeholder="$t('common.selectParent')"
          />
        </el-form-item>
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
      :tree-props="{children: 'children', hasChildren: '_hasChildren'}"
      :data="crud.data"
      row-key="id"
      @expand-change="handleExpandChange"
      @select="crud.selectChange"
      @select-all="crud.selectAllChange"
      @selection-change="crud.selectionChangeHandler"
    >
      <el-table-column :selectable="checkboxT" type="selection" width="48" />
      <el-table-column :show-overflow-tooltip="true" :label="$t('common.name')" min-width="180" prop="name" :formatter="$tvCell" />
      <el-table-column :label="$t('system.dept.subDepartments')" min-width="90" align="center" prop="subCount">
        <template #default="scope">
          {{ scope.row.subCount != null ? scope.row.subCount : 0 }}
        </template>
      </el-table-column>
      <el-table-column :label="$t('common.sort')" min-width="80" align="center" prop="deptSort" />
      <el-table-column :label="$t('common.status')" min-width="95" align="center" prop="enabled">
        <template #default="scope">
          <el-switch
            v-model="scope.row.enabled"
            :disabled="scope.row.id === 1"
            inactive-color="#dcdfe6"
            @change="changeEnabled(scope.row, scope.row.enabled,)"
          />
        </template>
      </el-table-column>
      <el-table-column :show-overflow-tooltip="true" prop="createTime" min-width="165" :label="$t('common.createdAt')" />
      <el-table-column v-if="checkPer(['dept:add','dept:edit','dept:del'])" :label="$t('common.actions')" width="216" align="center" fixed="right">
        <template #default="scope">
          <div class="dept-row-actions">
            <el-button
              v-permission="permission.add"
              size="small"
              link
              type="primary"
              icon="Plus"
              class="dept-add-child-btn"
              @click.stop="handleAddChild(scope.row)"
            >{{ $t('common.addChild') }}</el-button>
            <udOperation
              :data="scope.row"
              :permission="permission"
              :disabled-dle="scope.row.id === 1"
              :msg="$t('common.sureWantDeleteChildNodes')"
            />
          </div>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script>
import crudDept from '@/api/system/dept'
import { normalizeDeptNodes, flattenTreeNodes, collectExpandedKeys } from '@/utils/tree'
import CRUD, { presenter, header, form, crud } from '@crud/crud'
import rrOperation from '@crud/RR.operation.vue'
import crudOperation from '@crud/CRUD.operation.vue'
import udOperation from '@crud/UD.operation.vue'
import DateRangePicker from '@/components/DateRangePicker/index.vue'

import { t as $t, tv } from '@/i18n'
const defaultForm = { id: null, name: null, isTop: '1', subCount: 0, pid: null, deptSort: 999, enabled: 'true' }
export default {
  name: 'Dept',
  components: { crudOperation, rrOperation, udOperation, DateRangePicker },
  cruds() {
    return CRUD({ title: $t('common.department'), url: 'api/dept', crudMethod: { ...crudDept }})
  },
  mixins: [presenter(), header(), form(defaultForm), crud()],
  // 设置数据字典
  dicts: ['dept_status'],
  data() {
    return {
      depts: [],
      deptCacheData: [],
      deptExpandedKeys: [],
      deptSelectKey: 0,
      deptTreeProps: {
        value: 'id',
        label: data => tv(data.label),
        children: 'children',
        isLeaf: 'isLeaf'
      },
      isExpandAll: false,
      expandedRowIds: [],
      pendingExpandParentId: null,
      autoExpandParentId: null,
      isSyncingExpand: false,
      parentLocked: false,
      pendingParentId: null,
      deptTreeRequestSeq: 0,
      rules: {
        name: [
          { required: true, message: $t('common.enterName'), trigger: 'blur' }
        ],
        deptSort: [
          { required: true, message: $t('common.enterSortNumber'), trigger: 'blur', type: 'number' }
        ]
      },
      permission: {
        add: ['dept:add'],
        edit: ['dept:edit'],
        del: ['dept:del']
      },
      enabledTypeOptions: [
        { key: 'true', display_name: $t('common.normal2') },
        { key: 'false', display_name: $t('system.dept.disable') }
      ]
    }
  },
  methods: {
    hasActiveFilter() {
      return Boolean(
        (this.query.name && this.query.name.trim()) ||
        (this.query.enabled !== null && this.query.enabled !== '' && this.query.enabled !== undefined) ||
        (Array.isArray(this.query.createTime) && this.query.createTime.length > 0)
      )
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
      this.pendingParentId = row.id
      this.crud.toAdd()
    },
    // 新增与编辑前做的操作
    [CRUD.HOOK.afterToCU](crud, form) {
      this.parentLocked = false
      this.depts = []
      const pendingParentId = this.pendingParentId
      this.pendingParentId = null
      if (form.id == null && pendingParentId != null) {
        form.isTop = '0'
        form.pid = pendingParentId
      } else if (form.pid !== null) {
        form.isTop = '0'
      } else if (form.id !== null) {
        form.isTop = '1'
      }
      form.enabled = `${form.enabled}`
      if (form.id != null) {
        this.getSupDepts(form.id, form.pid)
      } else if (pendingParentId != null) {
        this.getAddChildDepts(pendingParentId)
      } else {
        this.getDepts()
      }
      this.$nextTick(() => {
        if (this.$refs.form) {
          this.$refs.form.clearValidate()
        }
      })
    },
    [CRUD.HOOK.afterAddCancel]() {
      this.pendingParentId = null
      this.parentLocked = false
    },
    [CRUD.HOOK.afterEditCancel]() {
      this.pendingParentId = null
      this.parentLocked = false
    },
    getSupDepts(id, pid) {
      const requestSeq = ++this.deptTreeRequestSeq
      crudDept.getDeptSuperior(id, true, 'dept:edit').then(res => {
        if (requestSeq !== this.deptTreeRequestSeq) return
        const data = normalizeDeptNodes(res.content || [])
        this.depts = data
        this.deptCacheData = flattenTreeNodes(data)
        this.deptExpandedKeys = collectExpandedKeys(data)
        this.deptSelectKey += 1
        if (pid !== null && pid !== undefined && !this.containsDeptNode(data, pid)) {
          this.parentLocked = true
        }
      })
    },
    getAddChildDepts(parentId) {
      const requestSeq = ++this.deptTreeRequestSeq
      crudDept.getDeptSuperior(parentId, false, 'dept:add').then(res => {
        if (requestSeq !== this.deptTreeRequestSeq) return
        const data = normalizeDeptNodes(res.content || [])
        this.depts = data
        this.deptCacheData = flattenTreeNodes(data)
        this.deptExpandedKeys = collectExpandedKeys(data)
        this.deptSelectKey += 1
      })
    },
    containsDeptNode(list, targetId) {
      if (!Array.isArray(list) || targetId === null || targetId === undefined) {
        return false
      }
      return list.some(item => {
        if (!item) return false
        if (item.id === targetId) return true
        return this.containsDeptNode(item.children, targetId)
      })
    },
    getDepts() {
      const requestSeq = ++this.deptTreeRequestSeq
      crudDept.getDepts({ enabled: true, permission: 'dept:add' }).then(res => {
        if (requestSeq !== this.deptTreeRequestSeq) return
        const data = normalizeDeptNodes(res.content || [])
        this.depts = data
        this.deptCacheData = flattenTreeNodes(data)
        this.deptExpandedKeys = []
        this.deptSelectKey += 1
      })
    },
    // 获取弹窗内部门懒加载数据
    loadDepts(node, resolve) {
      if (node.level === 0) {
        resolve(this.depts)
        return
      }
      if (node.data && Array.isArray(node.data.children) && node.data.children.length > 0) {
        resolve(node.data.children)
        return
      }
      if (!node.data || !node.data.hasChildren) {
        resolve([])
        return
      }
      const permission = this.form.id != null ? 'dept:edit' : 'dept:add'
      crudDept.getDepts({ enabled: true, pid: node.data.id, permission }).then(res => {
        const children = normalizeDeptNodes(res.content || [])
        this.deptCacheData = [...this.deptCacheData, ...flattenTreeNodes(children)]
        resolve(children)
      }).catch(() => {
        resolve([])
      })
    },
    // 提交前的验证
    [CRUD.HOOK.afterValidateCU]() {
      if (!this.parentLocked) {
        if (this.form.isTop === '1') {
          this.form.pid = null
        } else {
          if (this.form.pid === null || this.form.pid === undefined) {
            this.$message({
              message: $t('system.dept.selectParentDepartment'),
              type: 'warning'
            })
            return false
          }
          if (this.form.pid === this.form.id) {
            this.$message({
              message: $t('system.dept.parentDepartmentCannotItself'),
              type: 'warning'
            })
            return false
          }
        }
      }
      return true
    },
    [CRUD.HOOK.beforeRefresh]() {
      this.crud.params.tree = true
      return true
    },
    [CRUD.HOOK.beforeSubmit]() {
      this.pendingExpandParentId = this.form.pid != null ? this.form.pid : null
      return true
    },
    [CRUD.HOOK.afterSubmit]() {
      if (this.pendingExpandParentId != null) {
        this.autoExpandParentId = this.pendingExpandParentId
      }
      this.pendingExpandParentId = null
    },
    [CRUD.HOOK.afterAddError]() {
      this.pendingExpandParentId = null
    },
    [CRUD.HOOK.afterEditError]() {
      this.pendingExpandParentId = null
    },
    [CRUD.HOOK.afterRefresh]() {
      const hasFilter = this.hasActiveFilter()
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
    // 改变状态
    changeEnabled(data, val) {
      this.$confirm($t('system.dept.confirmStatusChange', { action: this.dict.label.dept_status[val], name: data.name }), $t('common.notice'), {
        confirmButtonText: $t('common.ok'),
        cancelButtonText: $t('common.cancel'),
        type: 'warning'
      }).then(() => {
        crudDept.edit(data).then(() => {
          this.crud.notify(this.dict.label.dept_status[val] + $t('common.success'), CRUD.NOTIFICATION_TYPE.SUCCESS)
        }).catch(() => {
          data.enabled = !data.enabled
        })
      }).catch(() => {
        data.enabled = !data.enabled
      })
    },
    checkboxT(row) {
      return row.id !== 1
    }
  }
}
</script>

<style lang="scss" scoped>
 :deep(.el-input-number .el-input__inner) {
    text-align: left;
  }

  .dept-row-actions {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    white-space: nowrap;
  }

  .dept-add-child-btn {
    font-size: 13px;
    padding: 2px 3px;
    margin-left: 0;
  }
</style>
