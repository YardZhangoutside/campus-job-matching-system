<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getAssessments,
  getLatestAssessment,
  submitAssessment,
} from '@/api/student'
import { formatDateTime } from '@/utils/format'

const loading = ref(true)
const saving = ref(false)
const assessments = ref([])
const latest = ref(null)

const dimensions = [
  { key: 'technical', label: '技术基础', hint: '编程基础、框架理解与项目能力' },
  { key: 'communication', label: '沟通表达', hint: '需求沟通、团队协作与表达能力' },
  { key: 'problemSolving', label: '问题解决', hint: '分析问题和排查故障的能力' },
  { key: 'careerPlanning', label: '职业规划', hint: '职业方向清晰度与求职准备度' },
]

const assessmentTypes = [
  { value: 'COMPREHENSIVE', label: '综合能力测评' },
  { value: 'TECHNICAL', label: '技术能力测评' },
  { value: 'CAREER_INTEREST', label: '职业倾向测评' },
]

const levelLabels = {
  EXCELLENT: '优秀',
  GOOD: '良好',
  MEDIUM: '中等',
  PASS: '合格',
  NEEDS_IMPROVEMENT: '待提升',
}

const form = reactive({
  assessmentType: 'COMPREHENSIVE',
  dimensionScores: {
    technical: 75,
    communication: 75,
    problemSolving: 75,
    careerPlanning: 75,
  },
})

const previewScore = computed(() => {
  const values = Object.values(form.dimensionScores)
  return (
    values.reduce((sum, value) => sum + Number(value), 0) /
    values.length
  ).toFixed(1)
})

function getLevelLabel(level) {
  return levelLabels[level] || level
}

function parseDetail(detail) {
  if (!detail) {
    return {}
  }
  try {
    return typeof detail === 'string' ? JSON.parse(detail) : detail
  } catch {
    return {}
  }
}

function dimensionName(key) {
  return dimensions.find((item) => item.key === key)?.label || key
}

async function loadAssessments() {
  loading.value = true
  try {
    const [history, latestResult] = await Promise.all([
      getAssessments(),
      getLatestAssessment(),
    ])
    assessments.value = history
    latest.value = latestResult
  } catch {
    assessments.value = []
    latest.value = null
  } finally {
    loading.value = false
  }
}

async function submit() {
  saving.value = true
  try {
    const result = await submitAssessment({
      assessmentType: form.assessmentType,
      dimensionScores: {
        ...form.dimensionScores,
      },
    })
    latest.value = result
    ElMessage.success('能力测评提交成功')
    await loadAssessments()
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    saving.value = false
  }
}

onMounted(loadAssessments)
</script>

<template>
  <div v-loading="loading" class="assessment-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">ABILITY ASSESSMENT</span>
        <h1>能力测评</h1>
        <p>从技术、沟通、问题解决和职业规划四个维度评估求职准备度。</p>
      </div>
    </section>

    <div class="assessment-layout">
      <el-card class="form-card" shadow="never">
        <template #header>
          <div class="card-header">
            <div>
              <h2>提交新的测评</h2>
              <span>当前预览得分 {{ previewScore }}</span>
            </div>
            <el-tag type="primary" effect="plain">{{ previewScore }} 分</el-tag>
          </div>
        </template>

        <el-form label-position="top" size="large">
          <el-form-item label="测评类型">
            <el-select
              v-model="form.assessmentType"
              style="width: 100%"
            >
              <el-option
                v-for="item in assessmentTypes"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>

          <div class="dimension-list">
            <div
              v-for="item in dimensions"
              :key="item.key"
              class="dimension-item"
            >
              <div class="dimension-label">
                <div>
                  <strong>{{ item.label }}</strong>
                  <span>{{ item.hint }}</span>
                </div>
                <b>{{ form.dimensionScores[item.key] }}</b>
              </div>
              <el-slider
                v-model="form.dimensionScores[item.key]"
                :min="0"
                :max="100"
                :step="1"
                show-stops
              />
            </div>
          </div>

          <el-button
            class="submit-button"
            type="primary"
            :loading="saving"
            @click="submit"
          >
            提交能力测评
          </el-button>
        </el-form>
      </el-card>

      <div class="latest-area">
        <el-card v-if="latest" class="latest-card" shadow="never">
          <template #header>
            <div class="card-header">
              <h2>最新测评结果</h2>
              <span>{{ formatDateTime(latest.assessedAt) }}</span>
            </div>
          </template>

          <div class="score-overview">
            <el-progress
              type="dashboard"
              :percentage="Number(latest.totalScore)"
              :width="150"
              :stroke-width="12"
              color="#2563eb"
            />
            <div>
              <el-tag
                class="level-tag"
                :type="Number(latest.totalScore) >= 80 ? 'success' : 'warning'"
                round
              >
                {{ getLevelLabel(latest.level) }}
              </el-tag>
              <h3>{{ Number(latest.totalScore).toFixed(2) }} 分</h3>
              <p>
                {{
                  assessmentTypes.find(
                    (item) => item.value === latest.assessmentType,
                  )?.label || latest.assessmentType
                }}
              </p>
            </div>
          </div>

          <div class="score-bars">
            <div
              v-for="(score, key) in parseDetail(latest.detail)"
              :key="key"
              class="score-bar-row"
            >
              <div>
                <span>{{ dimensionName(key) }}</span>
                <strong>{{ Number(score).toFixed(0) }}</strong>
              </div>
              <el-progress
                :percentage="Number(score)"
                :show-text="false"
                :stroke-width="8"
              />
            </div>
          </div>
        </el-card>

        <el-empty v-else description="还没有测评记录" :image-size="90" />
      </div>
    </div>

    <el-card class="history-card" shadow="never">
      <template #header>
        <div class="card-header">
          <h2>测评历史</h2>
          <span>共 {{ assessments.length }} 次记录</span>
        </div>
      </template>

      <div v-if="assessments.length" class="history-list">
        <article
          v-for="item in assessments"
          :key="item.id"
          class="history-item"
        >
          <div class="history-score">
            <strong>{{ Number(item.totalScore).toFixed(1) }}</strong>
            <span>{{ getLevelLabel(item.level) }}</span>
          </div>
          <div class="history-main">
            <div>
              <strong>
                {{
                  assessmentTypes.find(
                    (type) => type.value === item.assessmentType,
                  )?.label || item.assessmentType
                }}
              </strong>
              <span>{{ formatDateTime(item.assessedAt) }}</span>
            </div>
            <div class="mini-dimensions">
              <span
                v-for="(score, key) in parseDetail(item.detail)"
                :key="key"
              >
                {{ dimensionName(key) }} {{ Number(score).toFixed(0) }}
              </span>
            </div>
          </div>
        </article>
      </div>
      <el-empty v-else description="暂无历史测评记录" :image-size="72" />
    </el-card>
  </div>
