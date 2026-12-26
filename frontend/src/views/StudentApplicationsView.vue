<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getApplications,
  withdrawApplication,
} from '@/api/student'
import { formatDateTime } from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const applications = ref([])
const statusFilter = ref('')
const current = ref(1)
const size = 8
const total = ref(0)

const statusOptions = [
  { value: 'SUBMITTED', label: '已投递' },
  { value: 'VIEWED', label: '已查看' },
  { value: 'SCREENING', label: '筛选中' },
  { value: 'INTERVIEW', label: '面试中' },
  { value: 'OFFER', label: '已录用' },
  { value: 'REJECTED', label: '未通过' },
  { value: 'WITHDRAWN', label: '已撤回' },
]

const statusTypeMap = {
  SUBMITTED: 'info',
  VIEWED: '',
  SCREENING: 'warning',
  INTERVIEW: 'primary',
  OFFER: 'success',
  REJECTED: 'danger',
  WITHDRAWN: 'info',
}

function statusLabel(value) {
  return statusOptions.find((item) => item.value === value)?.label || value
}

function canWithdraw(status) {
  return !['OFFER', 'REJECTED', 'WITHDRAWN'].includes(status)
}

async function loadApplications() {
  loading.value = true
  try {
    const data = await getApplications({
      current: current.value,
      size,
      status: statusFilter.value || undefined,
    })
    applications.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
  } catch {
    applications.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  current.value = 1
  loadApplications()
}

function resetFilter() {
  statusFilter.value = ''
  search()
}

function changePage(page) {
  current.value = page
  loadApplications()
}

async function withdraw(application) {
  try {
    await ElMessageBox.confirm(
      `确定撤回对“${application.jobTitle}”的投递吗？`,
      '撤回投递',
      {
        type: 'warning',
        confirmButtonText: '确认撤回',
        cancelButtonText: '取消',
      },
    )
    await withdrawApplication(application.id)
    ElMessage.success('投递已撤回')
    await loadApplications()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      // 请求拦截器已显示错误。
    }
  }
}

onMounted(loadApplications)
</script>

<template>
  <div class="application-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">APPLICATION TRACKER</span>
        <h1>投递记录</h1>
        <p>查看每份岗位投递的当前状态、企业反馈和面试安排。</p>
      </div>
      <el-tag type="info" effect="plain" size="large">
        共 {{ total }} 条投递
      </el-tag>
    </section>

    <el-card class="filter-card" shadow="never">
      <div class="filter-row">
        <el-select
          v-model="statusFilter"
          clearable
          placeholder="全部投递状态"
          @change="search"
        >
          <el-option
            v-for="item in statusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-button type="primary" icon="Search" @click="search">
          筛选
        </el-button>
        <el-button icon="RefreshLeft" @click="resetFilter">重置</el-button>
      </div>
    </el-card>

    <div v-loading="loading" class="application-list">
      <article
        v-for="application in applications"
        :key="application.id"
        class="application-card"
      >
        <div class="application-head">
          <div>
            <div class="job-title-row">
              <h2>{{ application.jobTitle }}</h2>
              <el-tag
                :type="statusTypeMap[application.status]"
                effect="plain"
                round
              >
                {{ statusLabel(application.status) }}
              </el-tag>
            </div>
            <p>{{ application.companyName }}</p>
          </div>
          <el-button
            type="primary"
            text
            icon="View"
            @click="router.push(`/jobs/${application.jobId}`)"
          >
            查看岗位
          </el-button>
        </div>

        <div class="timeline">
          <div class="timeline-step active">
            <span>投递</span>
            <strong>{{ formatDateTime(application.submittedAt) }}</strong>
          </div>
          <div
            class="timeline-step"
            :class="{ active: application.viewedAt }"
          >
            <span>企业查看</span>
            <strong>{{ formatDateTime(application.viewedAt) }}</strong>
          </div>
          <div
            class="timeline-step"
            :class="{ active: application.interviewAt }"
          >
            <span>面试安排</span>
            <strong>{{ formatDateTime(application.interviewAt) }}</strong>
          </div>
          <div
            class="timeline-step"
            :class="{
              active: ['OFFER', 'REJECTED'].includes(application.status),
            }"
          >
            <span>最终结果</span>
            <strong>{{ statusLabel(application.status) }}</strong>
          </div>
        </div>

        <div class="resume-line">
          <span>投递简历</span>
          <strong>{{ application.resumeName || '简历已删除' }}</strong>
          <span v-if="application.coverLetter" class="cover-letter">
            附言：{{ application.coverLetter }}
          </span>
        </div>

        <el-alert
          v-if="application.enterpriseRemark"
          :title="`企业反馈：${application.enterpriseRemark}`"
          type="info"
          :closable="false"
          show-icon
        />

        <div class="card-footer">
          <span>最后更新：{{ formatDateTime(application.updatedAt) }}</span>
          <el-button
            v-if="canWithdraw(application.status)"
            type="danger"
            plain
            icon="RefreshLeft"
            @click="withdraw(application)"
          >
            撤回投递
          </el-button>
        </div>
      </article>

      <el-empty
        v-if="!applications.length && !loading"
        description="当前筛选条件下没有投递记录"
      >
        <el-button type="primary" @click="router.push('/jobs')">
          去岗位中心投递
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
.application-page {
  display: grid;
  gap: 22px;
}

