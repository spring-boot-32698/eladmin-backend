<template>
  <div v-loading="initialLoading" :element-loading-text="$t('monitor.cache.collectingCacheMonitoringData')" class="app-container monitor-page">
    <div v-if="show" class="monitor-shell">
      <!-- 顶部 Redis 实例概览与采样控制条 -->
      <section class="monitor-panel host-bar">
        <div class="host-identity">
          <span class="live-dot" :class="{ 'is-active': isAutoPolling }" />
          <div class="host-primary">
            <div class="host-title-row">
              <span class="host-os">Redis {{ serverInfo.version || '-' }}</span>
              <span class="host-chip">{{ modeLabel }}</span>
              <span class="host-chip">{{ roleLabel }}</span>
              <span v-if="serverInfo.port" class="host-chip">{{ $t('monitor.cache.port') }} {{ serverInfo.port }}</span>
            </div>
            <div class="host-meta-row">
              <span class="meta-item">
                <span class="meta-label">{{ $t('monitor.cache.uptime') }}</span>
                <span class="meta-val tabular">{{ serverInfo.uptime || '-' }}</span>
              </span>
              <span class="meta-item">
                <span class="meta-label">AOF</span>
                <span class="meta-val">{{ serverInfo.aofEnabled ? $t('monitor.cache.enabled') : $t('monitor.cache.disabled') }}</span>
              </span>
              <span class="meta-item">
                <span class="meta-label">{{ $t('monitor.cache.lastRdb') }}</span>
                <span class="meta-val">{{ rdbStatusLabel }}</span>
              </span>
              <span class="meta-item">
                <span class="meta-label">{{ $t('monitor.cache.evictionPolicy') }}</span>
                <span class="meta-val mono">{{ memoryInfo.policy || '-' }}</span>
              </span>
            </div>
          </div>
        </div>

        <div class="host-controls">
          <span class="update-time tabular">{{ $t('common.updatedAt') }} {{ data.time || '--:--:--' }}</span>
          <el-select
            v-model="pollInterval"
            size="small"
            class="interval-select"
            @change="handleIntervalChange"
          >
            <el-option :value="3000" :label="$t('common.every3s')" />
            <el-option :value="5000" :label="$t('common.every5s')" />
            <el-option :value="10000" :label="$t('common.every10s')" />
            <el-option :value="0" :label="$t('common.manualOnly')" />
          </el-select>
          <el-button
            v-if="pollInterval > 0"
            size="small"
            plain
            :icon="paused ? 'VideoPlay' : 'VideoPause'"
            @click="togglePause"
          >
            {{ paused ? $t('common.resume') : $t('common.pause') }}
          </el-button>
          <el-button
            size="small"
            type="primary"
            plain
            :loading="refreshing"
            icon="Refresh"
            @click="handleManualRefresh"
          >
            {{ $t('common.refresh') }}
          </el-button>
        </div>
      </section>

      <!-- 核心四指标健康带 -->
      <el-row :gutter="14" class="kpi-row">
        <!-- 内存占用 -->
        <el-col :xs="24" :sm="12" :lg="6">
          <div class="monitor-panel kpi-card">
            <div class="kpi-head">
              <span class="kpi-title">{{ $t('monitor.cache.redisMemory') }}</span>
              <span class="health-badge" :class="memoryHealth.cls">{{ memoryHealth.label }}</span>
            </div>
            <div class="kpi-body">
              <div class="kpi-main">
                <div class="kpi-value tabular">{{ memoryInfo.used || '-' }}</div>
                <div class="kpi-sub tabular text-ellipsis">
                  {{ $t('monitor.cache.peak') }} {{ memoryInfo.peak || '-' }} {{ $t('monitor.cache.limit') }} {{ memoryInfo.max || $t('monitor.cache.unlimited') }}
                </div>
              </div>
              <el-progress
                type="circle"
                :percentage="memoryUsageRate"
                :width="62"
                :stroke-width="6"
                :show-text="false"
                :color="memoryHealth.color"
              />
            </div>
            <div class="kpi-foot tabular">
              <span>RSS {{ memoryInfo.rss || '-' }}</span>
              <span>{{ $t('monitor.cache.fragmentation') }} {{ formatDecimal(memoryInfo.fragmentationRatio) }}</span>
            </div>
          </div>
        </el-col>

        <!-- 瞬时吞吐 QPS -->
        <el-col :xs="24" :sm="12" :lg="6">
          <div class="monitor-panel kpi-card">
            <div class="kpi-head">
              <span class="kpi-title">{{ $t('monitor.cache.throughputQps') }}</span>
              <span class="health-badge is-ok">{{ $t('monitor.cache.live') }}</span>
            </div>
            <div class="kpi-body">
              <div class="kpi-main">
                <div class="kpi-value tabular">
                  {{ formatCount(statsInfo.instantaneousOpsPerSec) }}<span class="kpi-unit">ops/s</span>
                </div>
                <div class="kpi-sub tabular">{{ $t('monitor.cache.totalCommands') }} {{ formatCount(statsInfo.totalCommandsProcessed) }}</div>
              </div>
            </div>
            <div class="kpi-foot tabular">
              <span>{{ $t('monitor.cache.in') }} {{ formatDecimal(statsInfo.inputKbps) }} KB/s</span>
              <span>{{ $t('monitor.cache.out') }} {{ formatDecimal(statsInfo.outputKbps) }} KB/s</span>
            </div>
          </div>
        </el-col>

        <!-- 缓存命中率 -->
        <el-col :xs="24" :sm="12" :lg="6">
          <div class="monitor-panel kpi-card">
            <div class="kpi-head">
              <span class="kpi-title">{{ $t('monitor.cache.cacheHitRate') }}</span>
              <span class="health-badge" :class="hitRateHealth.cls">{{ hitRateHealth.label }}</span>
            </div>
            <div class="kpi-body">
              <div class="kpi-main">
                <div class="kpi-value tabular">
                  {{ hasHitStats ? formatPercent(hitRate) : '--' }}<span v-if="hasHitStats" class="kpi-unit">%</span>
                </div>
                <div class="kpi-sub tabular text-ellipsis">
                  {{ $t('monitor.cache.hits') }} {{ formatCount(statsInfo.keyspaceHits) }} {{ $t('monitor.cache.misses') }} {{ formatCount(statsInfo.keyspaceMisses) }}
                </div>
              </div>
              <el-progress
                type="circle"
                :percentage="hasHitStats ? hitRate : 0"
                :width="62"
                :stroke-width="6"
                :show-text="false"
                :color="hitRateHealth.color"
              />
            </div>
            <div class="kpi-foot tabular">
              <span>{{ $t('monitor.cache.expired') }} {{ formatCount(statsInfo.expiredKeys) }}</span>
              <span>{{ $t('monitor.cache.evicted') }} {{ formatCount(statsInfo.evictedKeys) }}</span>
            </div>
          </div>
        </el-col>

        <!-- 连接与键规模 -->
        <el-col :xs="24" :sm="12" :lg="6">
          <div class="monitor-panel kpi-card">
            <div class="kpi-head">
              <span class="kpi-title">{{ $t('monitor.cache.keysCurrentDb') }}</span>
              <span class="health-badge" :class="(statsInfo.blockedClients || 0) > 0 ? 'is-warn' : 'is-ok'">
                {{ (statsInfo.blockedClients || 0) > 0 ? $t('monitor.cache.blockedBlockedClients', { blockedClients: statsInfo.blockedClients }) : $t('monitor.cache.healthy') }}
              </span>
            </div>
            <div class="kpi-body">
              <div class="kpi-main">
                <div class="kpi-value tabular">
                  {{ formatCount(statsInfo.dbSize) }}<span class="kpi-unit">Keys</span>
                </div>
                <div class="kpi-sub tabular">
                  {{ $t('monitor.cache.connections') }} {{ statsInfo.connectedClients || 0 }} / {{ statsInfo.maxClients || '-' }}
                </div>
              </div>
            </div>
            <div class="kpi-foot tabular">
              <span>{{ $t('monitor.cache.blockedClients') }} {{ statsInfo.blockedClients || 0 }}</span>
              <span>{{ $t('monitor.cache.totalConnections') }} {{ formatCount(statsInfo.totalConnectionsReceived) }}</span>
            </div>
          </div>
        </el-col>
      </el-row>

      <!-- 双栏实时趋势图：QPS 与 内存 -->
      <el-row :gutter="14" class="section-row">
        <el-col :xs="24" :lg="12">
          <div class="monitor-panel chart-card">
            <div class="panel-header">
              <div>
                <span class="panel-title">{{ $t('monitor.cache.liveQpsTrend') }}</span>
                <span class="panel-desc">{{ $t('common.last') }} {{ historyTimestamps.length }} {{ $t('common.samples') }}</span>
              </div>
              <span class="panel-kpi tabular" :style="{ color: themeColor }">
                {{ formatCount(statsInfo.instantaneousOpsPerSec) }} ops/s
              </span>
            </div>
            <base-chart class="monitor-chart" :option="qpsChartOptions" height="245px" />
          </div>
        </el-col>

        <el-col :xs="24" :lg="12">
          <div class="monitor-panel chart-card">
            <div class="panel-header">
              <div>
                <span class="panel-title">{{ $t('monitor.cache.redisMemoryUsageTrend') }}</span>
                <span class="panel-desc">{{ $t('monitor.cache.unitMb') }}</span>
              </div>
              <span class="panel-kpi tabular" :style="{ color: '#0d9488' }">
                {{ memoryInfo.used || '-' }}
              </span>
            </div>
            <base-chart class="monitor-chart" :option="memoryChartOptions" height="245px" />
          </div>
        </el-col>
      </el-row>

      <!-- 底部深度诊断：高频命令统计 & 数据库 Keyspace 分布 -->
      <el-row :gutter="14" class="section-row">
        <el-col :xs="24" :lg="12">
          <div class="monitor-panel detail-card">
            <div class="panel-header">
              <div>
                <span class="panel-title">{{ $t('monitor.cache.topCommands') }}</span>
                <span class="panel-desc">Top {{ commandStats.length }} {{ $t('monitor.cache.callsAverageLatency') }}</span>
              </div>
            </div>
            <base-chart
              v-if="commandStats.length > 0"
              class="command-chart"
              :option="commandChartOptions"
              height="245px"
            />
            <div v-else class="empty-hint">{{ $t('monitor.cache.noCommandStatistics') }}</div>
          </div>
        </el-col>

        <el-col :xs="24" :lg="12">
          <div class="monitor-panel detail-card">
            <div class="panel-header">
              <div>
                <span class="panel-title">{{ $t('monitor.cache.keyspace') }}</span>
                <span class="panel-desc">{{ $t('common.total') }} {{ keyspaces.length }} {{ $t('monitor.cache.nonEmptyLogicalDbS') }}</span>
              </div>
            </div>
            <el-table :data="keyspaces" size="small" class="ks-table" :empty-text="$t('monitor.cache.redisCurrentlyHasNoKeys')">
              <el-table-column prop="db" :label="$t('monitor.cache.logicalDb')" width="84">
                <template #default="scope">
                  <span class="mono">{{ scope.row.db }}</span>
                </template>
              </el-table-column>
              <el-table-column :label="$t('monitor.cache.totalKeys')" min-width="96">
                <template #default="scope">
                  <span class="tabular">{{ formatCount(scope.row.keys) }}</span>
                </template>
              </el-table-column>
              <el-table-column :label="$t('monitor.cache.keysWithTtl')" min-width="96">
                <template #default="scope">
                  <span class="tabular">{{ formatCount(scope.row.expires) }}</span>
                </template>
              </el-table-column>
              <el-table-column :label="$t('monitor.cache.expiringRatio')" width="90">
                <template #default="scope">
                  <span class="tabular">{{ calcExpireRatio(scope.row) }}</span>
                </template>
              </el-table-column>
              <el-table-column :label="$t('monitor.cache.averageTtl')" min-width="110">
                <template #default="scope">
                  <span class="tabular nowrap">{{ formatTtl(scope.row.avgTtlMs) }}</span>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 首次采集失败兜底 -->
    <div v-else-if="loadError" class="monitor-panel error-state">
      <el-icon class="error-icon"><Warning /></el-icon>
      <div class="error-title">{{ $t('monitor.cache.failedCollectCacheMonitoringData') }}</div>
      <div class="error-desc">{{ loadError }}</div>
      <el-button size="small" type="primary" plain icon="Refresh" @click="handleManualRefresh">
        {{ $t('common.collectAgain') }}
      </el-button>
    </div>
  </div>
