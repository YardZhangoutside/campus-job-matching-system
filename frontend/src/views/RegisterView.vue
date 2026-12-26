<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/auth'

const router = useRouter()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  phone: '',
  email: '',
  roleCode: 'STUDENT',
})

const validateConfirmPassword = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const validatePhone = (_rule, value, callback) => {
  if (!value || /^1\d{10}$/.test(value)) {
    callback()
  } else {
    callback(new Error('请输入11位手机号'))
  }
}

const rules = {
  roleCode: [
    { required: true, message: '请选择注册角色', trigger: 'change' },
  ],
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    {
      min: 4,
      max: 30,
      message: '用户名长度必须为4到30个字符',
      trigger: 'blur',
    },
    {
      pattern: /^[a-zA-Z0-9_]+$/,
      message: '只能包含字母、数字和下划线',
      trigger: 'blur',
    },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      min: 6,
      max: 64,
      message: '密码长度必须为6到64个字符',
      trigger: 'blur',
    },
  ],
  confirmPassword: [
    { validator: validateConfirmPassword, trigger: 'blur' },
  ],
  realName: [
    { required: true, message: '请输入姓名或联系人姓名', trigger: 'blur' },
    { max: 50, message: '不能超过50个字符', trigger: 'blur' },
  ],
  phone: [
    { validator: validatePhone, trigger: 'blur' },
  ],
  email: [
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' },
  ],
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  loading.value = true
  try {
    const payload = {
      username: form.username.trim(),
      password: form.password,
      realName: form.realName.trim(),
      roleCode: form.roleCode,
    }
    if (form.phone.trim()) {
      payload.phone = form.phone.trim()
    }
    if (form.email.trim()) {
      payload.email = form.email.trim()
    }

    await register(payload)
    ElMessage.success('注册成功，请登录')
    router.replace({
      path: '/login',
      query: {
        username: form.username.trim(),
      },
    })
  } catch {
    // 请求拦截器已显示具体错误。
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="register-page">
    <div class="page-heading">
      <span class="eyebrow">CREATE ACCOUNT</span>
      <h1>创建你的求职管理账号</h1>
      <p>学生可以维护画像和简历，企业可以发布岗位并处理投递。</p>
    </div>

    <el-card class="register-card" shadow="always">
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
      >
        <div class="role-selector">
          <el-form-item label="注册身份" prop="roleCode">
            <el-radio-group v-model="form.roleCode">
              <el-radio-button value="STUDENT">学生</el-radio-button>
              <el-radio-button value="ENTERPRISE">企业招聘人员</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </div>

        <div class="form-grid">
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="form.username"
              placeholder="4-30位字母、数字或下划线"
              autocomplete="username"
              prefix-icon="User"
            />
          </el-form-item>

          <el-form-item label="姓名或联系人姓名" prop="realName">
            <el-input
              v-model="form.realName"
              placeholder="请输入真实姓名"
              prefix-icon="Postcard"
            />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="至少6位字符"
              autocomplete="new-password"
              show-password
              prefix-icon="Lock"
            />
          </el-form-item>

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="再次输入密码"
              autocomplete="new-password"
              show-password
              prefix-icon="Lock"
            />
          </el-form-item>

          <el-form-item label="手机号（可选）" prop="phone">
            <el-input
              v-model="form.phone"
              maxlength="11"
              placeholder="请输入11位手机号"
              prefix-icon="Phone"
            />
          </el-form-item>

          <el-form-item label="邮箱（可选）" prop="email">
            <el-input
              v-model="form.email"
              placeholder="example@email.com"
              prefix-icon="Message"
            />
          </el-form-item>
        </div>

        <el-button
          class="submit-button"
          type="primary"
          :loading="loading"
          native-type="button"
          @click="submit"
        >
          注册账号
        </el-button>
      </el-form>

      <div class="auth-switch">
        已有账号？
        <router-link to="/login">返回登录</router-link>
      </div>
    </el-card>
  </section>
</template>

<style scoped>
.register-page {
  max-width: 880px;
  margin: 0 auto;
}

.page-heading {
  margin-bottom: 24px;
  text-align: center;
}

.eyebrow {
  color: #2563eb;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.14em;
}

.page-heading h1 {
  margin: 12px 0 10px;
  color: #0f172a;
  font-size: 34px;
}

.page-heading p {
  margin: 0;
  color: #64748b;
}

.register-card {
  border: 1px solid #e5e7eb;
  border-radius: 18px;
}

.register-card :deep(.el-card__body) {
  padding: 34px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 20px;
}

.role-selector {
  padding: 16px 18px 0;
  margin-bottom: 22px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
}

.submit-button {
  width: 100%;
  margin-top: 8px;
}

.auth-switch {
  margin-top: 22px;
  color: #6b7280;
  font-size: 14px;
  text-align: center;
}

.auth-switch a {
  color: #2563eb;
  font-weight: 600;
}

@media (max-width: 680px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .register-card :deep(.el-card__body) {
    padding: 24px 18px;
  }
}
</style>
