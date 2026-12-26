<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { getStatisticsOverview } from '@/api/admin'

const loading = ref(true)
const overview = ref({
  totalUsers: 0,
  studentCount: 0,
  enterpriseCount: 0,
  companyCount: 0,
  pendingCompanyCount: 0,
  jobCount: 0,
  onlineJobCount: 0,
  pendingJobCount: 0,
  resumeCount: 0,
  favoriteCount: 0,
  applicationCount: 0,
  applicationStatus: [],
  jobsByCategory: [],
  jobsByCity: [],
  topSkills: [],
  applicationTrend: [],
})

const statusChartRef = ref()
const categoryChartRef = ref()
const skillChartRef = ref()
const trendChartRef = ref()

let statusChart
let categoryChart
let skillChart
let trendChart

const summaryCards = computed(() => [
  {
    label: '平台用户',
    value: overview.value.totalUsers,
    detail: `学生 ${overview.value.studentCount} · 企业 ${overview.value.enterpriseCount}`,
    icon: 'User',
    tone: 'blue',
  },
  {
    label: '招聘岗位',
    value: overview.value.jobCount,
    detail: `在线 ${overview.value.onlineJobCount} · 待审核 ${overview.value.pendingJobCount}`,
    icon: 'Briefcase',
    tone: 'green',
  },
  {
    label: '岗位投递',
    value: overview.value.applicationCount,
    detail: `收藏 ${overview.value.favoriteCount} · 简历 ${overview.value.resumeCount}`,
    icon: 'Promotion',
    tone: 'orange',
  },
  {
    label: '入驻企业',
    value: overview.value.companyCount,
    detail: `待审核 ${overview.value.pendingCompanyCount}`,
    icon: 'OfficeBuilding',
    tone: 'purple',
  },
])

const statusLabels = {
  SUBMITTED: '已投递',
  VIEWED: '已查看',
  SCREENING: '筛选中',
  INTERVIEW: '面试中',
  OFFER: '已录用',
  REJECTED: '未通过',
  WITHDRAWN: '已撤回',
}

function initCharts() {
  statusChart = echarts.init(statusChartRef.value)
  categoryChart = echarts.init(categoryChartRef.value)
  skillChart = echarts.init(skillChartRef.value)
  trendChart = echarts.init(trendChartRef.value)
}

function renderCharts() {
  if (!statusChart) {
    initCharts()
  }

  const statusData = overview.value.applicationStatus.map((item) => ({
    name: statusLabels[item.name] || item.name,
    value: item.value,
  }))

  statusChart.setOption({
    color: [
      '#93c5fd',
      '#60a5fa',
      '#fbbf24',
      '#2563eb',
      '#16a34a',
      '#ef4444',
      '#cbd5e1',
    ],
    tooltip: { trigger: 'item' },
    legend: {
      bottom: 0,
      textStyle: { color: '#64748b' },
    },
    series: [
      {
        type: 'pie',
        radius: ['46%', '70%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: {
          borderColor: '#ffffff',
          borderWidth: 3,
          borderRadius: 5,
        },
        label: {
          formatter: '{b}\n{c}',
          color: '#475569',
        },
        data: statusData,
      },
    ],
  })

  categoryChart.setOption({
    color: ['#2563eb'],
    tooltip: { trigger: 'axis' },
    grid: { left: 35, right: 18, top: 22, bottom: 46 },
    xAxis: {
      type: 'category',
      data: overview.value.jobsByCategory.map((item) => item.name),
      axisLabel: { color: '#64748b', interval: 0, rotate: 20 },
      axisLine: { lineStyle: { color: '#e2e8f0' } },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: '#94a3b8' },
      splitLine: { lineStyle: { color: '#f1f5f9' } },
    },
    series: [
      {
        type: 'bar',
        data: overview.value.jobsByCategory.map((item) => item.value),
        barMaxWidth: 34,
        itemStyle: { borderRadius: [7, 7, 0, 0] },
      },
    ],
  })

  skillChart.setOption({
    color: ['#0ea5e9'],
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 82, right: 24, top: 10, bottom: 20 },
    xAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: '#94a3b8' },
      splitLine: { lineStyle: { color: '#f1f5f9' } },
    },
    yAxis: {
      type: 'category',
      inverse: true,
      data: overview.value.topSkills.map((item) => item.name),
      axisLabel: { color: '#475569' },
      axisLine: { show: false },
      axisTick: { show: false },
    },
    series: [
      {
        type: 'bar',
        data: overview.value.topSkills.map((item) => item.value),
        barMaxWidth: 20,
        itemStyle: { borderRadius: [0, 7, 7, 0] },
      },
    ],
  })

  trendChart.setOption({
    color: ['#16a34a'],
    tooltip: { trigger: 'axis' },
    grid: { left: 35, right: 20, top: 24, bottom: 35 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: overview.value.applicationTrend.map((item) => item.date),
      axisLabel: { color: '#64748b' },
      axisLine: { lineStyle: { color: '#e2e8f0' } },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: '#94a3b8' },
      splitLine: { lineStyle: { color: '#f1f5f9' } },
    },
    series: [
      {
        type: 'line',
        smooth: true,
        symbolSize: 7,
        data: overview.value.applicationTrend.map((item) => item.value),
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(22, 163, 74, .28)' },
              { offset: 1, color: 'rgba(22, 163, 74, .02)' },
            ],
          },
        },
      },
    ],
  })
}

