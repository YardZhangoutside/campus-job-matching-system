<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getEnterpriseApplication,
  getEnterpriseApplications,
  getEnterpriseJobs,
  updateEnterpriseApplicationStatus,
} from '@/api/enterprise'
import { downloadResumeFile } from '@/api/student'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const detailLoading = ref(false)
const updating = ref(false)
const applications = ref([])
const jobs = ref([])
const current = ref(1)
const size = 8
const total = ref(0)
const statusFilter = ref('')
const jobFilter = ref(undefined)

const detailVisible = ref(false)
const selected = ref(null)
const statusDialogVisible = ref(false)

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

const transitions = {
  SUBMITTED: ['VIEWED', 'SCREENING', 'REJECTED'],
  VIEWED: ['SCREENING', 'INTERVIEW', 'REJECTED'],
  SCREENING: ['INTERVIEW', 'REJECTED'],
  INTERVIEW: ['OFFER', 'REJECTED'],
  OFFER: [],
  REJECTED: [],
  WITHDRAWN: [],
}

const statusForm = reactive({
  status: '',
  remark: '',
  interviewAt: '',
})

const availableStatuses = computed(() => {
  const currentStatus =
    selected.value?.status || statusForm.currentStatus || ''
  return (transitions[currentStatus] || []).map((value) => ({
    value,
    label: statusLabel(value),
  }))
})

function statusLabel(status) {
  return statusOptions.find((item) => item.value === status)?.label || status
}

function canProcess(application) {
  return (transitions[application.status] || []).length > 0
}

async function loadJobs() {
  try {
    const data = await getEnterpriseJobs({
      current: 1,
      size: 100,
    })
    jobs.value = data.records || []
  } catch {
    jobs.value = []
  }
}

