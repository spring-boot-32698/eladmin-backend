<template>
  <div class="charts-page">
    <div class="charts-shell">
      <section class="panel-card gallery-header">
        <div class="header-main">
          <h2 class="gallery-title">{{ $t('components.echarts.chartExamples') }}</h2>
          <p class="gallery-desc">
            {{ $t('components.echarts.built') }} <code>BaseChart</code> {{ $t('common.and') }} <code>chartTheme</code> {{ $t('components.echarts.upgradedECharts6WithAutomatic') }}
          </p>
        </div>
        <el-button
          size="small"
          type="primary"
          plain
          icon="Refresh"
          @click="refreshMockData"
        >
          {{ $t('components.echarts.refreshSampleData') }}
        </el-button>
      </section>

      <el-row :gutter="20">
        <el-col
          v-for="item in chartCards"
          :key="item.key"
          :xs="24"
          :sm="24"
          :lg="12"
          class="chart-col"
        >
          <section class="panel-card chart-card">
            <div class="card-header">
              <div class="card-title-group">
                <h3 class="card-title">{{ item.title }}</h3>
                <span class="card-subtitle">{{ item.subtitle }}</span>
              </div>
              <span class="type-tag">{{ item.tag }}</span>
            </div>
            <base-chart :option="item.option" height="300px" />
          </section>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script>
import BaseChart from '@/components/Echarts/BaseChart.vue'
import {
  PALETTE,
  CHART_COLORS,
  BASE_TOOLTIP,
  BASE_AXIS_LABEL,
  BASE_AXIS_LINE,
  BASE_SPLIT_LINE,
  BASE_LEGEND,
  createAreaGradient,
  createHorizontalGradient
} from '@/components/Echarts/chartTheme'

import { t as $t } from '@/i18n'
function randomInRange(min, max) {
  return Math.floor(Math.random() * (max - min + 1)) + min
}

function createInitialState() {
  return {
    uvList: [1820, 2140, 1980, 2460, 2790, 2320, 2680],
    pvList: [5420, 6180, 5890, 7120, 7840, 6650, 7490],
    quarterRevenue: [320, 412, 486, 548],
    quarterCost: [215, 268, 304, 336],
    sourceValues: [
      { value: 3350, name: $t('components.echarts.direct') },
      { value: 2480, name: $t('components.echarts.searchEngine') },
      { value: 1960, name: $t('components.echarts.internalSystem') },
      { value: 1240, name: $t('components.echarts.partners') },
      { value: 820, name: $t('components.echarts.emailMarketing') }
    ],
    moduleRanks: [1420, 1890, 2360, 2840, 3420, 4180],
    requestCounts: [42, 56, 51, 64, 72, 34, 29],
    avgLatency: [38, 42, 39, 46, 52, 31, 28],
    completionRate: 78
  }
}

