import axios from 'axios'
import request from '@/utils/request'

export function getResumes() {
  return request.get('/student/resumes')
}

export function createResume(data) {
  return request.post('/student/resumes', data)
}

export function updateResume(resumeId, data) {
  return request.put(`/student/resumes/${resumeId}`, data)
}

export function setDefaultResume(resumeId) {
  return request.put(`/student/resumes/${resumeId}/default`)
}

export function deleteResume(resumeId) {
  return request.delete(`/student/resumes/${resumeId}`)
}

export function uploadResumeFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/student/resumes/upload', formData)
}

export function downloadResumeFile(fileUrl) {
  return axios
    .get(fileUrl, {
      headers: {
        Authorization: `Bearer ${localStorage.getItem('token') || ''}`,
      },
      responseType: 'blob',
    })
    .then((response) => response.data)
}

export function getStudentSkills() {
  return request.get('/student/skills')
}

export function replaceStudentSkills(skills) {
  return request.put('/student/skills', { skills })
}

export function submitAssessment(data) {
  return request.post('/student/assessments', data)
}

export function getAssessments() {
  return request.get('/student/assessments')
}

export function getLatestAssessment() {
  return request.get('/student/assessments/latest')
}

export function getRecommendations(params) {
  return request.get('/student/recommendations', { params })
}

export function getFavoriteStatus(jobId) {
  return request.get(`/student/favorites/${jobId}/status`)
}

export function getFavorites(params) {
  return request.get('/student/favorites', { params })
}

export function addFavorite(jobId) {
  return request.post(`/student/favorites/${jobId}`)
}

export function removeFavorite(jobId) {
  return request.delete(`/student/favorites/${jobId}`)
}

export function applyJob(data) {
  return request.post('/student/applications', data)
}

export function getApplications(params) {
  return request.get('/student/applications', { params })
}

export function withdrawApplication(applicationId) {
  return request.put(`/student/applications/${applicationId}/withdraw`)
}
