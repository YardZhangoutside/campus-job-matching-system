<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getSkills } from '@/api/jobs'
import {
  getStudentSkills,
  replaceStudentSkills,
} from '@/api/student'

const loading = ref(true)
const saving = ref(false)
const keyword = ref('')
const category = ref('')
const allSkills = ref([])
const studentSkills = ref([])
const formMap = reactive({})

const categories = computed(() =>
  [...new Set(allSkills.value.map((item) => item.category))].sort(),
)

const filteredSkills = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  return allSkills.value.filter((skill) => {
    const matchesCategory =
      !category.value || skill.category === category.value
    const matchesKeyword =
      !text ||
      skill.skillName.toLowerCase().includes(text) ||
      (skill.aliases || '').toLowerCase().includes(text)
    return matchesCategory && matchesKeyword
  })
})

const selectedCount = computed(
  () => Object.values(formMap).filter((item) => item.checked).length,
)

async function loadData() {
  loading.value = true
  try {
    const [skills, mine] = await Promise.all([
      getSkills(),
      getStudentSkills(),
    ])
    allSkills.value = skills
    studentSkills.value = mine

    const mineMap = new Map(mine.map((item) => [item.skillId, item]))
    for (const item of Object.keys(formMap)) {
      delete formMap[item]
    }
    for (const skill of skills) {
      const selected = mineMap.get(skill.id)
      formMap[skill.id] = {
        checked: Boolean(selected),
        proficiency: selected?.proficiency || 3,
        yearsExperience: selected?.yearsExperience ?? 0,
      }
    }
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    loading.value = false
  }
}

function uncheckSkill(skillId) {
  formMap[skillId].checked = false
}

async function saveSkills() {
  saving.value = true
  try {
    const skills = allSkills.value
      .filter((skill) => formMap[skill.id]?.checked)
      .map((skill) => ({
        skillId: skill.id,
        proficiency: formMap[skill.id].proficiency,
        yearsExperience: formMap[skill.id].yearsExperience ?? 0,
      }))
    const result = await replaceStudentSkills(skills)
    studentSkills.value = result
    ElMessage.success('技能画像保存成功')
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    saving.value = false
  }
}

onMounted(loadData)
</script>

<template>
  <div v-loading="loading" class="skills-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">SKILL PROFILE</span>
        <h1>我的技能画像</h1>
        <p>选择已掌握的技能，设置熟练度与使用年限，系统会用它们计算岗位匹配度。</p>
      </div>
      <div class="selection-summary">
        <strong>{{ selectedCount }}</strong>
        <span>项已选技能</span>
      </div>
    </section>

    <el-card class="filter-card" shadow="never">
      <div class="filters">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索技能名称或别名"
          prefix-icon="Search"
        />
        <el-select
          v-model="category"
          clearable
          placeholder="全部类别"
        >
          <el-option
            v-for="item in categories"
            :key="item"
            :label="item"
            :value="item"
          />
        </el-select>
        <el-button type="primary" :loading="saving" @click="saveSkills">
          保存技能画像
        </el-button>
      </div>
    </el-card>

    <div v-if="filteredSkills.length" class="skill-grid">
      <article
        v-for="skill in filteredSkills"
        :key="skill.id"
        class="skill-card"
        :class="{ selected: formMap[skill.id]?.checked }"
      >
        <div class="skill-card-top">
          <el-checkbox v-model="formMap[skill.id].checked">
            <strong>{{ skill.skillName }}</strong>
          </el-checkbox>
          <el-tag effect="plain" size="small">{{ skill.category }}</el-tag>
        </div>

        <p class="aliases">{{ skill.aliases || '暂无技能别名' }}</p>

        <div class="skill-controls">
          <div>
            <span>熟练度</span>
            <el-rate
              v-model="formMap[skill.id].proficiency"
              :disabled="!formMap[skill.id].checked"
              :max="5"
              show-score
              score-template="{value}级"
            />
          </div>
          <div class="years-field">
            <span>使用年限</span>
            <el-input-number
              v-model="formMap[skill.id].yearsExperience"
              :disabled="!formMap[skill.id].checked"
              :min="0"
              :max="50"
              :step="0.5"
              :precision="1"
              controls-position="right"
            />
          </div>
        </div>

        <el-button
          v-if="formMap[skill.id].checked"
          class="clear-selection"
          text
          size="small"
          @click="uncheckSkill(skill.id)"
        >
          取消选择
        </el-button>
      </article>
    </div>

    <el-empty v-else description="没有找到匹配的技能" />
  </div>
</template>

<style scoped>
.skills-page {
  display: grid;
  gap: 22px;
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
  max-width: 760px;
  margin: 0;
  color: #64748b;
}

.selection-summary {
  min-width: 110px;
  padding: 14px 18px;
  text-align: center;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.selection-summary strong,
.selection-summary span {
  display: block;
}

.selection-summary strong {
  color: #2563eb;
  font-size: 28px;
}

.selection-summary span {
  margin-top: 2px;
  color: #64748b;
  font-size: 12px;
}

.filter-card {
  border: 1px solid #e5e7eb;
  border-radius: 14px;
}

.filter-card :deep(.el-card__body) {
  padding: 16px;
}

.filters {
  display: grid;
  grid-template-columns: minmax(240px, 1fr) 200px auto;
  gap: 12px;
}

.skill-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.skill-card {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 196px;
  padding: 20px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.skill-card.selected {
  border-color: #93c5fd;
  box-shadow: 0 10px 28px rgb(37 99 235 / 10%);
}

.skill-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.aliases {
  min-height: 20px;
  margin: 10px 0 18px;
  overflow: hidden;
  color: #94a3b8;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.skill-controls {
  display: grid;
  gap: 14px;
  margin-top: auto;
}

.skill-controls > div > span {
  display: block;
  margin-bottom: 6px;
  color: #64748b;
  font-size: 13px;
}

.years-field :deep(.el-input-number) {
  width: 100%;
}

.clear-selection {
  position: absolute;
  top: 10px;
  right: 10px;
  opacity: 0;
}

.skill-card:hover .clear-selection,
.skill-card.selected .clear-selection {
  opacity: 1;
}

@media (max-width: 980px) {
  .skill-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .filters,
  .skill-grid {
    grid-template-columns: 1fr;
  }
}
</style>
