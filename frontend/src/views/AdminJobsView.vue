<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  auditJob,
  getAdminJobs,
} from '@/api/admin'
import {
  formatDateTime,
  formatSalary,
} from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const auditing = ref(false)
const jobs = ref([])
const current = ref(1)
const size = 10
const total = ref(0)
const statusFilter = ref('')
const keyword = ref('')
const dialogVisible = ref(false)
const selected = ref(null)

const auditForm = reactive({
  status: 'APPROVED',
  remark: '',
})

const statusOptions = [
  { value: 'PENDING', label: '待审核' },
  { value: 'ONLINE', label: '招聘中' },
  { value: 'REJECTED', label: '审核未通过' },
  { value: 'OFFLINE', label: '已下线' },
  { value: 'CLOSED', label: '已关闭' },
]

const statusTypeMap = {
  PENDING: 'warning',
  ONLINE: 'success',
  REJECTED: 'danger',
  OFFLINE: 'info',
  CLOSED: 'info',
}

function statusLabel(status) {
  return statusOptions.find((item) => item.value === status)?.label || status
}

async function loadJobs() {
  loading.value = true
  try {
    const data = await getAdminJobs({
      current: current.value,
      size,
      status: statusFilter.value || undefined,
      keyword: keyword.value.trim() || undefined,
    })
    jobs.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
  } catch {
    jobs.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  current.value = 1
  loadJobs()
}

function resetFilter() {
  statusFilter.value = ''
  keyword.value = ''
  search()
}

function changePage(page) {
  current.value = page
  loadJobs()
}

function openAudit(job) {
  selected.value = job
  auditForm.status = 'APPROVED'
  auditForm.remark = job.auditRemark || ''
  dialogVisible.value = true
}

async function submitAudit() {
  if (auditForm.status === 'REJECTED' && !auditForm.remark.trim()) {
    ElMessage.warning('驳回时必须填写审核意见')
    return
  }

  auditing.value = true
  try {
    await auditJob(selected.value.id, {
      status: auditForm.status,
      remark: auditForm.remark.trim() || undefined,
    })
    ElMessage.success('岗位审核完成')
    dialogVisible.value = false
    await loadJobs()
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    auditing.value = false
  }
}

onMounted(loadJobs)
</script>

<template>
  <div class="admin-audit-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">JOB AUDIT</span>
        <h1>岗位审核</h1>
        <p>审核企业提交的岗位信息与技能要求，通过后岗位将进入公开岗位中心。</p>
      </div>
      <el-tag type="info" effect="plain" size="large">
        共 {{ total }} 个岗位
      </el-tag>
    </section>

    <el-card class="filter-card" shadow="never">
      <div class="filters">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索岗位名称、类别或城市"
          prefix-icon="Search"
          @keyup.enter="search"
        />
        <el-select
          v-model="statusFilter"
          clearable
          placeholder="全部岗位状态"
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

    <el-card class="table-card" shadow="never">
      <el-table v-loading="loading" :data="jobs" row-key="id">
        <el-table-column label="岗位" min-width="230">
          <template #default="{ row }">
            <div class="primary-cell">
              <strong>{{ row.title }}</strong>
              <span>{{ row.category }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="城市" min-width="120">
          <template #default="{ row }">
            {{ row.city }}{{ row.district ? ` · ${row.district}` : '' }}
          </template>
        </el-table-column>
        <el-table-column label="薪资" min-width="150">
          <template #default="{ row }">
            <strong class="salary">{{ formatSalary(row) }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="130" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTypeMap[row.status]" effect="plain" round>
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" min-width="160">
          <template #default="{ row }">
            {{ formatDateTime(row.updatedAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button
                text
                type="primary"
                icon="Stamp"
                @click="openAudit(row)"
              >
                审核
              </el-button>
              <el-button
                v-if="row.status === 'ONLINE'"
                text
                icon="View"
                @click="router.push(`/jobs/${row.id}`)"
              >
                前台
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!jobs.length && !loading"
        description="暂无符合条件的岗位"
      />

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
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      title="岗位审核"
      width="min(680px, calc(100vw - 32px))"
      destroy-on-close
    >
      <template v-if="selected">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="岗位名称">
            {{ selected.title }}
          </el-descriptions-item>
          <el-descriptions-item label="当前状态">
            {{ statusLabel(selected.status) }}
          </el-descriptions-item>
          <el-descriptions-item label="岗位类别">
            {{ selected.category }}
          </el-descriptions-item>
          <el-descriptions-item label="工作城市">
            {{ selected.city }}{{ selected.district ? ` · ${selected.district}` : '' }}
          </el-descriptions-item>
          <el-descriptions-item label="薪资范围">
            {{ formatSalary(selected) }}
          </el-descriptions-item>
          <el-descriptions-item label="招聘人数">
            {{ selected.headcount }} 人
          </el-descriptions-item>
          <el-descriptions-item label="岗位职责" :span="2">
            {{ selected.description }}
          </el-descriptions-item>
          <el-descriptions-item label="任职要求" :span="2">
            {{ selected.requirement || '暂无补充要求' }}
          </el-descriptions-item>
        </el-descriptions>

        <el-form label-position="top" class="audit-form">
          <el-form-item label="审核结果" required>
            <el-radio-group v-model="auditForm.status">
              <el-radio-button value="APPROVED">通过并上线</el-radio-button>
              <el-radio-button value="REJECTED">驳回</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="审核意见">
            <el-input
              v-model="auditForm.remark"
              type="textarea"
              :rows="4"
              maxlength="500"
              show-word-limit
              :placeholder="
                auditForm.status === 'REJECTED'
                  ? '驳回时必须说明原因'
                  : '可填写审核说明'
              "
            />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="auditing" @click="submitAudit">
          提交审核
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.admin-audit-page {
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

.filter-card,
.table-card {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.filter-card :deep(.el-card__body) {
  padding: 16px;
}

.filters {
  display: grid;
  grid-template-columns: minmax(240px, 1fr) 180px auto auto;
  gap: 10px;
}

.table-card :deep(.el-card__body) {
  padding: 0 0 18px;
}

.primary-cell strong,
.primary-cell span {
  display: block;
}

.primary-cell strong {
  color: #111827;
}

.primary-cell span {
  margin-top: 3px;
  color: #94a3b8;
  font-size: 12px;
}

.salary {
  color: #dc2626;
}

.row-actions {
  display: flex;
  gap: 2px;
  align-items: center;
}

.row-actions :deep(.el-button) {
  margin-left: 0;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  padding-top: 18px;
}

.audit-form {
  margin-top: 22px;
}

@media (max-width: 780px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .filters {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 520px) {
  .filters {
    grid-template-columns: 1fr;
  }
}
</style>
