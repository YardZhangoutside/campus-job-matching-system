import request from '@/utils/request'

export function getStatisticsOverview() {
  return request.get('/admin/statistics/overview')
}

export function getAdminCompanies(params) {
  return request.get('/admin/companies', { params })
}

export function auditCompany(companyId, data) {
  return request.put(`/admin/companies/${companyId}/audit`, data)
}

export function getAdminJobs(params) {
  return request.get('/admin/jobs', { params })
}

export function auditJob(jobId, data) {
  return request.put(`/admin/jobs/${jobId}/audit`, data)
}
