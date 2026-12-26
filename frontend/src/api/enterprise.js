import request from '@/utils/request'

export function getEnterpriseProfile() {
  return request.get('/enterprise/profile')
}

export function updateEnterpriseProfile(data) {
  return request.put('/enterprise/profile', data)
}

export function getEnterpriseJobs(params) {
  return request.get('/enterprise/jobs', { params })
}

export function getEnterpriseJob(jobId) {
  return request.get(`/enterprise/jobs/${jobId}`)
}

export function createEnterpriseJob(data) {
  return request.post('/enterprise/jobs', data)
}

export function updateEnterpriseJob(jobId, data) {
  return request.put(`/enterprise/jobs/${jobId}`, data)
}

export function getEnterpriseApplications(params) {
  return request.get('/enterprise/applications', { params })
}

export function getEnterpriseApplication(applicationId) {
  return request.get(`/enterprise/applications/${applicationId}`)
}

export function updateEnterpriseApplicationStatus(applicationId, data) {
  return request.put(`/enterprise/applications/${applicationId}/status`, data)
}