export default {
  name: 'Echarts',
  components: {
    BaseChart
  },
  data() {
    return {
      mock: createInitialState()
    }
  },
  computed: {
    trendAreaOption() {
      return {
        color: [PALETTE.primary, PALETTE.teal],
        tooltip: {
          ...BASE_TOOLTIP,
          trigger: 'axis'
        },
        legend: {
          ...BASE_LEGEND,
          top: 0,
          right: 4,
          data: [$t('components.echarts.pageViewsPv'), $t('components.echarts.uniqueVisitorsUv')]
        },
        grid: {
          top: 38,
          left: 10,
          right: 16,
          bottom: 8,
          containLabel: true
        },
        xAxis: {
          type: 'category',
          boundaryGap: false,
          data: [$t('common.mon'), $t('common.tue'), $t('common.wed'), $t('common.thu'), $t('common.fri'), $t('common.sat'), $t('common.sun')],
          axisLine: BASE_AXIS_LINE,
          axisTick: { show: false },
          axisLabel: BASE_AXIS_LABEL
        },
        yAxis: {
          type: 'value',
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: BASE_AXIS_LABEL,
          splitLine: BASE_SPLIT_LINE
        },
        series: [
          {
            name: $t('components.echarts.pageViewsPv'),
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            showSymbol: false,
            lineStyle: { width: 2.5 },
            areaStyle: {
              color: createAreaGradient(PALETTE.primary, 0.22, 0.02)
            },
            data: this.mock.pvList
          },
          {
            name: $t('components.echarts.uniqueVisitorsUv'),
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            showSymbol: false,
            lineStyle: { width: 2.5 },
            areaStyle: {
              color: createAreaGradient(PALETTE.teal, 0.18, 0.02)
            },
            data: this.mock.uvList
          }
        ]
      }
    },
    groupedBarOption() {
      return {
        color: [PALETTE.primary, PALETTE.indigo],
        tooltip: {
          ...BASE_TOOLTIP,
          trigger: 'axis',
          axisPointer: { type: 'shadow' }
        },
        legend: {
          ...BASE_LEGEND,
          top: 0,
          right: 4,
          data: [$t('components.echarts.revenue'), $t('components.echarts.operatingCost')]
        },
        grid: {
          top: 38,
          left: 10,
          right: 12,
          bottom: 8,
          containLabel: true
        },
        xAxis: {
          type: 'category',
          data: [$t('components.echarts.q1'), $t('components.echarts.q2'), $t('components.echarts.q3'), $t('components.echarts.q4')],
          axisLine: BASE_AXIS_LINE,
          axisTick: { show: false },
          axisLabel: BASE_AXIS_LABEL
        },
        yAxis: {
          type: 'value',
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: {
            ...BASE_AXIS_LABEL,
            formatter: $t('components.echarts.value10k')
          },
          splitLine: BASE_SPLIT_LINE
        },
        series: [
          {
            name: $t('components.echarts.revenue'),
            type: 'bar',
            barMaxWidth: 22,
            itemStyle: {
              borderRadius: [4, 4, 0, 0]
            },
            data: this.mock.quarterRevenue
          },
          {
            name: $t('components.echarts.operatingCost'),
            type: 'bar',
            barMaxWidth: 22,
            itemStyle: {
              borderRadius: [4, 4, 0, 0]
            },
            data: this.mock.quarterCost
          }
        ]
      }
    },
    ringPieOption() {
      const total = this.mock.sourceValues.reduce((sum, item) => sum + item.value, 0)
      return {
        color: CHART_COLORS,
        title: {
          text: total.toLocaleString(),
          subtext: $t('components.echarts.totalVisits'),
          left: 'center',
          top: '35%',
          itemGap: 4,
          textStyle: {
            fontSize: 22,
            fontWeight: 600,
            color: PALETTE.textMain
          },
          subtextStyle: {
            fontSize: 12,
            color: PALETTE.textMuted
          }
        },
        tooltip: {
          ...BASE_TOOLTIP,
          trigger: 'item',
          formatter: '{b}: {c} ({d}%)'
        },
        legend: {
          ...BASE_LEGEND,
          bottom: 2,
          left: 'center',
          itemGap: 14,
          data: this.mock.sourceValues.map(item => item.name)
        },
        series: [
          {
            name: $t('components.echarts.trafficSource'),
            type: 'pie',
            radius: ['52%', '74%'],
            center: ['50%', '43%'],
            avoidLabelOverlap: true,
            label: { show: false },
            labelLine: { show: false },
            itemStyle: {
              borderColor: '#ffffff',
              borderWidth: 2
            },
            data: this.mock.sourceValues
          }
        ]
      }
    },
    rankingBarOption() {
      return {
        tooltip: {
          ...BASE_TOOLTIP,
          trigger: 'axis',
          axisPointer: { type: 'shadow' }
        },
        grid: {
          top: 12,
          left: 10,
          right: 42,
          bottom: 8,
          containLabel: true
        },
        xAxis: {
          type: 'value',
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: BASE_AXIS_LABEL,
          splitLine: BASE_SPLIT_LINE
        },
        yAxis: {
          type: 'category',
          data: [$t('common.cacheMonitor'), $t('common.scheduledJobs'), $t('common.codeGenerator'), $t('common.dictionaries'), $t('common.roles'), $t('common.users')],
          axisLine: BASE_AXIS_LINE,
          axisTick: { show: false },
          axisLabel: {
            ...BASE_AXIS_LABEL,
            color: PALETTE.textSecondary
          }
        },
        series: [
          {
            name: $t('components.echarts.visits'),
            type: 'bar',
            barWidth: 14,
            itemStyle: {
              borderRadius: [0, 4, 4, 0],
              color: createHorizontalGradient(PALETTE.primary, PALETTE.sky)
            },
            label: {
              show: true,
              position: 'right',
              color: PALETTE.textMuted,
              fontSize: 12
            },
            data: this.mock.moduleRanks
          }
        ]
      }
    },
    mixedComboOption() {
      return {
        color: [PALETTE.primary, PALETTE.amber],
        tooltip: {
          ...BASE_TOOLTIP,
          trigger: 'axis',
          axisPointer: { type: 'cross' }
        },
        legend: {
          ...BASE_LEGEND,
          top: 0,
          left: 'center',
          data: [$t('components.echarts.requestsThousands'), $t('components.echarts.avgLatencyMs')]
        },
        grid: {
          top: 52,
          left: 12,
          right: 12,
          bottom: 8,
          containLabel: true
        },
        xAxis: {
          type: 'category',
          data: [$t('common.mon'), $t('common.tue'), $t('common.wed'), $t('common.thu'), $t('common.fri'), $t('common.sat'), $t('common.sun')],
          axisLine: BASE_AXIS_LINE,
          axisTick: { show: false },
          axisLabel: BASE_AXIS_LABEL
        },
        yAxis: [
          {
            type: 'value',
            name: $t('components.echarts.thousands'),
            nameTextStyle: {
              color: PALETTE.textMuted,
              fontSize: 11
            },
            axisLine: { show: false },
            axisTick: { show: false },
            axisLabel: BASE_AXIS_LABEL,
            splitLine: BASE_SPLIT_LINE
          },
          {
            type: 'value',
            name: $t('components.echarts.latencyMs'),
            min: 0,
            max: 80,
            nameTextStyle: {
              color: PALETTE.textMuted,
              fontSize: 11
            },
            axisLine: { show: false },
            axisTick: { show: false },
            axisLabel: BASE_AXIS_LABEL,
            splitLine: { show: false }
          }
        ],
        series: [
          {
            name: $t('components.echarts.requestsThousands'),
            type: 'bar',
            barMaxWidth: 20,
            itemStyle: {
              borderRadius: [4, 4, 0, 0]
            },
            data: this.mock.requestCounts
          },
          {
            name: $t('components.echarts.avgLatencyMs'),
            type: 'line',
            yAxisIndex: 1,
            smooth: true,
            symbol: 'circle',
            symbolSize: 7,
            lineStyle: { width: 2.5 },
            data: this.mock.avgLatency
          }
        ]
      }
    },
    gaugeOption() {
      const rate = this.mock.completionRate
      const ratio = Number((rate / 100).toFixed(2))
      return {
        tooltip: {
          ...BASE_TOOLTIP,
          formatter: '{b}: {c}%'
        },
        series: [
          {
            name: $t('components.echarts.taskCompletion'),
            type: 'gauge',
            radius: '86%',
            center: ['50%', '55%'],
            startAngle: 210,
            endAngle: -30,
            min: 0,
            max: 100,
            splitNumber: 5,
            axisLine: {
              lineStyle: {
                width: 14,
                color: [
                  [ratio, PALETTE.primary],
                  [1, '#e2e8f0']
                ]
              }
            },
            pointer: {
              width: 5,
              length: '50%'
            },
            itemStyle: {
              color: PALETTE.textMain
            },
            axisTick: {
              show: false
            },
            splitLine: {
              length: 12,
              lineStyle: {
                color: '#cbd5e1',
                width: 1.5
              }
            },
            axisLabel: {
              color: PALETTE.textMuted,
              fontSize: 11,
              distance: 10
            },
            title: {
              offsetCenter: [0, '68%'],
              fontSize: 13,
              color: PALETTE.textMuted
            },
            detail: {
              valueAnimation: true,
              offsetCenter: [0, '40%'],
              formatter: '{value}%',
              fontSize: 28,
              fontWeight: 600,
              color: PALETTE.textMain
            },
            data: [
              {
                value: rate,
                name: $t('components.echarts.monthlyTargetCompletionRate')
              }
            ]
          }
        ]
      }
    },
    chartCards() {
      return [
        {
          key: 'trend',
          title: $t('components.echarts.trafficTrendAreaChart'),
          subtitle: $t('components.echarts.pageViewsUniqueVisitorsOver'),
          tag: $t('components.echarts.lineAreaChart'),
          option: this.trendAreaOption
        },
        {
          key: 'bar',
          title: $t('components.echarts.quarterlyRevenueVsCost'),
          subtitle: $t('components.echarts.quarterlyRevenueOperatingExpenses'),
          tag: $t('components.echarts.groupedBarChart'),
          option: this.groupedBarOption
        },
        {
          key: 'pie',
          title: $t('components.echarts.trafficSourceShare'),
          subtitle: $t('components.echarts.contributionBreakdownByTrafficSource'),
          tag: $t('components.echarts.donutChart'),
          option: this.ringPieOption
        },
        {
          key: 'rank',
          title: $t('components.echarts.mostVisitedModules'),
          subtitle: $t('components.echarts.cumulativeVisitsMainAdminModules'),
          tag: $t('components.echarts.horizontalBarChart'),
          option: this.rankingBarOption
        },
        {
          key: 'combo',
          title: $t('components.echarts.apiRequestsAverageLatency'),
          subtitle: $t('components.echarts.dualYAxesThroughputResponse'),
          tag: $t('components.echarts.barLineComboChart'),
          option: this.mixedComboOption
        },
        {
          key: 'gauge',
          title: $t('components.echarts.monthlyTaskCompletion'),
          subtitle: $t('components.echarts.progressPlannedTasksMonth'),
          tag: $t('components.echarts.gauge'),
          option: this.gaugeOption
        }
      ]
    }
  },
  methods: {
    refreshMockData() {
      const uv = Array.from({ length: 7 }, () => randomInRange(1500, 3200))
      const pv = uv.map(val => Math.round(val * (2.6 + Math.random() * 0.5)))
      const rev = Array.from({ length: 4 }, () => randomInRange(300, 620))
      const cost = rev.map(val => Math.round(val * (0.58 + Math.random() * 0.12)))
      const rankVals = Array.from({ length: 6 }, () => randomInRange(1200, 4800)).sort((a, b) => a - b)

      this.mock = {
        uvList: uv,
        pvList: pv,
        quarterRevenue: rev,
        quarterCost: cost,
        sourceValues: [
          { value: randomInRange(2600, 3800), name: $t('components.echarts.direct') },
          { value: randomInRange(1800, 2800), name: $t('components.echarts.searchEngine') },
          { value: randomInRange(1400, 2200), name: $t('components.echarts.internalSystem') },
          { value: randomInRange(900, 1500), name: $t('components.echarts.partners') },
          { value: randomInRange(500, 1000), name: $t('components.echarts.emailMarketing') }
        ],
        moduleRanks: rankVals,
        requestCounts: Array.from({ length: 7 }, () => randomInRange(28, 86)),
        avgLatency: Array.from({ length: 7 }, () => randomInRange(24, 62)),
        completionRate: randomInRange(62, 95)
      }
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.charts-page {
  min-height: calc(100vh - 84px);
  padding: 20px 24px 36px;
  background-color: #f5f7fa;
}

.charts-shell {
  max-width: 1440px;
  margin: 0 auto;
}

.panel-card {
  background: #ffffff;
  border: 1px solid #ebeef5;
  border-radius: 10px;
}

.gallery-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 14px;
  padding: 16px 20px;
  margin-bottom: 18px;
}

.header-main {
  min-width: 0;
}

.gallery-title {
  margin: 0;
  font-size: 17px;
  font-weight: 600;
  color: #0f172a;
}

.gallery-desc {
  margin: 4px 0 0;
  font-size: 13px;
  color: #64748b;

  code {
    padding: 1px 6px;
    font-size: 12px;
    color: #1e293b;
    background: #f1f5f9;
    border-radius: 4px;
  }
}

.chart-col {
  margin-bottom: 20px;
}

.chart-card {
  padding: 18px 20px 14px;
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.card-title-group {
  min-width: 0;
}

.card-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
  line-height: 1.4;
}

.card-subtitle {
  display: inline-block;
  margin-top: 3px;
  font-size: 12.5px;
  color: #94a3b8;
}

.type-tag {
  flex-shrink: 0;
  font-size: 12px;
  color: #475569;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 2px 9px;
}

@media (max-width: 768px) {
  .charts-page {
    padding: 14px;
  }
}
</style>