function resizeCharts() {
  statusChart?.resize()
  categoryChart?.resize()
  skillChart?.resize()
  trendChart?.resize()
}

async function loadData() {
  loading.value = true
  try {
    overview.value = await getStatisticsOverview()
    await nextTick()
    if (!statusChart) {
      initCharts()
    }
    renderCharts()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  window.addEventListener('resize', resizeCharts)
  loadData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  statusChart?.dispose()
  categoryChart?.dispose()
  skillChart?.dispose()
  trendChart?.dispose()
})
</script>

<template>
  <div v-loading="loading" class="dashboard-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">ADMIN OVERVIEW</span>
        <h1>数据看板</h1>
        <p>查看平台用户、岗位、投递和技能需求，为运营审核提供数据依据。</p>
      </div>
      <span class="refresh-note">数据实时读取本地数据库</span>
    </section>

    <div class="summary-grid">
      <article
        v-for="card in summaryCards"
        :key="card.label"
        class="summary-card"
        :class="card.tone"
      >
        <div class="summary-icon">
          <el-icon :size="24"><component :is="card.icon" /></el-icon>
        </div>
        <div>
          <span>{{ card.label }}</span>
          <strong>{{ card.value }}</strong>
          <p>{{ card.detail }}</p>
        </div>
      </article>
    </div>

    <div class="chart-grid">
      <el-card shadow="never">
        <template #header>
          <div class="chart-heading">
            <h2>投递状态分布</h2>
            <span>当前全部投递记录</span>
          </div>
        </template>
        <div ref="statusChartRef" class="chart" />
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="chart-heading">
            <h2>岗位类别分布</h2>
            <span>当前在线岗位</span>
          </div>
        </template>
        <div ref="categoryChartRef" class="chart" />
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="chart-heading">
            <h2>热门技能需求</h2>
            <span>在线岗位技能标签出现次数</span>
          </div>
        </template>
        <div ref="skillChartRef" class="chart" />
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="chart-heading">
            <h2>近 14 天投递趋势</h2>
            <span>每日新增投递数量</span>
          </div>
        </template>
        <div ref="trendChartRef" class="chart" />
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.dashboard-page {
  display: grid;
  gap: 22px;
}

.page-header {
  display: flex;
  gap: 24px;
  align-items: flex-end;
  justify-content: space-between;
}

.eyebrow {
  color: #2563eb;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.14em;
}

.page-header h1 {
  margin: 9px 0 7px;
  color: #0f172a;
  font-size: 36px;
}

.page-header p {
  margin: 0;
  color: #64748b;
}

.refresh-note {
  color: #94a3b8;
  font-size: 13px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.summary-card {
  display: flex;
  gap: 16px;
  align-items: center;
  padding: 22px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgb(15 23 42 / 4%);
}

.summary-icon {
  display: grid;
  width: 52px;
  height: 52px;
  color: #2563eb;
  background: #eff6ff;
  border-radius: 14px;
  place-items: center;
}

.summary-card.green .summary-icon {
  color: #16a34a;
  background: #f0fdf4;
}

.summary-card.orange .summary-icon {
  color: #d97706;
  background: #fffbeb;
}

.summary-card.purple .summary-icon {
  color: #7c3aed;
  background: #f5f3ff;
}

.summary-card span,
.summary-card strong,
.summary-card p {
  display: block;
}

.summary-card span {
  color: #64748b;
  font-size: 13px;
}

.summary-card strong {
  margin-top: 4px;
  color: #0f172a;
  font-size: 30px;
  line-height: 1.15;
}

.summary-card p {
  margin: 6px 0 0;
  color: #94a3b8;
  font-size: 12px;
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.chart-grid :deep(.el-card) {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.chart-heading h2 {
  margin: 0;
  color: #111827;
  font-size: 18px;
}

.chart-heading span {
  display: block;
  margin-top: 4px;
  color: #94a3b8;
  font-size: 12px;
}

.chart {
  width: 100%;
  height: 310px;
}

@media (max-width: 980px) {
  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .chart-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 520px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
