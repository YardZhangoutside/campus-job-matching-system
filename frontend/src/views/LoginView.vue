<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
  ],
}

onMounted(() => {
  if (typeof route.query.username === 'string') {
    form.username = route.query.username
  }
})

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  loading.value = true
  try {
    const data = await login({
      username: form.username.trim(),
      password: form.password,
    })
    authStore.setSession(data)
    ElMessage.success('登录成功')

    const redirect = route.query.redirect
    if (typeof redirect === 'string' && redirect.startsWith('/')) {
      router.replace(redirect)
    } else {
      router.replace('/jobs')
    }
  } catch {
    // 请求拦截器已显示后端返回的具体错误。
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="auth-page">
    <div class="auth-intro">
      <span class="eyebrow">CAMPUS CAREER</span>
      <h1>让合适的岗位更快找到你</h1>
      <p>
        汇总求职画像、岗位技能、投递进度与智能推荐，帮助学生和企业完成更清晰的供需匹配。
      </p>
      <div class="feature-list">
        <span>双画像技能匹配</span>
        <span>求职流程跟踪</span>
        <span>可解释推荐结果</span>
      </div>
    </div>

    <el-card class="auth-card" shadow="always">
      <div class="card-heading">
        <h2>欢迎回来</h2>
        <p>使用学生、企业或管理员账号登录</p>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
        @keyup.enter="submit"
      >
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            autocomplete="username"
            prefix-icon="User"
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            autocomplete="current-password"
            show-password
            prefix-icon="Lock"
          />
        </el-form-item>

        <el-button
          class="submit-button"
          type="primary"
          :loading="loading"
          native-type="button"
          @click="submit"
        >
          登录
        </el-button>
      </el-form>

      <div class="auth-switch">
        还没有账号？
        <router-link to="/register">立即注册</router-link>
      </div>
    </el-card>
  </section>
</template>

<style scoped>
.auth-page {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(340px, 430px);
  gap: 64px;
  align-items: center;
  min-height: calc(100vh - 180px);
}

.auth-intro {
  max-width: 560px;
  padding-left: 12px;
}

.eyebrow {
  color: #2563eb;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.14em;
}

.auth-intro h1 {
  margin: 18px 0 22px;
  color: #0f172a;
  font-size: clamp(36px, 5vw, 58px);
  line-height: 1.14;
  letter-spacing: -0.04em;
}

.auth-intro p {
  margin: 0;
  color: #64748b;
  font-size: 17px;
  line-height: 1.9;
}

.feature-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 28px;
}

.feature-list span {
  padding: 8px 13px;
  color: #334155;
  font-size: 13px;
  background: #e8eefc;
  border: 1px solid #d5e0f7;
  border-radius: 999px;
}

.auth-card {
  border: 1px solid #e5e7eb;
  border-radius: 18px;
}

.auth-card :deep(.el-card__body) {
  padding: 34px;
}

.card-heading {
  margin-bottom: 26px;
}

.card-heading h2 {
  margin: 0;
  color: #111827;
  font-size: 26px;
}

.card-heading p {
  margin: 8px 0 0;
  color: #6b7280;
  font-size: 14px;
}

.submit-button {
  width: 100%;
  margin-top: 6px;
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

@media (max-width: 860px) {
  .auth-page {
    grid-template-columns: 1fr;
    gap: 28px;
    padding-top: 20px;
  }

  .auth-intro {
    padding: 0;
    text-align: center;
  }

  .feature-list {
    justify-content: center;
  }
}
</style>
