import request from '@/utils/request'

export function getResumes() {
  return request.get('/student/resumes')
}

export function getStudentSkills() {
  return request.get('/student/skills')
}

export function replaceStudentSkills(skills) {
  return request.put('/student/skills', { skills })
}

export function getFavoriteStatus(jobId) {
  return request.get(`/student/favorites/${jobId}/status`)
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
