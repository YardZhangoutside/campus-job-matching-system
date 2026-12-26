<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getStudentProfile,
  updateStudentProfile,
} from '@/api/profile'

const formRef = ref()
const loading = ref(true)
const saving = ref(false)
const completeness = ref(0)

const form = reactive({
  studentNo: '',
  college: '',
  major: '',
  grade: '',
  graduationYear: undefined,
  currentCity: '',
  expectedCity: '',
  expectedPosition: '',
  expectedSalaryMin: undefined,
  expectedSalaryMax: undefined,
  selfIntroduction: '',
})

const rules = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { max: 30, message: '学号不能超过30个字符', trigger: 'blur' },
  ],
  major: [
    { required: true, message: '请输入专业', trigger: 'blur' },
    { max: 100, message: '专业不能超过100个字符', trigger: 'blur' },
  ],
}

function applyProfile(profile) {
  if (!profile) {
    return
  }
  Object.assign(form, {
    studentNo: profile.studentNo || '',
    college: profile.college || '',
    major: profile.major || '',
    grade: profile.grade || '',
    graduationYear: profile.graduationYear,
    currentCity: profile.currentCity || '',
    expectedCity: profile.expectedCity || '',
    expectedPosition: profile.expectedPosition || '',
    expectedSalaryMin: profile.expectedSalaryMin,
    expectedSalaryMax: profile.expectedSalaryMax,
    selfIntroduction: profile.selfIntroduction || '',
  })
  completeness.value = profile.profileCompleteness || 0
}

async function loadProfile() {
  loading.value = true
  try {
    const profile = await getStudentProfile()
    applyProfile(profile)
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    loading.value = false
  }
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  if (
    form.expectedSalaryMin != null &&
    form.expectedSalaryMax != null &&
    form.expectedSalaryMin > form.expectedSalaryMax
  ) {
    ElMessage.warning('最低期望薪资不能高于最高期望薪资')
    return
  }

  saving.value = true
  try {
    const payload = {
      studentNo: form.studentNo.trim(),
      college: form.college.trim() || undefined,
      major: form.major.trim(),
      grade: form.grade.trim() || undefined,
      graduationYear: form.graduationYear,
      currentCity: form.currentCity.trim() || undefined,
      expectedCity: form.expectedCity.trim() || undefined,
      expectedPosition: form.expectedPosition.trim() || undefined,
      expectedSalaryMin: form.expectedSalaryMin,
      expectedSalaryMax: form.expectedSalaryMax,
      selfIntroduction: form.selfIntroduction.trim() || undefined,
    }
    const profile = await updateStudentProfile(payload)
    applyProfile(profile)
    ElMessage.success('学生画像保存成功')
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    saving.value = false
  }
}

onMounted(loadProfile)
</script>

<template>
  <div v-loading="loading" class="profile-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">STUDENT PROFILE</span>
        <h1>个人求职画像</h1>
        <p>完善专业、求职意向和自我介绍，为岗位匹配与推荐提供依据。</p>
      </div>
      <div class="completeness">
        <span>画像完整度</span>
        <el-progress
          type="circle"
          :percentage="completeness"
          :width="76"
          :stroke-width="7"
        />
      </div>
    </section>

    <el-alert
      v-if="!form.studentNo"
      title="首次使用请先填写学号、专业和求职意向，保存后系统会建立学生画像。"
      type="info"
      :closable="false"
      show-icon
    />

    <el-card class="profile-card" shadow="never">
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
      >
        <div class="section-title">
          <h2>教育背景</h2>
          <span>基础身份与专业信息</span>
        </div>
        <div class="form-grid">
          <el-form-item label="学号" prop="studentNo">
            <el-input v-model="form.studentNo" placeholder="请输入学号" />
          </el-form-item>
          <el-form-item label="专业" prop="major">
            <el-input v-model="form.major" placeholder="如：计算机科学与技术" />
          </el-form-item>
          <el-form-item label="学院">
            <el-input v-model="form.college" placeholder="如：计算机与信息工程学院" />
          </el-form-item>
          <el-form-item label="年级">
            <el-input v-model="form.grade" placeholder="如：2023级" />
          </el-form-item>
          <el-form-item label="毕业年份">
            <el-input-number
              v-model="form.graduationYear"
              :min="2000"
              :max="2100"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="当前城市">
            <el-input v-model="form.currentCity" placeholder="如：新乡" />
          </el-form-item>
        </div>

        <div class="section-title separated">
          <h2>求职意向</h2>
          <span>城市、方向和薪资偏好</span>
        </div>
        <div class="form-grid">
          <el-form-item label="期望城市">
            <el-input v-model="form.expectedCity" placeholder="如：郑州" />
          </el-form-item>
          <el-form-item label="期望岗位">
            <el-input
              v-model="form.expectedPosition"
              placeholder="如：Java后端开发"
            />
          </el-form-item>
          <el-form-item label="最低期望月薪（K）">
            <el-input-number
              v-model="form.expectedSalaryMin"
              :min="0"
              :max="300"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="最高期望月薪（K）">
            <el-input-number
              v-model="form.expectedSalaryMax"
              :min="0"
              :max="300"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </div>

        <div class="section-title separated">
          <h2>自我介绍</h2>
          <span>用于岗位推荐和投递展示</span>
        </div>
        <el-form-item>
          <el-input
            v-model="form.selfIntroduction"
            type="textarea"
            :rows="6"
            maxlength="3000"
            show-word-limit
            placeholder="介绍你的技术方向、项目经历、求职优势和职业规划"
          />
        </el-form-item>

        <div class="form-actions">
          <el-button type="primary" :loading="saving" @click="submit">
            保存学生画像
          </el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.profile-page {
  display: grid;
  gap: 22px;
}

.page-header {
  display: flex;
  gap: 28px;
  align-items: center;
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

.completeness {
  display: flex;
  gap: 14px;
  align-items: center;
  padding: 12px 16px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.completeness > span {
  color: #475569;
  font-size: 14px;
}

.profile-card {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.profile-card :deep(.el-card__body) {
  padding: 30px;
}

.section-title {
  display: flex;
  gap: 12px;
  align-items: baseline;
  margin-bottom: 18px;
}

.section-title.separated {
  padding-top: 24px;
  border-top: 1px solid #f1f5f9;
}

.section-title h2 {
  margin: 0;
  color: #111827;
  font-size: 19px;
}

.section-title span {
  color: #94a3b8;
  font-size: 13px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0 20px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  padding-top: 10px;
}

@media (max-width: 860px) {
  .form-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 600px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .profile-card :deep(.el-card__body) {
    padding: 22px 18px;
  }
}
</style>
