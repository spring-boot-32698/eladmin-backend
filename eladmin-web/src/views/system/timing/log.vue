<template>
  <el-dialog v-model="dialog" append-to-body :title="$t('system.timing.log.executionLogs')" width="88%">
    <!-- 搜索 -->
    <div class="head-container">
      <el-input v-model="query.jobName" clearable size="small" :placeholder="$t('common.searchByJobName')" style="width: 200px;" class="filter-item" @keyup.enter="toQuery" />
      <date-range-picker v-model="query.createTime" class="date-item" />
      <el-select v-model="query.isSuccess" :placeholder="$t('system.timing.log.logStatus')" clearable size="small" class="filter-item" style="width: 110px" @change="toQuery">
        <el-option v-for="item in enabledTypeOptions" :key="item.key" :label="item.display_name" :value="item.key" />
      </el-select>
      <el-button class="filter-item" size="small" type="primary" icon="Search" @click="toQuery">{{ $t('common.search') }}</el-button>
      <!-- 导出 -->
      <div style="display: inline-block;">
        <el-button
          :loading="downloadLoading"
          size="small"
          class="filter-item"
          type="warning"
          plain
          icon="Download"
          @click="downloadMethod"
        >{{ $t('common.export') }}</el-button>
      </div>
    </div>
    <!--表格渲染-->
    <el-table v-loading="loading" :data="data" style="width: 100%;margin-top: -10px;">
      <el-table-column type="index" :index="getRowIndex" :label="$t('common.no')" width="72" />
      <el-table-column :show-overflow-tooltip="true" prop="jobName" min-width="110" :label="$t('common.jobName')" :formatter="$tvCell" />
      <el-table-column :show-overflow-tooltip="true" prop="beanName" min-width="100" :label="$t('common.beanName')" />
      <el-table-column :show-overflow-tooltip="true" prop="methodName" min-width="95" :label="$t('common.method2')" />
      <el-table-column :show-overflow-tooltip="true" prop="params" width="110" :label="$t('common.params')" />
      <el-table-column :show-overflow-tooltip="true" prop="cronExpression" min-width="115" :label="$t('common.cronExpression')" />
      <el-table-column :label="$t('common.exceptionDetails')" width="105" align="center">
        <template #default="scope">
          <el-button v-show="scope.row.exceptionDetail" size="small" link type="primary" icon="View" @click="info(scope.row.exceptionDetail)">{{ $t('common.viewDetails') }}</el-button>
        </template>
      </el-table-column>
      <el-table-column :show-overflow-tooltip="true" align="center" prop="time" width="110" :label="$t('system.timing.log.durationMs')" />
      <el-table-column align="center" prop="isSuccess" width="80" :label="$t('common.status')">
        <template #default="scope">
          <el-tag size="small" :type="scope.row.isSuccess ? 'success' : 'danger'">{{ scope.row.isSuccess ? $t('common.success') : $t('common.failure') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :show-overflow-tooltip="true" prop="createTime" width="178" :label="$t('common.createdAt')" />
    </el-table>
    <el-dialog v-model="errorDialog" append-to-body :title="$t('common.exceptionDetails')" top="5vh" width="82%">
      <pre class="error-stack">{{ errorInfo }}</pre>
    </el-dialog>
    <!--分页组件-->
    <div style="display: flex; justify-content: flex-end; margin-top: 12px;">
      <el-pagination
        background
        :total="total"
        :current-page="page + 1"
        :page-size="6"
        layout="total, prev, pager, next"
        @size-change="sizeChange"
        @current-change="pageChange"
      />
    </div>
  </el-dialog>
</template>

<script>
import crud from '@/mixins/crud'
import DateRangePicker from '@/components/DateRangePicker'
import { t as $t } from '@/i18n'
export default {
  components: { DateRangePicker },
  mixins: [crud],
  data() {
    return {
      title: $t('system.timing.log.jobLogs'),
      errorInfo: '', errorDialog: false,
      enabledTypeOptions: [
        { key: 'true', display_name: $t('common.success') },
        { key: 'false', display_name: $t('common.failure') }
      ]
    }
  },
  methods: {
    doInit() {
      this.$nextTick(() => {
        this.init()
      })
    },
    // 获取数据前设置好接口地址
    beforeInit() {
      this.url = 'api/jobs/logs'
      this.size = 6
      return true
    },
    // 异常详情
    info(errorInfo) {
      this.errorInfo = errorInfo
      this.errorDialog = true
    }
  }
}
</script>

<style lang="scss" scoped>
.error-stack {
  margin: 0;
  padding: 14px 16px;
  max-height: 68vh;
  overflow: auto;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  color: #1e293b;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12.5px;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
