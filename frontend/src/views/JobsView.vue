<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getJobs, getSkills } from '@/api/jobs'
import { useAuthStore } from '@/stores/auth'
import {
  formatDateTime,
  formatExperience,
  formatSalary,
} from '@/utils/format'

const router = useRouter()
const authStore = useAuthStore()

const filters = reactive({
  keyword: '',
  category: '',
  city: '',
  salaryMin: undefined,
  salaryMax: undefined,
  skillId: undefined,
  sort: 'latest',
})

const skills = ref([])
const jobs = ref([])
const loading = ref(false)
const current = ref(1)
const size = 9
const total = ref(0)

function buildParams() {
  return {
    current: current.value,
    size,
    keyword: filters.keyword.trim() || undefined,
    category: filters.category.trim() || undefined,
    city: filters.city.trim() || undefined,
    salaryMin: filters.salaryMin,
    salaryMax: filters.salaryMax,
    skillId: filters.skillId,
    sort: filters.sort,
  }
}

async function loadJobs() {
  loading.value = true
  try {
    const data = await getJobs(buildParams())
    jobs.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
  } catch {
    jobs.value = []
  } finally {
    loading.value = false
  }
}

async function loadSkills() {
  if (!authStore.isLoggedIn) {
    return
  }
  try {
    skills.value = await getSkills()
  } catch {
    skills.value = []
  }
}

function search() {
  current.value = 1
  loadJobs()
}

function resetFilters() {
  Object.assign(filters, {
    keyword: '',
    category: '',
    city: '',
    salaryMin: undefined,
    salaryMax: undefined,
    skillId: undefined,
    sort: 'latest',
  })
  search()
}

function changePage(page) {
  current.value = page
  loadJobs()
}

function openJob(jobId) {
  router.push(`/jobs/${jobId}`)
}

onMounted(() => {
  loadJobs()
  loadSkills()
})
</script>

<template>
  <section class="jobs-page">
    <div class="page-heading">
      <div>
        <span class="eyebrow">JOB DISCOVERY</span>
        <h1>发现与能力匹配的岗位</h1>
        <p>按岗位方向、城市、薪资和技能要求快速筛选在线职位。</p>
      </div>
      <el-tag v-if="!authStore.isLoggedIn" type="info" effect="plain">
        登录后可收藏与投递
      </el-tag>
    </div>

    <el-card class="filters-card" shadow="never">
      <el-form :inline="false" @submit.prevent>
        <div class="filters-grid">
          <el-form-item label="关键词">
            <el-input
              v-model="filters.keyword"
              clearable
              placeholder="岗位名称、类别、职责"
              prefix-icon="Search"
              @keyup.enter="search"
            />
          </el-form-item>

          <el-form-item label="岗位类别">
            <el-input
              v-model="filters.category"
              clearable
              placeholder="如：后端开发"
              @keyup.enter="search"
            />
          </el-form-item>

          <el-form-item label="工作城市">
            <el-input
              v-model="filters.city"
              clearable
              placeholder="如：郑州"
              @keyup.enter="search"
            />
          </el-form-item>

          <el-form-item v-if="skills.length" label="技能要求">
            <el-select
              v-model="filters.skillId"
              clearable
              filterable
              placeholder="选择技能"
              style="width: 100%"
            >
              <el-option
                v-for="skill in skills"
                :key="skill.id"
                :label="`${skill.skillName} · ${skill.category}`"
                :value="skill.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="最低月薪（K）">
            <el-input-number
              v-model="filters.salaryMin"
              :min="0"
              :max="200"
              :step="1"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="最高月薪（K）">
            <el-input-number
              v-model="filters.salaryMax"
              :min="0"
              :max="300"
              :step="1"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="排序方式">
            <el-select v-model="filters.sort" style="width: 100%">
              <el-option label="最新发布" value="latest" />
              <el-option label="薪资从高到低" value="salary" />
              <el-option label="浏览量优先" value="popular" />
            </el-select>
          </el-form-item>
        </div>

        <div class="filter-actions">
          <el-button type="primary" icon="Search" @click="search">
            搜索岗位
          </el-button>
          <el-button icon="RefreshLeft" @click="resetFilters">
            重置筛选
          </el-button>
        </div>
      </el-form>
    </el-card>

    <div v-loading="loading" class="results-area">
      <div class="result-summary">
        <div>
          <strong>推荐与搜索岗位</strong>
          <span>共找到 {{ total }} 个岗位</span>
        </div>
        <span class="summary-hint">点击岗位卡片查看完整要求和投递入口</span>
      </div>

      <div v-if="jobs.length" class="job-grid">
        <article
          v-for="job in jobs"
          :key="job.id"
          class="job-card"
          @click="openJob(job.id)"
        >
          <div class="job-card-top">
            <div>
              <h2>{{ job.title }}</h2>
              <p>{{ job.companyName || job.companyShortName || '企业信息待补充' }}</p>
            </div>
            <strong class="salary">{{ formatSalary(job) }}</strong>
          </div>

          <div class="metadata">
            <span><el-icon><Location /></el-icon>{{ job.city }}{{ job.district ? ` · ${job.district}` : '' }}</span>
            <span><el-icon><Briefcase /></el-icon>{{ job.category }}</span>
            <span><el-icon><Reading /></el-icon>{{ job.educationReq || '学历不限' }}</span>
            <span><el-icon><Clock /></el-icon>{{ formatExperience(job) }}</span>
          </div>

          <div class="skill-tags">
            <el-tag
              v-for="skill in job.skills || []"
              :key="skill.skillId"
              effect="plain"
              round
            >
              {{ skill.skillName }}
            </el-tag>
            <span v-if="!job.skills?.length" class="no-skills">
              暂无技能标签
            </span>
          </div>

          <div class="job-card-footer">
            <span>浏览 {{ job.viewCount || 0 }}</span>
            <span>发布于 {{ formatDateTime(job.publishedAt) }}</span>
          </div>
        </article>
      </div>

      <el-empty v-else-if="!loading" description="暂时没有符合条件的岗位">
        <el-button type="primary" @click="resetFilters">清空筛选条件</el-button>
      </el-empty>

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
  </section>
