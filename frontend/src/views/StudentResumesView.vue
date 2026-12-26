<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createResume,
  deleteResume,
  downloadResumeFile,
  getResumes,
  setDefaultResume,
  updateResume,
  uploadResumeFile,
} from '@/api/student'
import { formatDateTime } from '@/utils/format'

const loading = ref(true)
const saving = ref(false)
const uploading = ref(false)
const resumes = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()
const previewVisible = ref(false)
const previewLoading = ref(false)
const previewType = ref('text')
const previewText = ref('')
const previewUrl = ref('')
const previewFileName = ref('')

const form = reactive({
  resumeName: '',
  fileName: '',
  fileUrl: '',
  parsedText: '',
  educationExperience: '',
  projectExperience: '',
  workExperience: '',
  certificates: '',
  selfEvaluation: '',
})

const dialogTitle = computed(() =>
  editingId.value ? '编辑简历' : '新建简历',
)

const rules = {
  resumeName: [
    { required: true, message: '请输入简历名称', trigger: 'blur' },
    { max: 100, message: '不能超过100个字符', trigger: 'blur' },
  ],
}

function resetForm() {
  editingId.value = null
  Object.assign(form, {
    resumeName: '',
    fileName: '',
    fileUrl: '',
    parsedText: '',
    educationExperience: '',
    projectExperience: '',
    workExperience: '',
    certificates: '',
    selfEvaluation: '',
  })
  formRef.value?.clearValidate()
}

async function loadResumes() {
  loading.value = true
  try {
    resumes.value = await getResumes()
  } catch {
    resumes.value = []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(resume) {
  editingId.value = resume.id
  Object.assign(form, {
    resumeName: resume.resumeName || '',
    fileName: resume.fileName || '',
    fileUrl: resume.fileUrl || '',
    parsedText: resume.parsedText || '',
    educationExperience: resume.educationExperience || '',
    projectExperience: resume.projectExperience || '',
    workExperience: resume.workExperience || '',
    certificates: resume.certificates || '',
    selfEvaluation: resume.selfEvaluation || '',
  })
  dialogVisible.value = true
}

async function uploadFile(options) {
  const file = options.file
  const allowed = /\.(pdf|doc|docx|txt)$/i.test(file.name)
  if (!allowed) {
    ElMessage.warning('仅支持 PDF、DOC、DOCX 和 TXT 文件')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('简历文件不能超过 5MB')
    return
  }

  uploading.value = true
  try {
    const result = await uploadResumeFile(file)
    form.fileName = result.fileName
    form.fileUrl = result.fileUrl
    ElMessage.success('简历文件上传成功')
    options.onSuccess?.(result)
  } catch (error) {
    options.onError?.(error)
  } finally {
    uploading.value = false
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
      resumeName: form.resumeName.trim(),
      fileName: form.fileName || undefined,
      fileUrl: form.fileUrl || undefined,
      parsedText: form.parsedText.trim() || undefined,
      educationExperience: form.educationExperience.trim() || undefined,
      projectExperience: form.projectExperience.trim() || undefined,
      workExperience: form.workExperience.trim() || undefined,
      certificates: form.certificates.trim() || undefined,
      selfEvaluation: form.selfEvaluation.trim() || undefined,
    }
    if (editingId.value) {
      await updateResume(editingId.value, payload)
      ElMessage.success('简历修改成功')
    } else {
      await createResume(payload)
      ElMessage.success('简历创建成功')
    }
    dialogVisible.value = false
    await loadResumes()
  } catch {
    // 请求拦截器已显示错误。
  } finally {
    saving.value = false
  }
}

async function makeDefault(resume) {
  try {
    await setDefaultResume(resume.id)
    ElMessage.success('默认简历设置成功')
    await loadResumes()
  } catch {
    // 请求拦截器已显示错误。
  }
}

async function removeResume(resume) {
  try {
    await ElMessageBox.confirm(
      `确定删除简历“${resume.resumeName}”吗？`,
      '删除确认',
      {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消',
      },
    )
    await deleteResume(resume.id)
    ElMessage.success('简历删除成功')
    await loadResumes()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      // 请求拦截器已显示错误。
    }
  }
}

async function downloadFile(resume) {
  if (!resume.fileUrl) {
    return
  }
  try {
    const blob = await downloadResumeFile(resume.fileUrl)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = resume.fileName || resume.resumeName
    link.click()
    URL.revokeObjectURL(url)
  } catch {
    ElMessage.error('简历文件下载失败')
  }
}

