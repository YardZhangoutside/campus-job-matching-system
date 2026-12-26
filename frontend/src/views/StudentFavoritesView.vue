<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getFavorites,
  removeFavorite,
} from '@/api/student'
import {
  formatExperience,
  formatSalary,
} from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const favorites = ref([])
const current = ref(1)
const size = 6
const total = ref(0)

async function loadFavorites() {
  loading.value = true
  try {
    const data = await getFavorites({
      current: current.value,
      size,
    })
    favorites.value = data.records || []
    total.value = data.total || 0
    current.value = data.current || 1
  } catch {
    favorites.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function cancelFavorite(job) {
  try {
    await ElMessageBox.confirm(
      `确定取消收藏“${job.title}”吗？`,
      '取消收藏',
      {
        type: 'warning',
        confirmButtonText: '取消收藏',
        cancelButtonText: '保留',
      },
    )
    await removeFavorite(job.id)
    ElMessage.success('已取消收藏')
    await loadFavorites()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      // 请求拦截器已显示错误。
    }
  }
}

function changePage(page) {
  current.value = page
  loadFavorites()
}

onMounted(loadFavorites)
</script>

<template>
  <div class="favorites-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">FAVORITE JOBS</span>
        <h1>我的收藏</h1>
        <p>集中查看感兴趣的岗位，及时比较并进入岗位详情完成投递。</p>
      </div>
      <el-tag type="info" effect="plain" size="large">
        共 {{ total }} 个收藏岗位
      </el-tag>
    </section>

    <div v-loading="loading" class="favorite-grid">
      <article v-for="job in favorites" :key="job.id" class="favorite-card">
        <div class="card-top">
          <div>
            <h2>{{ job.title }}</h2>
            <p>{{ job.companyName || job.companyShortName || '企业信息待补充' }}</p>
          </div>
          <strong>{{ formatSalary(job) }}</strong>
        </div>

        <div class="meta-row">
          <span><el-icon><Location /></el-icon>{{ job.city }}{{ job.district ? ` · ${job.district}` : '' }}</span>
          <span><el-icon><Briefcase /></el-icon>{{ job.category }}</span>
          <span><el-icon><Reading /></el-icon>{{ job.educationReq || '学历不限' }}</span>
          <span><el-icon><Clock /></el-icon>{{ formatExperience(job) }}</span>
        </div>

        <div class="skill-tags">
          <el-tag
            v-for="skill in job.skills || []"
            :key="skill.skillId"
            effect="plain"
            round
          >
            {{ skill.skillName }}
          </el-tag>
          <span v-if="!job.skills?.length" class="muted">暂无技能标签</span>
        </div>

        <div class="card-footer">
          <el-button
            type="danger"
            plain
            icon="StarFilled"
            @click="cancelFavorite(job)"
          >
            取消收藏
          </el-button>
          <el-button
            type="primary"
            icon="View"
            @click="router.push(`/jobs/${job.id}`)"
          >
            查看详情
          </el-button>
        </div>
      </article>

      <el-empty
        v-if="!favorites.length && !loading"
        class="empty-state"
        description="还没有收藏岗位"
      >
        <el-button type="primary" @click="router.push('/jobs')">
          去岗位中心看看
        </el-button>
      </el-empty>
    </div>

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
  </div>
</template>

<style scoped>
.favorites-page {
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

.favorite-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
  min-height: 300px;
}

.favorite-card {
  display: flex;
  flex-direction: column;
  padding: 22px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  box-shadow: 0 8px 25px rgb(15 23 42 / 4%);
}

.card-top {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  justify-content: space-between;
}

.card-top h2 {
  margin: 0;
  color: #111827;
  font-size: 20px;
}

.card-top p {
  margin: 7px 0 0;
  color: #64748b;
}

.card-top > strong {
  flex: 0 0 auto;
  color: #dc2626;
  font-size: 18px;
}

.meta-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 14px;
  margin: 20px 0 16px;
  color: #475569;
  font-size: 13px;
}

.meta-row span {
  display: flex;
  gap: 6px;
  align-items: center;
}

.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  min-height: 26px;
}

.muted {
  color: #94a3b8;
  font-size: 13px;
}

.card-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: auto;
  padding-top: 20px;
  border-top: 1px solid #f1f5f9;
}

.empty-state {
  grid-column: 1 / -1;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
}

@media (max-width: 800px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .favorite-grid {
    grid-template-columns: 1fr;
  }
}
</style>
