<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getJobDetail } from '@/api/jobs'
import {
  addFavorite,
  applyJob,
  getFavoriteStatus,
  getResumes,
  removeFavorite,
} from '@/api/student'
import { useAuthStore } from '@/stores/auth'
import {
  formatDateTime,
  formatExperience,
  formatSalary,
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const loading = ref(true)
const favoriteLoading = ref(false)
const applyLoading = ref(false)
const detail = ref(null)
const favorite = ref(false)
const applied = ref(false)
const applyDialogVisible = ref(false)
const resumes = ref([])

const application = reactive({
  resumeId: undefined,
  coverLetter: '',
})

const job = computed(() => detail.value?.job)
const company = computed(() => detail.value?.company)
const skills = computed(() => detail.value?.skills || [])
const isStudent = computed(() => authStore.roleCode === 'STUDENT')

async function loadDetail() {
  loading.value = true
  try {
    detail.value = await getJobDetail(route.params.id)
    if (isStudent.value) {
      try {
        favorite.value = await getFavoriteStatus(route.params.id)
      } catch {
        favorite.value = false
      }
    }
  } catch {
    detail.value = null
  } finally {
    loading.value = false
  }
}

function requireStudent(actionText) {
  if (!authStore.isLoggedIn) {
    ElMessage.warning(`请先登录后再${actionText}`)
    router.push({
      path: '/login',
      query: { redirect: route.fullPath },
    })
    return false
  }
  if (!isStudent.value) {
    ElMessage.warning(`只有学生账号可以${actionText}`)
    return false
  }
  return true
}

async function toggleFavorite() {
  if (!requireStudent('收藏岗位')) {
    return
  }
  favoriteLoading.value = true
  try {
    if (favorite.value) {
      await removeFavorite(route.params.id)
      favorite.value = false
      ElMessage.success('已取消收藏')
    } else {
      await addFavorite(route.params.id)
      favorite.value = true
      ElMessage.success('岗位收藏成功')
    }
  } catch {
    // 请求拦截器已提示错误。
  } finally {
    favoriteLoading.value = false
  }
}

async function openApplyDialog() {
  if (!requireStudent('投递岗位')) {
    return
  }
  try {
    resumes.value = await getResumes()
    application.resumeId =
      resumes.value.find((item) => item.isDefault === 1)?.id ||
      resumes.value[0]?.id
    application.coverLetter = ''
    applyDialogVisible.value = true
  } catch {
    // 请求拦截器已提示错误。
  }
}

async function submitApplication() {
  if (!application.resumeId) {
    ElMessage.warning('请先创建并选择一份简历')
    return
  }
  applyLoading.value = true
  try {
    await applyJob({
      jobId: Number(route.params.id),
      resumeId: application.resumeId,
      coverLetter: application.coverLetter.trim() || undefined,
      source: 'DIRECT',
    })
    applied.value = true
    applyDialogVisible.value = false
    ElMessage.success('岗位投递成功')
  } catch {
    // 重复投递等错误由拦截器显示。
  } finally {
    applyLoading.value = false
  }
}

onMounted(loadDetail)
</script>

<template>
  <div v-loading="loading" class="detail-page">
    <template v-if="job">
      <el-button class="back-button" text icon="ArrowLeft" @click="router.back()">
        返回岗位列表
      </el-button>

      <section class="detail-hero">
        <div>
          <div class="hero-topline">
            <el-tag effect="plain">{{ job.category }}</el-tag>
            <span>{{ job.city }}{{ job.district ? ` · ${job.district}` : '' }}</span>
          </div>
          <h1>{{ job.title }}</h1>
          <p class="company-line">
            {{ company?.companyName || '企业信息待补充' }}
            <span v-if="company?.industry"> · {{ company.industry }}</span>
            <span v-if="company?.companySize"> · {{ company.companySize }}</span>
          </p>
          <div v-if="skills.length" class="hero-skills">
            <el-tag
              v-for="skill in skills"
              :key="skill.skillId"
              effect="plain"
              round
            >
              {{ skill.skillName }} · {{ skill.requiredLevel }}/5
            </el-tag>
          </div>
        </div>
        <div class="hero-actions">
          <strong>{{ formatSalary(job) }}</strong>
          <div class="action-buttons">
            <el-button
              :type="favorite ? 'danger' : 'default'"
              :loading="favoriteLoading"
              :icon="favorite ? 'StarFilled' : 'Star'"
              @click="toggleFavorite"
            >
              {{ favorite ? '已收藏' : '收藏岗位' }}
            </el-button>
            <el-button
              type="primary"
              icon="Promotion"
              :disabled="applied"
              @click="openApplyDialog"
            >
              {{ applied ? '已投递' : '立即投递' }}
            </el-button>
          </div>
        </div>
      </section>

      <div class="detail-layout">
        <main class="detail-main">
          <el-card shadow="never">
            <template #header><h2>岗位职责</h2></template>
            <p class="rich-text">{{ job.description }}</p>
          </el-card>

          <el-card shadow="never">
            <template #header><h2>任职要求</h2></template>
            <p class="rich-text">{{ job.requirement || '暂无补充说明' }}</p>
          </el-card>

          <el-card v-if="job.benefits" shadow="never">
            <template #header><h2>福利待遇</h2></template>
            <p class="rich-text">{{ job.benefits }}</p>
          </el-card>
        </main>

        <aside class="detail-side">
          <el-card shadow="never">
            <template #header><h2>岗位信息</h2></template>
            <dl class="info-list">
              <div><dt>学历要求</dt><dd>{{ job.educationReq || '不限' }}</dd></div>
              <div><dt>经验要求</dt><dd>{{ formatExperience(job) }}</dd></div>
              <div><dt>招聘人数</dt><dd>{{ job.headcount || 1 }} 人</dd></div>
              <div><dt>截止时间</dt><dd>{{ formatDateTime(job.expiredAt) }}</dd></div>
              <div><dt>发布时间</dt><dd>{{ formatDateTime(job.publishedAt) }}</dd></div>
              <div><dt>浏览量</dt><dd>{{ job.viewCount || 0 }}</dd></div>
            </dl>
          </el-card>

          <el-card v-if="company" shadow="never">
            <template #header><h2>企业信息</h2></template>
            <p class="company-description">{{ company.description || '暂无企业介绍' }}</p>
            <dl class="info-list compact">
              <div><dt>所在城市</dt><dd>{{ company.city || '未填写' }}</dd></div>
              <div><dt>企业规模</dt><dd>{{ company.companySize || '未填写' }}</dd></div>
              <div><dt>企业地址</dt><dd>{{ company.address || '未填写' }}</dd></div>
            </dl>
          </el-card>
        </aside>
      </div>

      <el-dialog
        v-model="applyDialogVisible"
        title="投递岗位"
        width="min(520px, calc(100vw - 32px))"
      >
        <el-form label-position="top">
          <el-form-item label="选择简历" required>
            <el-select
              v-model="application.resumeId"
              placeholder="请选择简历"
              style="width: 100%"
            >
              <el-option
                v-for="resume in resumes"
                :key="resume.id"
                :label="`${resume.resumeName}${resume.isDefault ? '（默认）' : ''}`"
                :value="resume.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="求职附言">
            <el-input
              v-model="application.coverLetter"
              type="textarea"
              :rows="5"
              maxlength="2000"
              show-word-limit
              placeholder="简要说明你的优势与求职意向"
            />
          </el-form-item>
          <el-alert
            v-if="!resumes.length"
            title="当前账号还没有简历，请先创建简历后再投递。"
            type="warning"
            :closable="false"
          />
        </el-form>
        <template #footer>
          <el-button @click="applyDialogVisible = false">取消</el-button>
          <el-button
            type="primary"
            :loading="applyLoading"
            @click="submitApplication"
          >
            确认投递
          </el-button>
        </template>
      </el-dialog>
    </template>

    <el-empty v-else-if="!loading" description="岗位不存在或已下线">
      <el-button type="primary" @click="router.push('/jobs')">返回岗位中心</el-button>
    </el-empty>
  </div>
</template>

<style scoped>
.detail-page {
  min-height: 420px;
}

.back-button {
  margin-bottom: 16px;
}

.detail-hero {
  display: flex;
  gap: 28px;
  align-items: flex-end;
  justify-content: space-between;
  padding: 30px;
  margin-bottom: 22px;
  color: #ffffff;
  background:
    radial-gradient(circle at 88% 15%, rgb(96 165 250 / 40%), transparent 28%),
    linear-gradient(135deg, #172554, #1d4ed8);
  border-radius: 20px;
}

.hero-topline {
  display: flex;
  gap: 12px;
  align-items: center;
  color: #dbeafe;
  font-size: 14px;
}

.hero-topline :deep(.el-tag) {
  color: #ffffff;
  background: rgb(255 255 255 / 14%);
  border-color: rgb(255 255 255 / 32%);
}

.detail-hero h1 {
  margin: 16px 0 10px;
  font-size: clamp(30px, 4vw, 46px);
  line-height: 1.2;
  letter-spacing: -0.03em;
}

.company-line {
  margin: 0;
  color: #dbeafe;
}

.hero-skills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 18px;
}

.hero-skills :deep(.el-tag) {
  color: #eff6ff;
  background: rgb(255 255 255 / 12%);
  border-color: rgb(255 255 255 / 28%);
}

.hero-actions {
  text-align: right;
}

.hero-actions > strong {
  display: block;
  margin-bottom: 18px;
  color: #fde68a;
  font-size: 28px;
}

.action-buttons {
  display: flex;
  gap: 10px;
}

.detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 330px;
  gap: 20px;
  align-items: start;
}

.detail-main,
.detail-side {
  display: grid;
  gap: 18px;
}

.detail-layout :deep(.el-card) {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.detail-layout :deep(.el-card__header h2) {
  margin: 0;
  color: #111827;
  font-size: 18px;
}

.rich-text {
  margin: 0;
  color: #475569;
  line-height: 1.9;
  white-space: pre-wrap;
}

.info-list {
  display: grid;
  gap: 15px;
  margin: 0;
}

.info-list div {
  display: flex;
  gap: 12px;
  justify-content: space-between;
}

.info-list dt {
  color: #64748b;
}

.info-list dd {
  margin: 0;
  color: #1f2937;
  text-align: right;
}

.info-list.compact {
  margin-top: 18px;
}

.company-description {
  margin: 0;
  color: #475569;
  line-height: 1.8;
  white-space: pre-wrap;
}

@media (max-width: 860px) {
  .detail-hero {
    align-items: flex-start;
    flex-direction: column;
  }

  .hero-actions {
    width: 100%;
    text-align: left;
  }

  .detail-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 520px) {
  .detail-hero {
    padding: 24px 20px;
  }

  .action-buttons {
    flex-direction: column;
  }
}
</style>