.page-header {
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

.page-header h1 {
  margin: 9px 0 7px;
  color: #0f172a;
  font-size: 36px;
}

.page-header p {
  margin: 0;
  color: #64748b;
}

.filter-card {
  border: 1px solid #e5e7eb;
  border-radius: 14px;
}

.filter-card :deep(.el-card__body) {
  padding: 16px;
}

.filter-row {
  display: flex;
  gap: 10px;
}

.filter-row .el-select {
  width: 220px;
}

.application-list {
  display: grid;
  gap: 18px;
  min-height: 300px;
}

.application-card {
  padding: 24px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  box-shadow: 0 8px 25px rgb(15 23 42 / 4%);
}

.application-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
}

.job-title-row {
  display: flex;
  gap: 10px;
  align-items: center;
}

.job-title-row h2 {
  margin: 0;
  color: #111827;
  font-size: 21px;
}

.application-head p {
  margin: 7px 0 0;
  color: #64748b;
}

.timeline {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin: 22px 0;
  padding: 16px;
  background: #f8fafc;
  border-radius: 12px;
}

.timeline-step {
  position: relative;
  padding-left: 18px;
  color: #94a3b8;
}

.timeline-step::before {
  position: absolute;
  top: 5px;
  left: 0;
  width: 8px;
  height: 8px;
  content: "";
  background: #cbd5e1;
  border-radius: 50%;
}

.timeline-step.active {
  color: #1d4ed8;
}

.timeline-step.active::before {
  background: #2563eb;
  box-shadow: 0 0 0 4px rgb(37 99 235 / 12%);
}

.timeline-step span,
.timeline-step strong {
  display: block;
}

.timeline-step span {
  font-size: 12px;
}

.timeline-step strong {
  margin-top: 5px;
  color: inherit;
  font-size: 13px;
  font-weight: 600;
}

.resume-line {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  align-items: center;
  margin-bottom: 16px;
  color: #64748b;
  font-size: 13px;
}

.resume-line strong {
  color: #334155;
}

.cover-letter {
  width: 100%;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18px;
  padding-top: 16px;
  color: #94a3b8;
  font-size: 13px;
  border-top: 1px solid #f1f5f9;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
}

@media (max-width: 820px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .timeline {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .filter-row {
    align-items: stretch;
    flex-direction: column;
  }

  .filter-row .el-select {
    width: 100%;
  }

  .timeline {
    grid-template-columns: 1fr;
  }
}
</style>
