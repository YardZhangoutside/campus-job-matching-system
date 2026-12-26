<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const roleLabel = computed(() => {
  const labels = {
    STUDENT: '学生',
    ENTERPRISE: '企业',
    ADMIN: '管理员',
  }
  return labels[authStore.roleCode] || ''
})

function logout() {
  authStore.logout()
  router.push('/jobs')
}
</script>

<template>
  <el-container class="app-shell">
    <el-header class="app-header">
      <div class="header-inner">
        <router-link class="brand" to="/jobs">
          <span class="brand-mark">职</span>
          <span>
            <strong>大学生智能求职系统</strong>
            <small>岗位匹配与求职管理平台</small>
          </span>
        </router-link>

        <div class="header-actions">
          <el-button text @click="router.push('/jobs')">岗位中心</el-button>
          <el-tag v-if="authStore.isLoggedIn" type="success" effect="plain">
            {{ roleLabel }} · {{ authStore.user?.username }}
          </el-tag>
          <el-button
            v-if="!authStore.isLoggedIn"
            type="primary"
            @click="router.push('/login')"
          >
            登录
          </el-button>
          <el-button
            v-if="!authStore.isLoggedIn"
            @click="router.push('/register')"
          >
            注册
          </el-button>
          <el-button v-else @click="logout">退出登录</el-button>
        </div>
      </div>
    </el-header>

    <el-main class="app-main">
      <router-view :key="route.fullPath" />
    </el-main>
  </el-container>
</template>

<style scoped>
.app-shell {
  min-height: 100vh;
}

.app-header {
  height: 72px;
  padding: 0;
  background: #ffffff;
  border-bottom: 1px solid #e5e7eb;
  box-shadow: 0 2px 12px rgb(15 23 42 / 5%);
}

.header-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: min(1180px, calc(100% - 40px));
  height: 100%;
  margin: 0 auto;
}

.brand {
  display: flex;
  gap: 12px;
  align-items: center;
}

.brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  color: #ffffff;
  font-size: 20px;
  font-weight: 700;
  background: #2563eb;
  border-radius: 12px;
  place-items: center;
}

.brand strong,
.brand small {
  display: block;
}

.brand strong {
  color: #111827;
  font-size: 17px;
}

.brand small {
  margin-top: 2px;
  color: #6b7280;
  font-size: 12px;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.app-main {
  width: min(1180px, calc(100% - 40px));
  margin: 0 auto;
  padding: 32px 0 48px;
}

@media (max-width: 720px) {
  .app-header {
    height: auto;
    padding: 14px 0;
  }

  .header-inner {
    flex-direction: column;
    gap: 12px;
    align-items: flex-start;
  }

  .brand small {
    display: none;
  }
}
</style>
