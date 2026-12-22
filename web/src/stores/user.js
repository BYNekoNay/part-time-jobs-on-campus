import { defineStore } from 'pinia'

const ACCESS_KEY = 'ws_access_token'
const REFRESH_KEY = 'ws_refresh_token'
const USER_KEY = 'ws_user'

export const useUserStore = defineStore('user', {
  state: () => ({
    accessToken: localStorage.getItem(ACCESS_KEY) || '',
    refreshToken: localStorage.getItem(REFRESH_KEY) || '',
    userInfo: JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  }),
  getters: {
    isLoggedIn: (s) => !!s.accessToken,
    userType: (s) => s.userInfo?.userType || '',
    nickname: (s) => s.userInfo?.nickname || ''
  },
  actions: {
    setAuth(data) {
      this.accessToken = data.accessToken
      this.refreshToken = data.refreshToken
      this.userInfo = {
        userId: data.userId,
        userType: data.userType,
        nickname: data.nickname,
        permissions: data.permissions || []
      }
      localStorage.setItem(ACCESS_KEY, data.accessToken)
      localStorage.setItem(REFRESH_KEY, data.refreshToken)
      localStorage.setItem(USER_KEY, JSON.stringify(this.userInfo))
    },
    updateNickname(nickname) {
      if (!this.userInfo) return
      this.userInfo.nickname = nickname
      localStorage.setItem(USER_KEY, JSON.stringify(this.userInfo))
    },
    clearAuth() {
      this.accessToken = ''
      this.refreshToken = ''
      this.userInfo = null
      localStorage.removeItem(ACCESS_KEY)
      localStorage.removeItem(REFRESH_KEY)
      localStorage.removeItem(USER_KEY)
    }
  }
})
