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

const roleMenus = computed(() => {
  if (authStore.roleCode === 'STUDENT') {
    return [
      { label: '个人画像', path: '/student/profile' },
      { label: '我的技能', path: '/student/skills' },
      { label: '我的简历', path: '/student/resumes' },
      { label: '能力测评', path: '/student/assessments' },
      { label: '智能推荐', path: '/student/recommendations' },
      { label: '我的收藏', path: '/student/favorites' },
      { label: '投递记录', path: '/student/applications' },
    ]
  }
  if (authStore.roleCode === 'ENTERPRISE') {
    return [
      { label: '企业画像', path: '/enterprise/profile' },
      { label: '岗位管理', path: '/enterprise/jobs' },
      { label: '投递处理', path: '/enterprise/applications' },
    ]
  }
  if (authStore.roleCode === 'ADMIN') {
    return [
      { label: '数据看板', path: '/admin/dashboard' },
      { label: '企业审核', path: '/admin/companies' },
      { label: '岗位审核', path: '/admin/jobs' },
    ]
  }
  return []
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
          <nav class="main-nav">
            <router-link
              to="/jobs"
              :class="{ active: route.path.startsWith('/jobs') }"
            >
              岗位中心
            </router-link>
            <router-link
              v-for="item in roleMenus"
              :key="item.path"
              :to="item.path"
              :class="{ active: route.path === item.path }"
            >
              {{ item.label }}
            </router-link>
          </nav>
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

.main-nav {
  display: flex;
  gap: 6px;
  align-items: center;
  margin-right: 8px;
}

.main-nav a {
  padding: 8px 10px;
  color: #64748b;
  font-size: 14px;
  border-radius: 8px;
  transition:
    color 0.2s ease,
    background 0.2s ease;
}

.main-nav a:hover,
.main-nav a.active {
  color: #2563eb;
  background: #eff6ff;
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

  .header-actions {
    flex-wrap: wrap;
  }

  .brand small {
    display: none;
  }
}
</style>
