export function formatSalary(job) {
  if (job.salaryMin == null && job.salaryMax == null) {
    return '薪资面议'
  }
  const range = `${job.salaryMin ?? ''}-${job.salaryMax ?? ''}K`
  return job.salaryMonths && job.salaryMonths !== 12
    ? `${range}·${job.salaryMonths}薪`
    : range
}

export function formatDateTime(value) {
  if (!value) {
    return '未填写'
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

export function formatExperience(job) {
  if (job.experienceMin == null && job.experienceMax == null) {
    return '经验不限'
  }
  if (job.experienceMin === 0 && job.experienceMax == null) {
    return '应届生可投'
  }
  if (job.experienceMax == null) {
    return `${job.experienceMin}年以上`
  }
  return `${job.experienceMin ?? 0}-${job.experienceMax}年`
}