</template>

<style scoped>
.jobs-page {
  display: grid;
  gap: 24px;
}

.page-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
}

.eyebrow {
  color: #2563eb;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.14em;
}

.page-heading h1 {
  margin: 10px 0 8px;
  color: #0f172a;
  font-size: clamp(30px, 4vw, 44px);
  letter-spacing: -0.03em;
}

.page-heading p {
  margin: 0;
  color: #64748b;
}

.filters-card {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.filters-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 2px 18px;
}

.filters-grid :deep(.el-form-item) {
  margin-bottom: 16px;
}

.filter-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
}

.results-area {
  min-height: 280px;
}

.result-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.result-summary strong {
  margin-right: 12px;
  color: #111827;
  font-size: 18px;
}

.result-summary span {
  color: #6b7280;
  font-size: 14px;
}

.summary-hint {
  color: #94a3b8 !important;
}

.job-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.job-card {
  display: flex;
  flex-direction: column;
  min-height: 260px;
  padding: 22px;
  cursor: pointer;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgb(15 23 42 / 4%);
  transition:
    transform 0.2s ease,
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.job-card:hover {
  border-color: #bfdbfe;
  box-shadow: 0 14px 34px rgb(37 99 235 / 12%);
  transform: translateY(-3px);
}

.job-card-top {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  justify-content: space-between;
}

.job-card h2 {
  margin: 0;
  color: #111827;
  font-size: 18px;
  line-height: 1.4;
}

.job-card-top p {
  margin: 7px 0 0;
  color: #64748b;
  font-size: 14px;
}

.salary {
  flex: 0 0 auto;
  color: #dc2626;
  font-size: 17px;
}

.metadata {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 12px;
  margin: 20px 0 16px;
  color: #475569;
  font-size: 13px;
}

.metadata span {
  display: flex;
  gap: 6px;
  align-items: center;
}

.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  align-content: flex-start;
  min-height: 30px;
}

.no-skills {
  color: #94a3b8;
  font-size: 13px;
}

.job-card-footer {
  display: flex;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 18px;
  color: #94a3b8;
  font-size: 12px;
  border-top: 1px solid #f1f5f9;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 28px;
}

@media (max-width: 960px) {
  .filters-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .job-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .page-heading,
  .result-summary {
    align-items: flex-start;
    flex-direction: column;
  }

  .filters-grid,
  .job-grid {
    grid-template-columns: 1fr;
  }

  .summary-hint {
    display: none;
  }
}
</style>