</template>

<style scoped>
.assessment-page {
  display: grid;
  gap: 22px;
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

.assessment-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(340px, 0.8fr);
  gap: 20px;
  align-items: stretch;
}

.assessment-page :deep(.el-card) {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.card-header > div > h2,
.card-header h2 {
  margin: 0;
  color: #111827;
  font-size: 18px;
}

.card-header span {
  color: #94a3b8;
  font-size: 13px;
}

.dimension-list {
  display: grid;
  gap: 18px;
  margin: 8px 0 24px;
}

.dimension-item {
  padding: 16px 18px 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.dimension-label {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.dimension-label strong,
.dimension-label span {
  display: block;
}

.dimension-label strong {
  color: #1f2937;
}

.dimension-label span {
  margin-top: 3px;
  color: #94a3b8;
  font-size: 12px;
}

.dimension-label b {
  color: #2563eb;
  font-size: 20px;
}

.submit-button {
  width: 100%;
}

.latest-area {
  min-height: 440px;
}

.latest-card {
  height: 100%;
}

.score-overview {
  display: flex;
  gap: 24px;
  align-items: center;
  padding: 8px 0 24px;
}

.score-overview h3 {
  margin: 12px 0 4px;
  color: #0f172a;
  font-size: 30px;
}

.score-overview p {
  margin: 0;
  color: #64748b;
}

.score-bars {
  display: grid;
  gap: 16px;
  padding-top: 20px;
  border-top: 1px solid #f1f5f9;
}

.score-bar-row > div {
  display: flex;
  justify-content: space-between;
  margin-bottom: 7px;
  color: #475569;
  font-size: 13px;
}

.history-list {
  display: grid;
  gap: 10px;
}

.history-item {
  display: flex;
  gap: 16px;
  align-items: center;
  padding: 15px 18px;
  background: #f8fafc;
  border-radius: 12px;
}

.history-score {
  display: grid;
  width: 64px;
  height: 64px;
  text-align: center;
  background: #ffffff;
  border: 1px solid #dbeafe;
  border-radius: 50%;
  place-content: center;
}

.history-score strong,
.history-score span {
  display: block;
}

.history-score strong {
  color: #2563eb;
  font-size: 20px;
}

.history-score span {
  color: #64748b;
  font-size: 10px;
}

.history-main {
  flex: 1;
}

.history-main > div:first-child {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

.history-main > div:first-child span {
  color: #94a3b8;
  font-size: 13px;
}

.mini-dimensions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.mini-dimensions span {
  padding: 4px 8px;
  color: #475569;
  font-size: 12px;
  background: #ffffff;
  border-radius: 999px;
}

@media (max-width: 860px) {
  .assessment-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .score-overview {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