</template>

<script>
import BaseChart from '@/components/Echarts/BaseChart.vue'
import { useSettingsStore } from '@/store/modules/settings'
import { initData } from '@/api/data'

import { t as $t, localizeServerData } from '@/i18n'
const MAX_POINTS = 30

function hexToRgba(hex, alpha) {
  if (!hex || typeof hex !== 'string') return `rgba(22, 119, 255, ${alpha})`
  const clean = hex.trim().replace('#', '')
  if (clean.length !== 6) return `rgba(22, 119, 255, ${alpha})`
  const r = parseInt(clean.slice(0, 2), 16)
  const g = parseInt(clean.slice(2, 4), 16)
  const b = parseInt(clean.slice(4, 6), 16)
  return `rgba(${r}, ${g}, ${b}, ${alpha})`
}

/**
 * Redis 缓存状态实时监控页（展示内存、命令统计与命中率趋势）
 */
export default {
  name: 'CacheMonitor',
  components: {
    BaseChart
  },
  data() {
    return {
      url: 'api/monitor/redis',
      show: false,
      initialLoading: true,
      refreshing: false,
      loadError: '',
      paused: false,
      isActive: true,
      pollInterval: 3000,
      pollTimer: null,
      data: {},
      historyTimestamps: [],
      qpsSeries: [],
      memoryMbSeries: [],
      themeColor: '#1677ff'
    }
  },
  computed: {
    storeTheme() {
      return useSettingsStore().theme
    },
    serverInfo() {
      return this.data.server || {}
    },
    memoryInfo() {
      return this.data.memory || {}
    },
    statsInfo() {
      return this.data.stats || {}
    },
    keyspaces() {
      return Array.isArray(this.data.keyspaces) ? this.data.keyspaces : []
    },
    commandStats() {
      return Array.isArray(this.data.commandStats) ? this.data.commandStats : []
    },
    isAutoPolling() {
      return this.isActive && this.pollInterval > 0 && !this.paused
    },
    modeLabel() {
      const modeMap = {
        standalone: $t('monitor.cache.standalone'),
        cluster: $t('monitor.cache.cluster'),
        sentinel: $t('monitor.cache.sentinel')
      }
      return modeMap[this.serverInfo.mode] || this.serverInfo.mode || $t('monitor.cache.standalone')
    },
    roleLabel() {
      const roleMap = {
        master: $t('monitor.cache.master'),
        slave: $t('monitor.cache.replica')
      }
      return roleMap[this.serverInfo.role] || this.serverInfo.role || $t('monitor.cache.master')
    },
    rdbStatusLabel() {
      if (this.serverInfo.rdbLastStatus === 'ok') return $t('common.normal2')
      return this.serverInfo.rdbLastStatus || '-'
    },
    memoryUsageRate() {
      return this.clampPercent(this.memoryInfo.usageRate)
    },
    memoryHealth() {
      const pct = this.memoryUsageRate
      if (pct >= 80) return { label: $t('common.warning'), cls: 'is-danger', color: '#ef4444' }
      if (pct >= 60) return { label: $t('common.high'), cls: 'is-warn', color: '#f59e0b' }
      return { label: $t('common.normal2'), cls: 'is-ok', color: this.themeColor || '#1677ff' }
    },
    hasHitStats() {
      return ((this.statsInfo.keyspaceHits || 0) + (this.statsInfo.keyspaceMisses || 0)) > 0
    },
    hitRate() {
      return this.clampPercent(this.statsInfo.hitRate)
    },
    hitRateHealth() {
      if (!this.hasHitStats) return { label: $t('monitor.cache.noData'), cls: 'is-muted', color: '#cbd5e1' }
      const pct = this.hitRate
      if (pct >= 80) return { label: $t('monitor.cache.good'), cls: 'is-ok', color: '#10b981' }
      if (pct >= 60) return { label: $t('monitor.cache.fair'), cls: 'is-warn', color: '#f59e0b' }
      return { label: $t('monitor.cache.low'), cls: 'is-danger', color: '#ef4444' }
    },
    qpsChartOptions() {
      const primary = this.themeColor || '#1677ff'
      return this.buildLineOption('QPS', 'ops/s', this.qpsSeries, primary)
    },
    memoryChartOptions() {
      return this.buildLineOption($t('monitor.cache.usedMemory'), 'MB', this.memoryMbSeries, '#0d9488')
    },
    commandChartOptions() {
      const primary = this.themeColor || '#1677ff'
      const reversed = [...this.commandStats].reverse()
      const labels = reversed.map(item => item.name)
      const values = reversed.map(item => ({
        value: item.calls,
        usecPerCall: item.usecPerCall
      }))
      return {
        animationDuration: 300,
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          backgroundColor: 'rgba(15, 23, 42, 0.92)',
          borderWidth: 0,
          textStyle: { color: '#f8fafc', fontSize: 12 },
          formatter(params) {
            if (!Array.isArray(params) || params.length === 0) return ''
            const item = params[0]
            const usec = item.data && item.data.usecPerCall !== undefined ? item.data.usecPerCall : 0
            return `<div style="margin-bottom:4px;font-weight:600">${item.name}</div>` +
              $t('monitor.cache.callsP0', { p0: Number(item.value).toLocaleString() }) +
              $t('monitor.cache.avgLatencyUsecS', { usec })
          }
        },
        grid: {
          top: 8,
          right: 28,
          bottom: 18,
          left: 88
        },
        xAxis: {
          type: 'value',
          axisLine: { show: false },
          axisTick: { show: false },
          splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' }},
          axisLabel: { color: '#94a3b8', fontSize: 11 }
        },
        yAxis: {
          type: 'category',
          data: labels,
          axisLine: { lineStyle: { color: '#e2e8f0' }},
          axisTick: { show: false },
          axisLabel: {
            color: '#334155',
            fontSize: 12,
            fontFamily: 'ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace'
          }
        },
        series: [{
          name: $t('monitor.cache.calls'),
          type: 'bar',
          barMaxWidth: 14,
          data: values,
          itemStyle: {
            color: primary,
            borderRadius: [0, 4, 4, 0]
          }
        }]
      }
    }
  },
  watch: {
    storeTheme: {
      handler(val) {
        this.themeColor = val || this.readCssThemeColor()
      },
      immediate: true
    }
  },
  created() {
    this.themeColor = this.storeTheme || this.readCssThemeColor()
    this.fetchRedis()
  },
  mounted() {
    document.addEventListener('visibilitychange', this.handleVisibilityChange)
  },
  activated() {
    this.isActive = true
    this.scheduleNextPoll(true)
  },
  deactivated() {
    this.isActive = false
    this.clearPollTimer()
  },
  beforeUnmount() {
    this.isActive = false
    this.clearPollTimer()
    document.removeEventListener('visibilitychange', this.handleVisibilityChange)
  },
  methods: {
    readCssThemeColor() {
      if (typeof window === 'undefined') return '#1677ff'
      const cssVar = getComputedStyle(document.documentElement).getPropertyValue('--theme-color')
      return (cssVar && cssVar.trim()) || '#1677ff'
    },
    buildLineOption(seriesName, unit, dataArr, color) {
      return {
        animationDuration: 300,
        tooltip: {
          trigger: 'axis',
          backgroundColor: 'rgba(15, 23, 42, 0.92)',
          borderWidth: 0,
          textStyle: { color: '#f8fafc', fontSize: 12 },
          formatter(params) {
            if (!Array.isArray(params) || params.length === 0) return ''
            const item = params[0]
            return `<div style="margin-bottom:4px;color:#94a3b8">${item.axisValue}</div>` +
              `<div style="display:flex;align-items:center;justify-content:space-between;gap:14px;">` +
              `<span>${item.marker}${item.seriesName}</span>` +
              `<strong style="font-variant-numeric:tabular-nums">${item.value} ${unit}</strong>` +
              `</div>`
          }
        },
        grid: {
          top: 24,
          right: 30,
          bottom: 24,
          left: 52
        },
        xAxis: {
          type: 'category',
          boundaryGap: false,
          data: this.historyTimestamps,
          axisLine: { lineStyle: { color: '#e2e8f0' }},
          axisTick: { show: false },
          axisLabel: { color: '#94a3b8', fontSize: 11 }
        },
        yAxis: {
          type: 'value',
          min: 0,
          axisLine: { show: false },
          axisTick: { show: false },
          splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' }},
          axisLabel: { color: '#94a3b8', fontSize: 11 }
        },
        series: [{
          name: seriesName,
          type: 'line',
          smooth: 0.35,
          showSymbol: this.historyTimestamps.length <= 2,
          symbolSize: 5,
          data: dataArr,
          lineStyle: { width: 2, color },
          itemStyle: { color },
          areaStyle: {
            color: {
              type: 'linear',
              x: 0,
              y: 0,
              x2: 0,
              y2: 1,
              colorStops: [
                { offset: 0, color: hexToRgba(color, 0.22) },
                { offset: 1, color: hexToRgba(color, 0.02) }
              ]
            }
          }
        }]
      }
    },
    fetchRedis() {
      if (this.refreshing) return
      this.clearPollTimer()
      this.refreshing = true
      initData(this.url, {}).then(localizeServerData).then(res => {
        if (!res || !res.server) {
          throw new Error($t('monitor.cache.apiReturnedNoDataCheck'))
        }
        this.data = res
        this.show = true
        this.loadError = ''
        this.appendHistory(res)
      }).catch(err => {
        if (!this.show) {
          this.loadError = (err && err.message) ? err.message : $t('monitor.cache.unableGetCacheMonitoringData')
        }
      }).finally(() => {
        this.initialLoading = false
        this.refreshing = false
        this.scheduleNextPoll(false)
      })
    },
    appendHistory(res) {
      const label = res.time || ''
      if (this.historyTimestamps.length >= MAX_POINTS) {
        this.historyTimestamps.shift()
        this.qpsSeries.shift()
        this.memoryMbSeries.shift()
      }
      this.historyTimestamps.push(label)
      this.qpsSeries.push(Number((res.stats && res.stats.instantaneousOpsPerSec) || 0))
      this.memoryMbSeries.push(Number((res.memory && res.memory.usedMb) || 0))
    },
    scheduleNextPoll(immediate) {
      this.clearPollTimer()
      if (!this.isAutoPolling || document.hidden) return
      if (immediate) {
        this.fetchRedis()
        return
      }
      this.pollTimer = window.setTimeout(() => {
        this.fetchRedis()
      }, this.pollInterval)
    },
    clearPollTimer() {
      if (this.pollTimer) {
        clearTimeout(this.pollTimer)
        this.pollTimer = null
      }
    },
    handleManualRefresh() {
      this.fetchRedis()
    },
    togglePause() {
      this.paused = !this.paused
      if (this.paused) {
        this.clearPollTimer()
      } else {
        this.fetchRedis()
      }
    },
    handleIntervalChange(val) {
      if (val === 0) {
        this.clearPollTimer()
      } else {
        this.paused = false
        this.scheduleNextPoll(false)
      }
    },
    handleVisibilityChange() {
      if (document.hidden) {
        this.clearPollTimer()
      } else if (this.isAutoPolling) {
        this.fetchRedis()
      }
    },
    clampPercent(val) {
      const num = parseFloat(val)
      if (Number.isNaN(num) || !Number.isFinite(num)) return 0
      return Math.max(0, Math.min(100, num))
    },
    formatPercent(val) {
      return this.clampPercent(val).toFixed(1)
    },
    formatDecimal(val) {
      const num = parseFloat(val)
      if (Number.isNaN(num) || !Number.isFinite(num)) return '0.00'
      return num.toFixed(2)
    },
    formatCount(val) {
      const num = Number(val)
      if (Number.isNaN(num) || !Number.isFinite(num)) return '0'
      return num.toLocaleString()
    },
    calcExpireRatio(row) {
      const keys = Number(row.keys || 0)
      const expires = Number(row.expires || 0)
      if (keys <= 0) return '0.0%'
      return `${(expires * 100 / keys).toFixed(1)}%`
    },
    formatTtl(ms) {
      const val = Number(ms || 0)
      if (val <= 0) return $t('monitor.cache.permanentNone')
      const sec = Math.floor(val / 1000)
      if (sec < 60) return $t('monitor.cache.secS', { sec })
      if (sec < 3600) return $t('monitor.cache.p0Min', { p0: Math.floor(sec / 60) })
      if (sec < 86400) return $t('monitor.cache.p0H', { p0: (sec / 3600).toFixed(1) })
      return $t('monitor.cache.p0D', { p0: (sec / 86400).toFixed(1) })
    }
  }
}
</script>

