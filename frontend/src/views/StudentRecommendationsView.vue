<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getRecommendations } from '@/api/student'
import {
  formatExperience,
  formatSalary,
} from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const includeApplied = ref(false)
const recommendations = ref([])
const current = ref(1)
const size = 6
const total = ref(0)

const dimensionMeta = [
  { key: 'skill', label: '技能匹配' },
  { key: 'major', label: '专业相关' },
  { key: 'intention', label: '求职意向' },
  { key: 'behavior', label: '行为偏好' },
  { key: 'assessment', label: '能力测评' },
]

function scorePercent(value) {
  return Math.round(Number(value || 0) * 100)
}

function scoreColor(score) {
  if (score >= 85) {
    return '#16a34a'
  }
  if (score >= 70) {
    return '#2563eb'
  }
  return '#f59e0b'
}

async function loadRecommendations() {
  loading.value = true
  try {
    const data = await getRecommendations({
      current: current.value,
      size,
      includeApplied: includeApplied.value,
    })
    recommendations.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
  } catch {
    recommendations.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function changePage(page) {
  current.value = page
  loadRecommendations()
}

function openJob(jobId) {
  router.push(`/jobs/${jobId}`)
}

watch(includeApplied, () => {
  current.value = 1
  loadRecommendations()
})

onMounted(loadRecommendations)
</script>

<template>
  <div class="recommendation-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">SMART MATCHING</span>
        <h1>个性化岗位推荐</h1>
        <p>综合技能、专业、意向、行为和测评结果，对在线岗位进行排序并解释推荐依据。</p>
      </div>
      <div class="recommendation-controls">
        <el-switch
          v-model="includeApplied"
          active-text="包含已投递岗位"
          inactive-text="排除已投递岗位"
        />
        <el-button
          type="primary"
          icon="Refresh"
          :loading="loading"
          @click="loadRecommendations"
        >
          重新计算
        </el-button>
      </div>
    </section>

    <el-alert
      v-if="!includeApplied && !recommendations.length && !loading"
      title="推荐结果会自动排除你已经投递过的岗位。可以打开“包含已投递岗位”查看完整排序。"
      type="info"
      :closable="false"
      show-icon
    />

    <div v-loading="loading" class="recommendation-list">
      <article
        v-for="item in recommendations"
        :key="item.job.id"
        class="recommendation-card"
      >
        <div class="score-panel">
          <el-progress
            type="circle"
            :percentage="Number(item.matchScore)"
            :width="104"
            :stroke-width="9"
            :color="scoreColor(Number(item.matchScore))"
          />
          <span>综合匹配度</span>
          <el-tag v-if="item.coldStart" type="warning" effect="plain" round>
            冷启动推荐
          </el-tag>
          <el-tag v-if="item.applied" type="info" effect="plain" round>
            已投递
          </el-tag>
        </div>

        <div class="job-content">
          <div class="job-head">
            <div>
              <h2>{{ item.job.title }}</h2>
              <p>
                {{ item.job.companyName || '企业信息待补充' }}
                <span>· {{ item.job.city }}{{ item.job.district ? ` ${item.job.district}` : '' }}</span>
              </p>
            </div>
            <strong class="salary">{{ formatSalary(item.job) }}</strong>
          </div>

          <div class="job-meta">
            <span>{{ item.job.category }}</span>
            <span>{{ item.job.educationReq || '学历不限' }}</span>
            <span>{{ formatExperience(item.job) }}</span>
          </div>

          <div class="score-breakdown">
            <div
              v-for="dimension in dimensionMeta"
              :key="dimension.key"
              class="breakdown-item"
            >
              <div>
                <span>{{ dimension.label }}</span>
                <b>{{ scorePercent(item.dimensionScores?.[dimension.key]) }}%</b>
              </div>
              <el-progress
                :percentage="scorePercent(item.dimensionScores?.[dimension.key])"
                :show-text="false"
                :stroke-width="6"
              />
            </div>
          </div>

          <div class="explanation-grid">
            <div>
              <span class="label">命中技能</span>
              <div class="skill-tags">
                <el-tag
                  v-for="skill in item.matchedSkills"
                  :key="skill"
                  type="success"
                  effect="plain"
                  size="small"
                >
                  {{ skill }}
                </el-tag>
                <span v-if="!item.matchedSkills?.length" class="muted">暂无</span>
              </div>
            </div>
            <div>
              <span class="label">缺失技能</span>
              <div class="skill-tags">
                <el-tag
                  v-for="skill in item.missingSkills"
                  :key="skill"
                  type="danger"
                  effect="plain"
                  size="small"
                >
                  {{ skill }}
                </el-tag>
                <span v-if="!item.missingSkills?.length" class="muted">
                  已覆盖主要技能
                </span>
              </div>
            </div>
          </div>

          <div class="reasons">
            <span
              v-for="reason in item.reasons"
              :key="reason"
              class="reason-item"
            >
              <el-icon><CircleCheck /></el-icon>{{ reason }}
            </span>
          </div>

          <div class="card-footer">
            <span>共 {{ item.job.skills?.length || 0 }} 项技能要求</span>
            <el-button
              type="primary"
              icon="View"
              @click="openJob(item.job.id)"
            >
              查看岗位详情
            </el-button>
          </div>
        </div>
      </article>

      <el-empty
        v-if="!recommendations.length && !loading"
        description="当前没有可推荐的在线岗位"
        :image-size="110"
      >
        <el-button
          v-if="!includeApplied"
          type="primary"
          @click="includeApplied = true"
        >
          包含已投递岗位查看
        </el-button>
      </el-empty>
    </div>

    <div v-if="total > size" class="pagination-wrap">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :current-page="current"
        :page-size="size"
        :total="total"
        @current-change="changePage"
      />
    </div>
  </div>
</template>

<style scoped>
.recommendation-page {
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
  max-width: 700px;
  margin: 0;
  color: #64748b;
}

.recommendation-controls {
  display: flex;
  gap: 12px;
  align-items: center;
}

.recommendation-list {
  display: grid;
  gap: 18px;
  min-height: 320px;
}

.recommendation-card {
  display: grid;
  grid-template-columns: 170px minmax(0, 1fr);
  overflow: hidden;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  box-shadow: 0 8px 26px rgb(15 23 42 / 4%);
}

.score-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: center;
  justify-content: center;
  padding: 24px 16px;
  background:
    radial-gradient(circle at 50% 10%, rgb(96 165 250 / 18%), transparent 42%),
    #f8fbff;
  border-right: 1px solid #e5e7eb;
}

.score-panel > span {
  color: #64748b;
  font-size: 13px;
}

.job-content {
  padding: 24px;
}

.job-head {
  display: flex;
  gap: 18px;
  align-items: flex-start;
  justify-content: space-between;
}

.job-head h2 {
  margin: 0;
  color: #111827;
  font-size: 21px;
}

.job-head p {
  margin: 7px 0 0;
  color: #64748b;
}

.salary {
  flex: 0 0 auto;
  color: #dc2626;
  font-size: 19px;
}

.job-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 16px 0;
}

