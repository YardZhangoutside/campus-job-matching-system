<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  createEnterpriseJob,
  getEnterpriseJob,
  getEnterpriseJobs,
  updateEnterpriseJob,
} from '@/api/enterprise'
import { getSkills } from '@/api/jobs'
import {
  formatDateTime,
  formatSalary,
} from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const submitting = ref(false)
const jobs = ref([])
const skills = ref([])
const current = ref(1)
const size = 10
const total = ref(0)
const statusFilter = ref('')
const keyword = ref('')
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()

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
  DRAFT: 'info',
}

const statusLabelMap = Object.fromEntries(
  statusOptions.map((item) => [item.value, item.label]),
)

const dialogTitle = computed(() =>
  editingId.value ? '编辑岗位' : '发布新岗位',
)

function emptyForm() {
  return {
    title: '',
    category: '',
    city: '',
    district: '',
    salaryMin: undefined,
    salaryMax: undefined,
    salaryMonths: 12,
    educationReq: '',
    majorReq: '',
    experienceMin: 0,
    experienceMax: undefined,
    description: '',
    requirement: '',
    benefits: '',
    headcount: 1,
    expiredAt: '',
    skills: [],
  }
}

const form = reactive(emptyForm())

const rules = {
  title: [
    { required: true, message: '请输入岗位名称', trigger: 'blur' },
    { max: 150, message: '岗位名称不能超过150个字符', trigger: 'blur' },
  ],
  category: [
    { required: true, message: '请输入岗位类别', trigger: 'blur' },
  ],
  city: [
    { required: true, message: '请输入工作城市', trigger: 'blur' },
  ],
  description: [
    { required: true, message: '请输入岗位职责', trigger: 'blur' },
  ],
}

function statusLabel(status) {
  return statusLabelMap[status] || status
}

function resetForm() {
  editingId.value = null
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
}

function addSkillRow() {
  form.skills.push({
    skillId: undefined,
    requiredLevel: 3,
    weight: 1,
  })
}

function removeSkillRow(index) {
  form.skills.splice(index, 1)
}

function isSkillDisabled(skillId, currentIndex) {
  return form.skills.some(
    (item, index) => index !== currentIndex && item.skillId === skillId,
  )
}

