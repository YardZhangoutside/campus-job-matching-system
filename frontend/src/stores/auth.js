import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

function readStoredUser() {
  try {
    return JSON.parse(localStorage.getItem('user') || 'null')
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(readStoredUser())

  const isLoggedIn = computed(() => Boolean(token.value))
  const roleCode = computed(() => user.value?.roleCode || '')

  function setSession(loginData) {
    token.value = loginData.token
    user.value = loginData.user
    localStorage.setItem('token', loginData.token)
    localStorage.setItem('user', JSON.stringify(loginData.user))
  }

  function setUser(userData) {
    user.value = userData
    localStorage.setItem('user', JSON.stringify(userData))
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }

  return {
    token,
    user,
    isLoggedIn,
    roleCode,
    setSession,
    setUser,
    logout,
  }
})
