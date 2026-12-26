<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  auditCompany,
  getAdminCompanies,
} from '@/api/admin'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const auditing = ref(false)
const companies = ref([])
const current = ref(1)
const size = 10
const total = ref(0)
const auditStatusFilter = ref('')
const keyword = ref('')
const dialogVisible = ref(false)
const selected = ref(null)

const auditForm = reactive({
  status: 'APPROVED',
  remark: '',
})

const statusOptions = [
  { value: 'PENDING', label: '待审核' },
  { value: 'APPROVED', label: '审核通过' },
  { value: 'REJECTED', label: '审核未通过' },
]

const statusTypeMap = {
  PENDING: 'warning',
  APPROVED: 'success',
  REJECTED: 'danger',
}

function statusLabel(value) {
  return statusOptions.find((item) => item.value === value)?.label || value
}

async function loadCompanies() {
  loading.value = true
  try {
    const data = await getAdminCompanies({
      current: current.value,
      size,
      auditStatus: auditStatusFilter.value || undefined,
      keyword: keyword.value.trim() || undefined,
    })
    companies.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
  } catch {
    companies.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  current.value = 1
  loadCompanies()
}

function resetFilter() {
  auditStatusFilter.value = ''
  keyword.value = ''
  search()
}

function changePage(page) {
  current.value = page
  loadCompanies()
}

function openAudit(company, defaultStatus = undefined) {
  selected.value = company
  auditForm.status = defaultStatus || 'APPROVED'
  auditForm.remark = company.auditRemark || ''
  dialogVisible.value = true
}

async function submitAudit() {
  if (auditForm.status === 'REJECTED' && !auditForm.remark.trim()) {
    ElMessage.warning('驳回时必须填写审核意见')
    return
  }

  auditing.value = true
  try {
    await auditCompany(selected.value.id, {
      status: auditForm.status,
      remark: auditForm.remark.trim() || undefined,
    })
    ElMessage.success('企业审核完成')
    dialogVisible.value = false
    await loadCompanies()
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    auditing.value = false
  }
}

onMounted(loadCompanies)
</script>

<template>
  <div class="admin-audit-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">COMPANY AUDIT</span>
        <h1>企业审核</h1>
        <p>审核入驻企业的基本信息与资质，通过后企业岗位才可审核上线。</p>
      </div>
      <el-tag type="info" effect="plain" size="large">
        共 {{ total }} 家企业
      </el-tag>
    </section>

    <el-card class="filter-card" shadow="never">
      <div class="filters">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索企业名称、行业或城市"
          prefix-icon="Search"
          @keyup.enter="search"
        />
        <el-select
          v-model="auditStatusFilter"
          clearable
          placeholder="全部审核状态"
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
      <el-table v-loading="loading" :data="companies" row-key="id">
        <el-table-column label="企业" min-width="220">
          <template #default="{ row }">
            <div class="primary-cell">
              <strong>{{ row.companyName }}</strong>
              <span>{{ row.companyShortName || '暂无简称' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="行业与规模" min-width="150">
          <template #default="{ row }">
            <div class="primary-cell">
              <strong>{{ row.industry || '未填写行业' }}</strong>
              <span>{{ row.companySize || '未填写规模' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="联系人" min-width="150">
          <template #default="{ row }">
            <div class="primary-cell">
              <strong>{{ row.contactPerson || '未填写' }}</strong>
              <span>{{ row.contactPhone || '未填写电话' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="城市" min-width="100">
          <template #default="{ row }">{{ row.city || '未填写' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag
              :type="statusTypeMap[row.auditStatus]"
              effect="plain"
              round
            >
              {{ statusLabel(row.auditStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" min-width="160">
          <template #default="{ row }">
            {{ formatDateTime(row.updatedAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button
              text
              type="primary"
              icon="Stamp"
              @click="openAudit(row)"
            >
              审核
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!companies.length && !loading"
        description="暂无符合条件的企业"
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
      title="企业资质审核"
      width="min(620px, calc(100vw - 32px))"
      destroy-on-close
    >
      <template v-if="selected">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="企业名称">
            {{ selected.companyName }}
          </el-descriptions-item>
          <el-descriptions-item label="当前状态">
            {{ statusLabel(selected.auditStatus) }}
          </el-descriptions-item>
          <el-descriptions-item label="统一社会信用代码">
            {{ selected.unifiedSocialCreditCode || '未填写' }}
          </el-descriptions-item>
          <el-descriptions-item label="联系人">
            {{ selected.contactPerson || '未填写' }}
            {{ selected.contactPhone ? ` · ${selected.contactPhone}` : '' }}
          </el-descriptions-item>
          <el-descriptions-item label="行业与规模" :span="2">
            {{ selected.industry || '未填写' }} ·
            {{ selected.companySize || '未填写' }}
          </el-descriptions-item>
          <el-descriptions-item label="企业介绍" :span="2">
            {{ selected.description || '暂无企业介绍' }}
          </el-descriptions-item>
        </el-descriptions>

        <el-form label-position="top" class="audit-form">
          <el-form-item label="审核结果" required>
            <el-radio-group v-model="auditForm.status">
              <el-radio-button value="APPROVED">审核通过</el-radio-button>
              <el-radio-button value="REJECTED">审核未通过</el-radio-button>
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
