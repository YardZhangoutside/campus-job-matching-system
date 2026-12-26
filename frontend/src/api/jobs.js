import request from '@/utils/request'

export function getJobs(params) {
  return request.get('/jobs', { params })
}

export function getJobDetail(jobId) {
  return request.get(`/jobs/${jobId}`)
}

export function getSkills(category) {
  return request.get('/skills', {
    params: category ? { category } : {},
  })
}