async function previewFile(resume) {
  if (!resume.fileUrl) {
    ElMessage.warning('该简历尚未上传原始文件')
    return
  }

  const fileName = resume.fileName || resume.fileUrl
  const extension = fileName.split('.').pop()?.toLowerCase() || ''
  previewFileName.value = fileName
  previewText.value = ''
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = ''
  }
  previewVisible.value = true
  previewLoading.value = true

  try {
    const blob = await downloadResumeFile(resume.fileUrl)
    if (extension === 'pdf') {
      previewType.value = 'pdf'
      previewUrl.value = URL.createObjectURL(
        new Blob([blob], { type: 'application/pdf' }),
      )
    } else if (extension === 'txt') {
      previewType.value = 'text'
      previewText.value = await blob.text()
    } else if (extension === 'docx') {
      previewType.value = 'text'
      const mammothModule = await import('mammoth')
      const mammoth = mammothModule.default || mammothModule
      const result = await mammoth.extractRawText({
        arrayBuffer: await blob.arrayBuffer(),
      })
      previewText.value = result.value?.trim() || 'DOCX 文件中未提取到文本内容'
    } else {
      previewType.value = 'unsupported'
      previewText.value =
        '浏览器暂不支持直接预览 DOC 文件，请下载后使用 Word 查看。'
    }
  } catch {
    previewType.value = 'unsupported'
    previewText.value = '文件预览失败，请下载后查看。'
  } finally {
    previewLoading.value = false
  }
}

function closePreview() {
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = ''
  }
}

onMounted(loadResumes)
onBeforeUnmount(closePreview)
</script>

