<script setup>
defineProps({
  title: {
    type: String,
    required: true,
  },
  description: {
    type: String,
    default: '',
  },
})
</script>

<template>
  <el-card shadow="never">
    <template #header>
      <div class="placeholder-header">
        <h1>{{ title }}</h1>
      </div>
    </template>
    <p class="placeholder-description">{{ description }}</p>
  </el-card>
</template>

<style scoped>
.placeholder-header h1 {
  margin: 0;
  color: #111827;
  font-size: 24px;
  font-weight: 650;
}

.placeholder-description {
  margin: 0;
  color: #6b7280;
  line-height: 1.8;
}
</style>