.job-meta span {
  padding: 5px 9px;
  color: #475569;
  font-size: 12px;
  background: #f1f5f9;
  border-radius: 999px;
}

.score-breakdown {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
  padding: 16px;
  background: #f8fafc;
  border-radius: 12px;
}

.breakdown-item > div {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
  color: #64748b;
  font-size: 12px;
}

.breakdown-item b {
  color: #334155;
}

.explanation-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
  margin-top: 18px;
}

.label {
  display: block;
  margin-bottom: 8px;
  color: #64748b;
  font-size: 12px;
  font-weight: 700;
}

.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  min-height: 24px;
}

.muted {
  color: #94a3b8;
  font-size: 12px;
}

.reasons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  margin-top: 16px;
}

.reason-item {
  display: inline-flex;
  gap: 5px;
  align-items: center;
  color: #475569;
  font-size: 13px;
}

.reason-item .el-icon {
  color: #16a34a;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20px;
  padding-top: 16px;
  color: #94a3b8;
  font-size: 13px;
  border-top: 1px solid #f1f5f9;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
}

@media (max-width: 920px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .recommendation-card {
    grid-template-columns: 140px minmax(0, 1fr);
  }

  .score-breakdown {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .recommendation-controls {
    align-items: flex-start;
    flex-direction: column;
  }

  .recommendation-card {
    grid-template-columns: 1fr;
  }

  .score-panel {
    border-right: 0;
    border-bottom: 1px solid #e5e7eb;
  }

  .job-head {
    flex-direction: column;
  }

  .score-breakdown,
  .explanation-grid {
    grid-template-columns: 1fr;
  }
}
</style>