async function loadApplications() {
  loading.value = true
  try {
    const data = await getEnterpriseApplications({
      current: current.value,
      size,
      status: statusFilter.value || undefined,
      jobId: jobFilter.value,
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
  jobFilter.value = undefined
  search()
}

function changePage(page) {
  current.value = page
  loadApplications()
}

async function openDetail(application) {
  detailLoading.value = true
  detailVisible.value = true
  try {
    selected.value = await getEnterpriseApplication(application.id)
    await loadApplications()
  } catch {
    detailVisible.value = false
  } finally {
    detailLoading.value = false
  }
}

function openStatusDialog(application) {
  selected.value = application
  statusForm.status = ''
  statusForm.remark = ''
  statusForm.interviewAt = ''
  statusDialogVisible.value = true
}

async function submitStatus() {
  if (!statusForm.status) {
    ElMessage.warning('请选择目标状态')
    return
  }
  if (
    statusForm.status === 'INTERVIEW' &&
    !statusForm.interviewAt
  ) {
    ElMessage.warning('安排面试时必须填写面试时间')
    return
  }

  updating.value = true
  try {
    await updateEnterpriseApplicationStatus(selected.value.id, {
      status: statusForm.status,
      remark: statusForm.remark.trim() || undefined,
      interviewAt: statusForm.interviewAt || undefined,
    })
    ElMessage.success('投递状态更新成功')
    statusDialogVisible.value = false
    await loadApplications()
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    updating.value = false
  }
}

async function downloadResume(application) {
  if (!application.fileUrl) {
    ElMessage.warning('该候选人未上传简历文件')
    return
  }
  try {
    const blob = await downloadResumeFile(application.fileUrl)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = application.fileName || application.resumeName || 'resume'
    link.click()
    URL.revokeObjectURL(url)
  } catch {
    ElMessage.error('简历文件下载失败')
  }
}

onMounted(() => {
  loadJobs()
  loadApplications()
})
</script>

<template>
  <div class="enterprise-applications-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">RECRUITMENT PIPELINE</span>
        <h1>投递处理</h1>
        <p>查看候选人简历，推进筛选、面试、录用或驳回状态。</p>
      </div>
      <el-tag type="info" effect="plain" size="large">
        共 {{ total }} 条投递
      </el-tag>
    </section>

    <el-card class="filter-card" shadow="never">
      <div class="filters">
        <el-select
          v-model="jobFilter"
          clearable
          placeholder="全部岗位"
        >
          <el-option
            v-for="job in jobs"
            :key="job.id"
            :label="job.title"
            :value="job.id"
          />
        </el-select>
        <el-select
          v-model="statusFilter"
          clearable
          placeholder="全部投递状态"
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
        <div class="candidate-avatar">
          {{ (application.studentRealName || application.studentUsername || '?').slice(0, 1) }}
        </div>

        <div class="candidate-main">
          <div class="candidate-head">
            <div>
              <h2>
                {{ application.studentRealName || application.studentUsername }}
                <el-tag
                  :type="statusTypeMap[application.status]"
                  effect="plain"
                  round
                >
                  {{ statusLabel(application.status) }}
                </el-tag>
              </h2>
              <p>
                投递岗位：<strong>{{ application.jobTitle }}</strong>
              </p>
            </div>
            <span>投递于 {{ formatDateTime(application.submittedAt) }}</span>
          </div>

          <div class="candidate-tags">
            <span v-if="application.studentCollege">
              {{ application.studentCollege }}
            </span>
            <span v-if="application.studentMajor">
              {{ application.studentMajor }}
            </span>
            <span v-if="application.studentEmail">
              {{ application.studentEmail }}
            </span>
            <span v-if="application.studentPhone">
              {{ application.studentPhone }}
            </span>
          </div>

          <p class="resume-summary">
            {{ application.parsedText || '候选人暂未填写简历摘要' }}
          </p>

          <div class="application-footer">
            <div class="status-note">
              <span v-if="application.interviewAt">
                面试时间：{{ formatDateTime(application.interviewAt) }}
              </span>
              <span v-if="application.enterpriseRemark">
                企业反馈：{{ application.enterpriseRemark }}
              </span>
            </div>
            <div class="row-actions">
              <el-button
                type="primary"
                plain
                icon="Document"
                @click="openDetail(application)"
              >
                查看简历
              </el-button>
              <el-button
                v-if="canProcess(application)"
                type="primary"
                icon="EditPen"
                @click="openStatusDialog(application)"
              >
                处理进度
              </el-button>
            </div>
          </div>
        </div>
      </article>

      <el-empty
        v-if="!applications.length && !loading"
        description="当前没有符合条件的投递"
      />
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

    <el-drawer
      v-model="detailVisible"
      title="候选人简历"
      size="min(680px, 92vw)"
      destroy-on-close
    >
      <div v-loading="detailLoading" class="drawer-content">
        <template v-if="selected">
          <div class="drawer-profile">
            <div class="candidate-avatar large">
              {{ (selected.studentRealName || selected.studentUsername || '?').slice(0, 1) }}
            </div>
            <div>
              <h2>{{ selected.studentRealName || selected.studentUsername }}</h2>
              <p>
                {{ selected.studentCollege || '未填写学院' }}
                · {{ selected.studentMajor || '未填写专业' }}
              </p>
              <div class="contact-line">
                <span>{{ selected.studentPhone || '未填写手机号' }}</span>
                <span>{{ selected.studentEmail || '未填写邮箱' }}</span>
              </div>
            </div>
          </div>

          <el-descriptions :column="2" border>
            <el-descriptions-item label="投递岗位">
              {{ selected.jobTitle }}
            </el-descriptions-item>
            <el-descriptions-item label="当前状态">
              {{ statusLabel(selected.status) }}
            </el-descriptions-item>
            <el-descriptions-item label="使用简历">
              {{ selected.resumeName || '未选择简历' }}
            </el-descriptions-item>
            <el-descriptions-item label="投递时间">
              {{ formatDateTime(selected.submittedAt) }}
            </el-descriptions-item>
          </el-descriptions>

          <section class="drawer-section">
            <h3>求职附言</h3>
            <p>{{ selected.coverLetter || '候选人未填写求职附言' }}</p>
          </section>

          <section class="drawer-section">
            <div class="section-heading">
              <h3>简历摘要</h3>
              <el-button
                v-if="selected.fileUrl"
                type="primary"
                plain
                icon="Download"
                @click="downloadResume(selected)"
              >
                下载简历文件
              </el-button>
            </div>
            <p>{{ selected.parsedText || '暂无简历摘要' }}</p>
            <div v-if="selected.fileName" class="file-name">
              <el-icon><Document /></el-icon>
              {{ selected.fileName }}
            </div>
          </section>

          <el-alert
            v-if="selected.enterpriseRemark"
            :title="`当前企业反馈：${selected.enterpriseRemark}`"
            type="info"
            :closable="false"
            show-icon
          />

          <div v-if="canProcess(selected)" class="drawer-actions">
            <el-button
              type="primary"
              @click="
                detailVisible = false;
                openStatusDialog(selected)
              "
            >
              处理该投递
            </el-button>
          </div>
        </template>
      </div>
    </el-drawer>

    <el-dialog
      v-model="statusDialogVisible"
      title="更新投递状态"
      width="min(520px, calc(100vw - 32px))"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="候选人">
          <el-input
            :model-value="
              `${selected?.studentRealName || selected?.studentUsername || ''} · ${selected?.jobTitle || ''}`
            "
            disabled
          />
        </el-form-item>
        <el-form-item label="目标状态" required>
          <el-select
            v-model="statusForm.status"
            placeholder="请选择目标状态"
            style="width: 100%"
          >
            <el-option
              v-for="item in availableStatuses"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item
          v-if="statusForm.status === 'INTERVIEW'"
          label="面试时间"
          required
        >
          <el-date-picker
            v-model="statusForm.interviewAt"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            placeholder="选择面试时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="处理意见">
          <el-input
            v-model="statusForm.remark"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="填写面试安排、录用说明或驳回原因"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="updating"
          @click="submitStatus"
        >
          确认更新
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.enterprise-applications-page {
  display: grid;
  gap: 20px;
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

.filter-card {
  border: 1px solid #e5e7eb;
  border-radius: 14px;
}

.filter-card :deep(.el-card__body) {
  padding: 16px;
}

.filters {
  display: grid;
  grid-template-columns: repeat(2, 220px) auto auto;
  gap: 10px;
}

.application-list {
  display: grid;
  gap: 16px;
  min-height: 300px;
}

.application-card {
  display: grid;
  grid-template-columns: 64px minmax(0, 1fr);
  gap: 18px;
  padding: 22px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  box-shadow: 0 8px 25px rgb(15 23 42 / 4%);
}

.candidate-avatar {
  display: grid;
  width: 56px;
  height: 56px;
  color: #ffffff;
  font-size: 22px;
  font-weight: 700;
  background: linear-gradient(135deg, #1d4ed8, #60a5fa);
  border-radius: 16px;
  place-items: center;
}

.candidate-avatar.large {
  width: 72px;
  height: 72px;
  font-size: 28px;
}

.candidate-head {
  display: flex;
  gap: 18px;
  align-items: flex-start;
  justify-content: space-between;
}

.candidate-head h2 {
  display: flex;
  gap: 10px;
  align-items: center;
  margin: 0;
  color: #111827;
  font-size: 20px;
}

.candidate-head p {
  margin: 6px 0 0;
  color: #64748b;
}

.candidate-head > span {
  flex: 0 0 auto;
  color: #94a3b8;
  font-size: 13px;
}

.candidate-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin: 14px 0;
}

.candidate-tags span {
  padding: 4px 8px;
  color: #475569;
  font-size: 12px;
  background: #f1f5f9;
  border-radius: 999px;
}

.resume-summary {
  margin: 0;
  color: #475569;
  line-height: 1.7;
}

.application-footer {
  display: flex;
  gap: 18px;
  align-items: center;
  justify-content: space-between;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid #f1f5f9;
}

.status-note {
  display: grid;
  gap: 4px;
  color: #64748b;
  font-size: 13px;
}

.row-actions {
  display: flex;
  flex: 0 0 auto;
  gap: 8px;
}

.row-actions :deep(.el-button) {
  margin-left: 0;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
}

.drawer-content {
  display: grid;
  gap: 22px;
}

.drawer-profile {
  display: flex;
  gap: 18px;
  align-items: center;
}

.drawer-profile h2 {
  margin: 0;
  color: #111827;
}

.drawer-profile p {
  margin: 6px 0;
  color: #64748b;
}

.contact-line {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  color: #475569;
  font-size: 13px;
}

.drawer-section {
  padding: 18px;
  background: #f8fafc;
  border-radius: 12px;
}

.drawer-section h3 {
  margin: 0 0 10px;
  color: #111827;
  font-size: 16px;
}

.drawer-section p {
  margin: 0;
  color: #475569;
  line-height: 1.8;
  white-space: pre-wrap;
}

.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.file-name {
  display: flex;
  gap: 7px;
  align-items: center;
  margin-top: 14px;
  color: #2563eb;
  font-size: 13px;
}

.drawer-actions {
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 820px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .filters {
    grid-template-columns: repeat(2, 1fr);
  }

  .application-card {
    grid-template-columns: 1fr;
  }

  .application-footer {
    align-items: flex-start;
    flex-direction: column;
  }
}

@media (max-width: 560px) {
  .candidate-head {
    flex-direction: column;
  }

  .filters {
    grid-template-columns: 1fr;
  }

  .row-actions {
    flex-wrap: wrap;
  }
}
</style>
