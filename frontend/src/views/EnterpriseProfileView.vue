<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getEnterpriseProfile,
  updateEnterpriseProfile,
} from '@/api/enterprise'

const formRef = ref()
const loading = ref(true)
const saving = ref(false)
const auditStatus = ref('')
const auditRemark = ref('')
const auditedAt = ref('')

const form = reactive({
  companyName: '',
  companyShortName: '',
  unifiedSocialCreditCode: '',
  contactPerson: '',
  contactPhone: '',
  industry: '',
  companySize: '',
  city: '',
  address: '',
  website: '',
  description: '',
})

const rules = {
  companyName: [
    { required: true, message: '请输入企业名称', trigger: 'blur' },
    { max: 150, message: '不能超过150个字符', trigger: 'blur' },
  ],
  contactPhone: [
    {
      pattern: /^1\d{10}$/,
      message: '请输入11位手机号',
      trigger: 'blur',
    },
  ],
}

const auditMeta = computed(() => {
  if (auditStatus.value === 'APPROVED') {
    return {
      title: '企业资料已审核通过',
      type: 'success',
      description: '企业信息真实有效，可以创建并提交岗位审核。',
    }
  }
  if (auditStatus.value === 'REJECTED') {
    return {
      title: '企业资料审核未通过',
      type: 'error',
      description: auditRemark.value || '请根据管理员意见修改后重新保存。',
    }
  }
  if (auditStatus.value === 'PENDING') {
    return {
      title: '企业资料正在等待审核',
      type: 'warning',
      description: '管理员审核完成前，请先确认企业信息填写完整。',
    }
  }
  return null
})

function applyProfile(profile) {
  if (!profile) {
    return
  }
  auditStatus.value = profile.auditStatus || ''
  auditRemark.value = profile.auditRemark || ''
  auditedAt.value = profile.auditedAt || ''
  Object.assign(form, {
    companyName: profile.companyName || '',
    companyShortName: profile.companyShortName || '',
    unifiedSocialCreditCode: profile.unifiedSocialCreditCode || '',
    contactPerson: profile.contactPerson || '',
    contactPhone: profile.contactPhone || '',
    industry: profile.industry || '',
    companySize: profile.companySize || '',
    city: profile.city || '',
    address: profile.address || '',
    website: profile.website || '',
    description: profile.description || '',
  })
}

async function loadProfile() {
  loading.value = true
  try {
    const profile = await getEnterpriseProfile()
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

  saving.value = true
  try {
    const payload = {
      companyName: form.companyName.trim(),
      companyShortName: form.companyShortName.trim() || undefined,
      unifiedSocialCreditCode:
        form.unifiedSocialCreditCode.trim() || undefined,
      contactPerson: form.contactPerson.trim() || undefined,
      contactPhone: form.contactPhone.trim() || undefined,
      industry: form.industry.trim() || undefined,
      companySize: form.companySize.trim() || undefined,
      city: form.city.trim() || undefined,
      address: form.address.trim() || undefined,
      website: form.website.trim() || undefined,
      description: form.description.trim() || undefined,
    }
    const profile = await updateEnterpriseProfile(payload)
    applyProfile(profile)
    ElMessage.success('企业画像保存成功')
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    saving.value = false
  }
}

onMounted(loadProfile)
</script>

<template>
  <div v-loading="loading" class="enterprise-profile-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">ENTERPRISE PROFILE</span>
        <h1>企业招聘画像</h1>
        <p>完善企业基本信息和招聘联系方式，提交管理员审核后发布岗位。</p>
      </div>
      <el-tag
        v-if="auditStatus"
        :type="auditStatus === 'APPROVED' ? 'success' : auditStatus === 'REJECTED' ? 'danger' : 'warning'"
        effect="plain"
        size="large"
      >
        {{
          auditStatus === 'APPROVED'
            ? '审核通过'
            : auditStatus === 'REJECTED'
              ? '审核未通过'
              : '待审核'
        }}
      </el-tag>
    </section>

    <el-alert
      v-if="auditMeta"
      :title="auditMeta.title"
      :type="auditMeta.type"
      :description="auditMeta.description"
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
          <h2>企业基本信息</h2>
          <span>用于岗位展示和资质审核</span>
        </div>
        <div class="form-grid">
          <el-form-item label="企业名称" prop="companyName">
            <el-input v-model="form.companyName" placeholder="请输入企业全称" />
          </el-form-item>
          <el-form-item label="企业简称">
            <el-input
              v-model="form.companyShortName"
              placeholder="用于岗位卡片展示"
            />
          </el-form-item>
          <el-form-item label="统一社会信用代码">
            <el-input
              v-model="form.unifiedSocialCreditCode"
              placeholder="用于企业资质审核"
            />
          </el-form-item>
          <el-form-item label="所属行业">
            <el-input
              v-model="form.industry"
              placeholder="如：互联网、软件服务"
            />
          </el-form-item>
          <el-form-item label="企业规模">
            <el-select
              v-model="form.companySize"
              clearable
              allow-create
              filterable
              placeholder="请选择或输入企业规模"
              style="width: 100%"
            >
              <el-option label="20人以下" value="20人以下" />
              <el-option label="20-99人" value="20-99人" />
              <el-option label="100-499人" value="100-499人" />
              <el-option label="500-999人" value="500-999人" />
              <el-option label="1000人以上" value="1000人以上" />
            </el-select>
          </el-form-item>
          <el-form-item label="所在城市">
            <el-input v-model="form.city" placeholder="如：郑州" />
          </el-form-item>
          <el-form-item label="企业地址">
            <el-input v-model="form.address" placeholder="请输入详细地址" />
          </el-form-item>
          <el-form-item label="企业网站">
            <el-input
              v-model="form.website"
              placeholder="https://example.com"
            />
          </el-form-item>
        </div>

        <div class="section-title separated">
          <h2>招聘联系人</h2>
          <span>便于学生或管理员联系</span>
        </div>
        <div class="form-grid contact-grid">
          <el-form-item label="联系人姓名">
            <el-input
              v-model="form.contactPerson"
              placeholder="请输入招聘联系人姓名"
            />
          </el-form-item>
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input
              v-model="form.contactPhone"
              maxlength="11"
              placeholder="请输入11位手机号"
            />
          </el-form-item>
        </div>

        <div class="section-title separated">
          <h2>企业介绍</h2>
          <span>展示业务方向、团队文化和发展情况</span>
        </div>
        <el-form-item>
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="7"
            maxlength="5000"
            show-word-limit
            placeholder="请输入企业介绍"
          />
        </el-form-item>

        <div class="form-actions">
          <el-button type="primary" :loading="saving" @click="submit">
            保存企业画像
          </el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.enterprise-profile-page {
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

.contact-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.form-actions {
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 840px) {
  .form-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 620px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .form-grid,
  .contact-grid {
    grid-template-columns: 1fr;
  }

  .profile-card :deep(.el-card__body) {
    padding: 22px 18px;
  }
}
</style>