<template>
  <div class="resume-page">
    <section class="page-header">
      <div>
        <span class="eyebrow">RESUME CENTER</span>
        <h1>我的简历</h1>
        <p>维护多份求职简历，上传原始文件并指定默认投递简历。</p>
      </div>
      <el-button type="primary" icon="Plus" @click="openCreate">
        新建简历
      </el-button>
    </section>

    <div v-loading="loading" class="resume-list">
      <article v-for="resume in resumes" :key="resume.id" class="resume-card">
        <div class="resume-card-head">
          <div>
            <div class="title-row">
              <h2>{{ resume.resumeName }}</h2>
              <el-tag v-if="resume.isDefault === 1" type="success" round>
                默认简历
              </el-tag>
            </div>
            <p>更新于 {{ formatDateTime(resume.updatedAt) }}</p>
          </div>
          <div class="card-actions">
            <el-button
              v-if="resume.isDefault !== 1"
              text
              type="primary"
              @click="makeDefault(resume)"
            >
              设为默认
            </el-button>
            <el-button text icon="Edit" @click="openEdit(resume)">编辑</el-button>
            <el-button text type="danger" icon="Delete" @click="removeResume(resume)">
              删除
            </el-button>
          </div>
        </div>

        <div v-if="resume.fileUrl" class="file-box">
          <el-icon size="22"><Document /></el-icon>
          <div>
            <strong>{{ resume.fileName }}</strong>
            <span>已上传简历文件</span>
          </div>
          <div class="file-actions">
            <el-button
              text
              type="primary"
              icon="View"
              @click="previewFile(resume)"
            >
              预览
            </el-button>
            <el-button
              text
              type="primary"
              icon="Download"
              @click="downloadFile(resume)"
            >
              下载
            </el-button>
          </div>
        </div>
        <div v-else class="file-box empty-file">
          <el-icon size="22"><DocumentAdd /></el-icon>
          <div>
            <strong>尚未上传原始文件</strong>
            <span>可以在编辑简历时补充 PDF、DOC、DOCX 或 TXT 文件</span>
          </div>
        </div>

        <div class="resume-content">
          <div>
            <span>技能与摘要</span>
            <p>{{ resume.parsedText || '暂无解析文本' }}</p>
          </div>
          <div>
            <span>教育经历</span>
            <p>{{ resume.educationExperience || '暂无教育经历' }}</p>
          </div>
          <div>
            <span>项目经历</span>
            <p>{{ resume.projectExperience || '暂无项目经历' }}</p>
          </div>
        </div>
      </article>

      <el-empty
        v-if="!resumes.length && !loading"
        description="暂无简历"
      >
        <el-button type="primary" @click="openCreate">创建第一份简历</el-button>
      </el-empty>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="min(760px, calc(100vw - 32px))"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
      >
        <el-form-item label="简历名称" prop="resumeName">
          <el-input
            v-model="form.resumeName"
            placeholder="如：Java后端开发简历"
          />
        </el-form-item>

        <el-form-item label="原始简历文件">
          <div class="upload-row">
            <el-upload
              :show-file-list="false"
              :http-request="uploadFile"
              accept=".pdf,.doc,.docx,.txt"
            >
              <el-button :loading="uploading" icon="Upload">
                上传简历文件
              </el-button>
            </el-upload>
            <span v-if="form.fileName">
              已上传：{{ form.fileName }}
            </span>
            <span v-else>支持 PDF、DOC、DOCX、TXT，最大 5MB</span>
          </div>
        </el-form-item>

        <el-form-item label="技能与简历摘要">
          <el-input
            v-model="form.parsedText"
            type="textarea"
            :rows="3"
            placeholder="如：Java、Spring Boot、MySQL、Redis、Vue 3"
          />
        </el-form-item>

        <div class="dialog-grid">
          <el-form-item label="教育经历">
            <el-input
              v-model="form.educationExperience"
              type="textarea"
              :rows="4"
            />
          </el-form-item>
          <el-form-item label="项目经历">
            <el-input
              v-model="form.projectExperience"
              type="textarea"
              :rows="4"
            />
          </el-form-item>
          <el-form-item label="实习或工作经历">
            <el-input
              v-model="form.workExperience"
              type="textarea"
              :rows="4"
            />
          </el-form-item>
          <el-form-item label="证书与获奖情况">
            <el-input
              v-model="form.certificates"
              type="textarea"
              :rows="4"
            />
          </el-form-item>
        </div>

        <el-form-item label="自我评价">
          <el-input
            v-model="form.selfEvaluation"
            type="textarea"
            :rows="4"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">
          保存简历
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="previewVisible"
      :title="`简历预览 · ${previewFileName}`"
      width="min(900px, calc(100vw - 32px))"
      top="5vh"
      destroy-on-close
      @closed="closePreview"
    >
      <div v-loading="previewLoading" class="preview-shell">
        <iframe
          v-if="previewType === 'pdf' && previewUrl"
          class="pdf-preview"
          :src="previewUrl"
          title="PDF 简历预览"
        />
        <pre
          v-else-if="previewType === 'text'"
          class="text-preview"
        >{{ previewText }}</pre>
        <el-result
          v-else-if="previewType === 'unsupported'"
          icon="info"
          title="暂不支持在线预览"
          :sub-title="previewText"
        />
      </div>
      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.resume-page {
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

.resume-list {
  display: grid;
  gap: 18px;
  min-height: 260px;
}

.resume-card {
  padding: 24px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.resume-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.title-row {
  display: flex;
  gap: 10px;
  align-items: center;
}

.title-row h2 {
  margin: 0;
  color: #111827;
  font-size: 21px;
}

.resume-card-head p {
  margin: 7px 0 0;
  color: #94a3b8;
  font-size: 13px;
}

.card-actions {
  display: flex;
  flex-wrap: wrap;
}

.file-box {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 14px 16px;
  margin: 18px 0;
  color: #1d4ed8;
  background: #eff6ff;
  border: 1px solid #dbeafe;
  border-radius: 12px;
}

.file-box > div {
  flex: 1;
}

.file-box .file-actions {
  display: flex;
  flex: 0 0 auto;
  gap: 2px;
}

.file-box strong,
.file-box span {
  display: block;
}

.file-box strong {
  color: #1e3a8a;
}

.file-box span {
  margin-top: 2px;
  color: #64748b;
  font-size: 12px;
}

.file-box.empty-file {
  color: #64748b;
  background: #f8fafc;
  border-color: #e2e8f0;
}

.file-box.empty-file strong {
  color: #475569;
}

.resume-content {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.resume-content > div {
  min-width: 0;
  padding: 14px;
  background: #f8fafc;
  border-radius: 10px;
}

.resume-content span {
  color: #64748b;
  font-size: 12px;
  font-weight: 600;
}

.resume-content p {
  display: -webkit-box;
  margin: 8px 0 0;
  overflow: hidden;
  color: #334155;
  font-size: 13px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
}

.upload-row {
  display: flex;
  gap: 14px;
  align-items: center;
}

.upload-row > span {
  color: #64748b;
  font-size: 13px;
}

.dialog-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 18px;
}

.preview-shell {
  min-height: 220px;
}

.text-preview {
  max-height: 65vh;
  padding: 22px;
  margin: 0;
  overflow: auto;
  color: #334155;
  font-family: "Microsoft YaHei", monospace;
  font-size: 14px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.pdf-preview {
  width: 100%;
  height: 65vh;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

@media (max-width: 760px) {
  .page-header,
  .resume-card-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .resume-content,
  .dialog-grid {
    grid-template-columns: 1fr;
  }

  .upload-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
