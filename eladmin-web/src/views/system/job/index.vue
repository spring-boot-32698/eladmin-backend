<template>
  <div class="app-container">
    <!--工具栏-->
    <div class="head-container">
      <eHeader :dict="dict" :permission="permission" />
      <crudOperation :permission="permission" />
    </div>
    <!--表格渲染-->
    <el-table ref="table" v-loading="crud.loading" :data="crud.data" style="width: 100%;" @selection-change="crud.selectionChangeHandler">
      <el-table-column type="selection" width="55" />
      <el-table-column type="index" :index="crud.getRowIndex" :label="$t('common.no')" width="72" />
      <el-table-column prop="name" :label="$t('common.name')" :formatter="$tvCell" />
      <el-table-column :show-overflow-tooltip="true" prop="jobCode" min-width="115" :label="$t('common.jobCode')" />
      <el-table-column prop="jobSort" :label="$t('common.sort')">
        <template #default="scope">
          {{ scope.row.jobSort }}
        </template>
      </el-table-column>
      <el-table-column prop="status" :label="$t('common.status')" align="center">
        <template #default="scope">
          <el-switch
            v-model="scope.row.enabled"
            :disabled="!checkPer(['job:edit'])"
            inactive-color="#dcdfe6"
            @change="changeEnabled(scope.row, scope.row.enabled)"
          />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" :label="$t('common.createdAt')" />
      <!--   编辑与删除   -->
      <el-table-column
        v-if="checkPer(['job:edit','job:del'])"
        :label="$t('common.actions')"
        width="130px"
        align="center"
        fixed="right"
      >
        <template #default="scope">
          <udOperation
            :data="scope.row"
            :permission="permission"
          />
        </template>
      </el-table-column>
    </el-table>
    <!--分页组件-->
    <pagination />
    <!--表单渲染-->
    <eForm :job-status="dict.job_status" />
  </div>
</template>

<script>
import crudJob from '@/api/system/job'
import eHeader from './module/header'
import eForm from './module/form'
import CRUD, { presenter } from '@crud/crud'
import crudOperation from '@crud/CRUD.operation'
import pagination from '@crud/Pagination'
import udOperation from '@crud/UD.operation'
import { t as $t } from '@/i18n'
export default {
  name: 'Job',
  components: { eHeader, eForm, crudOperation, pagination, udOperation },
  cruds() {
    return CRUD({
      title: $t('common.job'),
      url: 'api/job',
      sort: ['jobSort,asc', 'id,desc'],
      crudMethod: { ...crudJob }
    })
  },
  mixins: [presenter()],
  // 数据字典
  dicts: ['job_status'],
  data() {
    return {
      permission: {
        add: ['job:add'],
        edit: ['job:edit'],
        del: ['job:del']
      }
    }
  },
  methods: {
    // 改变状态
    changeEnabled(data, val) {
      this.$confirm($t('system.job.confirmStatusChange', { action: this.dict.label.job_status[val], name: data.name }), $t('common.notice'), {
        confirmButtonText: $t('common.ok'),
        cancelButtonText: $t('common.cancel'),
        type: 'warning'
      }).then(() => {
        crudJob.edit(data).then(() => {
          this.crud.notify(this.dict.label.job_status[val] + $t('common.success'), 'success')
        }).catch(() => {
          data.enabled = !data.enabled
        })
      }).catch(() => {
        data.enabled = !data.enabled
      })
    }
  }
}
</script>

<style lang="scss" scoped>
 :deep(.el-input-number .el-input__inner) {
    text-align: left;
  }
</style>