<style lang="scss" scoped>
.monitor-page {
  min-height: 460px;
}

.monitor-shell {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.monitor-panel {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.tabular {
  font-variant-numeric: tabular-nums;
}

.nowrap {
  white-space: nowrap;
}

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
}

.text-ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.host-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px 16px;
  padding: 14px 18px;
}

.host-identity {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  min-width: 0;
  flex: 1;
}

.live-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  margin-top: 6px;
  flex-shrink: 0;
  background: #94a3b8;

  &.is-active {
    background: #10b981;
    box-shadow: 0 0 0 4px rgba(16, 185, 129, 0.16);
  }
}

.host-primary {
  min-width: 0;
}

.host-title-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 6px;
}

.host-os {
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}

.host-chip {
  font-size: 11.5px;
  color: #475569;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  padding: 1px 6px;
  line-height: 18px;
}

.host-meta-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px 18px;
  font-size: 12.5px;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.meta-label {
  color: #94a3b8;
}

.meta-val {
  color: #334155;
  font-weight: 500;
}

.host-controls {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.update-time {
  font-size: 12px;
  color: #94a3b8;
  margin-right: 4px;
}

.interval-select {
  width: 92px;
}

.kpi-row,
.section-row {
  margin-bottom: -14px;

  :deep(.el-col) {
    margin-bottom: 14px;
  }
}

.kpi-card {
  padding: 16px 18px 13px;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.kpi-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.kpi-title {
  font-size: 13.5px;
  font-weight: 500;
  color: #475569;
}

.health-badge {
  font-size: 11.5px;
  font-weight: 500;
  padding: 1px 8px;
  border-radius: 10px;
  line-height: 18px;

  &.is-ok {
    color: #059669;
    background: #ecfdf5;
  }

  &.is-warn {
    color: #d97706;
    background: #fffbeb;
  }

  &.is-danger {
    color: #dc2626;
    background: #fef2f2;
  }

  &.is-muted {
    color: #64748b;
    background: #f1f5f9;
  }
}

.kpi-body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 62px;
}

.kpi-main {
  min-width: 0;
  flex: 1;
}

.kpi-value {
  font-size: 26px;
  font-weight: 600;
  line-height: 1.15;
  color: #0f172a;
  letter-spacing: -0.5px;
}

.kpi-unit {
  font-size: 13px;
  font-weight: 500;
  color: #64748b;
  margin-left: 4px;
}

.kpi-sub {
  margin-top: 6px;
  font-size: 12.5px;
  color: #64748b;
}

.kpi-foot {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid #f1f5f9;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  color: #64748b;
  white-space: nowrap;
  overflow: hidden;
}

.chart-card,
.detail-card {
  padding: 16px 18px;
  height: 100%;
}

.panel-header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
}

.panel-title {
  font-size: 14.5px;
  font-weight: 600;
  color: #0f172a;
}

.panel-desc {
  margin-left: 8px;
  font-size: 12px;
  color: #94a3b8;
}

.panel-kpi {
  font-size: 15px;
  font-weight: 600;
}

.monitor-chart {
  width: 100% !important;
  height: 245px !important;
}

.command-chart {
  width: 100% !important;
  height: 245px !important;
}

.ks-table {
  width: 100%;

  &::before {
    display: none;
  }
}

.empty-hint {
  padding: 28px 16px;
  text-align: center;
  font-size: 13px;
  color: #64748b;
  background: #f8fafc;
  border-radius: 6px;
}

.error-state {
  padding: 48px 20px;
  text-align: center;
}

.error-icon {
  font-size: 36px;
  color: #f59e0b;
}

.error-title {
  margin-top: 10px;
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}

.error-desc {
  margin: 6px 0 16px;
  font-size: 13px;
  color: #64748b;
}
</style>