async function loadJobs() {
  loading.value = true
  try {
    const data = await getEnterpriseJobs({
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

async function loadSkills() {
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

function resetFilter() {
  statusFilter.value = ''
  keyword.value = ''
  search()
}

function changePage(page) {
  current.value = page
  loadJobs()
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

async function openEdit(job) {
  try {
    const detail = await getEnterpriseJob(job.id)
    const source = detail.job
    editingId.value = job.id
    Object.assign(form, {
      title: source.title || '',
      category: source.category || '',
      city: source.city || '',
      district: source.district || '',
      salaryMin: source.salaryMin,
      salaryMax: source.salaryMax,
      salaryMonths: source.salaryMonths || 12,
      educationReq: source.educationReq || '',
      majorReq: source.majorReq || '',
      experienceMin: source.experienceMin ?? 0,
      experienceMax: source.experienceMax,
      description: source.description || '',
      requirement: source.requirement || '',
      benefits: source.benefits || '',
      headcount: source.headcount || 1,
      expiredAt: source.expiredAt || '',
      skills: (detail.skills || []).map((item) => ({
        skillId: item.skillId,
        requiredLevel: item.requiredLevel,
        weight: Number(item.weight),
      })),
    })
    dialogVisible.value = true
  } catch {
    // 请求拦截器已显示错误。
  }
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  if (
    form.salaryMin != null &&
    form.salaryMax != null &&
    form.salaryMin > form.salaryMax
  ) {
    ElMessage.warning('最低薪资不能高于最高薪资')
    return
  }
  if (
    form.experienceMin != null &&
    form.experienceMax != null &&
    form.experienceMin > form.experienceMax
  ) {
    ElMessage.warning('最低经验年限不能高于最高经验年限')
    return
  }
  if (form.skills.some((item) => !item.skillId)) {
    ElMessage.warning('请选择完整岗位技能或移除空行')
    return
  }

  submitting.value = true
  try {
    const payload = {
      title: form.title.trim(),
      category: form.category.trim(),
      city: form.city.trim(),
      district: form.district.trim() || undefined,
      salaryMin: form.salaryMin,
      salaryMax: form.salaryMax,
      salaryMonths: form.salaryMonths,
      educationReq: form.educationReq.trim() || undefined,
      majorReq: form.majorReq.trim() || undefined,
      experienceMin: form.experienceMin,
      experienceMax: form.experienceMax,
      description: form.description.trim(),
      requirement: form.requirement.trim() || undefined,
      benefits: form.benefits.trim() || undefined,
      headcount: form.headcount,
      expiredAt: form.expiredAt || undefined,
      skills: form.skills.map((item) => ({
        skillId: item.skillId,
        requiredLevel: item.requiredLevel,
        weight: item.weight,
      })),
    }

    if (editingId.value) {
      await updateEnterpriseJob(editingId.value, payload)
      ElMessage.success('岗位修改成功，等待重新审核')
    } else {
      await createEnterpriseJob(payload)
      ElMessage.success('岗位提交成功，等待管理员审核')
    }
    dialogVisible.value = false
    await loadJobs()
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadJobs()
  loadSkills()
})
</script>

<template>
  <div class="enterprise-jobs-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">JOB MANAGEMENT</span>
        <h1>企业岗位管理</h1>
        <p>创建招聘岗位并配置技能要求，提交管理员审核后进入公开岗位中心。</p>
      </div>
      <el-button type="primary" icon="Plus" @click="openCreate">
        发布新岗位
      </el-button>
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
          placeholder="全部状态"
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
        <el-table-column label="岗位" min-width="220">
          <template #default="{ row }">
            <div class="job-cell">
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
        <el-table-column label="招聘人数" prop="headcount" width="100" align="center" />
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
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button text type="primary" icon="Edit" @click="openEdit(row)">
                编辑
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
        description="暂无岗位"
      >
        <el-button type="primary" @click="openCreate">发布第一个岗位</el-button>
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
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="min(920px, calc(100vw - 32px))"
      top="4vh"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
      >
        <div class="dialog-section">
          <h3>基本信息</h3>
          <div class="form-grid">
            <el-form-item label="岗位名称" prop="title">
              <el-input v-model="form.title" placeholder="如：Java后端开发工程师" />
            </el-form-item>
            <el-form-item label="岗位类别" prop="category">
              <el-input v-model="form.category" placeholder="如：后端开发" />
            </el-form-item>
            <el-form-item label="工作城市" prop="city">
              <el-input v-model="form.city" placeholder="如：郑州" />
            </el-form-item>
            <el-form-item label="工作区域">
              <el-input v-model="form.district" placeholder="如：高新区" />
            </el-form-item>
            <el-form-item label="学历要求">
              <el-input v-model="form.educationReq" placeholder="如：本科" />
            </el-form-item>
            <el-form-item label="专业要求">
              <el-input v-model="form.majorReq" placeholder="如：计算机相关专业" />
            </el-form-item>
            <el-form-item label="招聘人数">
              <el-input-number
                v-model="form.headcount"
                :min="1"
                :max="1000"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="截止时间">
              <el-date-picker
                v-model="form.expiredAt"
                type="datetime"
                value-format="YYYY-MM-DDTHH:mm:ss"
                placeholder="选择截止时间"
                style="width: 100%"
              />
            </el-form-item>
          </div>
        </div>

        <div class="dialog-section">
          <h3>薪资与经验</h3>
          <div class="form-grid four-columns">
            <el-form-item label="最低月薪（K）">
              <el-input-number
                v-model="form.salaryMin"
                :min="0"
                :max="300"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="最高月薪（K）">
              <el-input-number
                v-model="form.salaryMax"
                :min="0"
                :max="300"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="年薪月数">
              <el-input-number
                v-model="form.salaryMonths"
                :min="12"
                :max="24"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="最低经验（年）">
              <el-input-number
                v-model="form.experienceMin"
                :min="0"
                :max="50"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="最高经验（年）">
              <el-input-number
                v-model="form.experienceMax"
                :min="0"
                :max="50"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </div>
        </div>

        <div class="dialog-section">
          <div class="section-heading">
            <div>
              <h3>岗位技能要求</h3>
              <span>要求等级与权重会参与学生岗位匹配计算</span>
            </div>
            <el-button icon="Plus" size="small" @click="addSkillRow">
              添加技能
            </el-button>
          </div>

          <div v-if="form.skills.length" class="skill-list">
            <div
              v-for="(item, index) in form.skills"
              :key="index"
              class="skill-editor-row"
            >
              <el-select
                v-model="item.skillId"
                filterable
                placeholder="选择技能"
              >
                <el-option
                  v-for="skill in skills"
                  :key="skill.id"
                  :label="`${skill.skillName} · ${skill.category}`"
                  :value="skill.id"
                  :disabled="isSkillDisabled(skill.id, index)"
                />
              </el-select>
              <el-input-number
                v-model="item.requiredLevel"
                :min="1"
                :max="5"
                controls-position="right"
              />
              <el-input-number
                v-model="item.weight"
                :min="0.1"
                :max="10"
                :step="0.1"
                :precision="1"
                controls-position="right"
              />
              <el-button
                type="danger"
                text
                icon="Delete"
                @click="removeSkillRow(index)"
              />
            </div>
            <div class="skill-column-labels">
              <span>技能</span>
              <span>要求等级（1-5）</span>
              <span>匹配权重</span>
              <span>操作</span>
            </div>
          </div>
          <el-empty
            v-else
            :image-size="64"
            description="尚未添加技能要求"
          />
        </div>

        <div class="dialog-section">
          <h3>岗位描述</h3>
          <el-form-item label="岗位职责" prop="description">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="4"
              maxlength="10000"
              show-word-limit
            />
          </el-form-item>
          <el-form-item label="任职要求">
            <el-input
              v-model="form.requirement"
              type="textarea"
              :rows="4"
              maxlength="10000"
              show-word-limit
            />
          </el-form-item>
          <el-form-item label="福利待遇">
            <el-input
              v-model="form.benefits"
              type="textarea"
              :rows="3"
              maxlength="1000"
              show-word-limit
            />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">
          {{ editingId ? '保存并重新提交审核' : '提交岗位审核' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.enterprise-jobs-page {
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

.job-cell strong,
.job-cell span {
  display: block;
}

.job-cell strong {
  color: #111827;
}

.job-cell span {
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

.dialog-section {
  padding-bottom: 20px;
  margin-bottom: 20px;
  border-bottom: 1px solid #f1f5f9;
}

.dialog-section:last-child {
  padding-bottom: 0;
  margin-bottom: 0;
  border-bottom: 0;
}

.dialog-section h3 {
  margin: 0 0 14px;
  color: #111827;
  font-size: 17px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 18px;
}

.form-grid.four-columns {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.section-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.section-heading h3 {
  margin-bottom: 4px;
}

.section-heading span {
  color: #94a3b8;
  font-size: 12px;
}

.skill-list {
  display: grid;
  gap: 10px;
}

.skill-editor-row {
  display: grid;
  grid-template-columns: minmax(200px, 1fr) 150px 150px 44px;
  gap: 10px;
  align-items: center;
}

.skill-column-labels {
  display: grid;
  grid-template-columns: minmax(200px, 1fr) 150px 150px 44px;
  gap: 10px;
  color: #94a3b8;
  font-size: 12px;
  order: -1;
}

@media (max-width: 820px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .filters,
  .form-grid.four-columns {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .skill-editor-row,
  .skill-column-labels {
    grid-template-columns: minmax(160px, 1fr) 110px 110px 40px;
  }
}

@media (max-width: 600px) {
  .filters,
  .form-grid,
  .form-grid.four-columns {
    grid-template-columns: 1fr;
  }

  .skill-column-labels {
    display: none;
  }

  .skill-editor-row {
    grid-template-columns: 1fr;
    padding: 14px;
    background: #f8fafc;
    border-radius: 10px;
  }
}
</style>
