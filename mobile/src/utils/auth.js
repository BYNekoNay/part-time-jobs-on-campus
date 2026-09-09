const KEYS = {
  access: 'ws_access_token',
  refresh: 'ws_refresh_token',
  user: 'ws_user_info'
}

export function getAccessToken() {
  return uni.getStorageSync(KEYS.access) || ''
}

export function getRefreshToken() {
  return uni.getStorageSync(KEYS.refresh) || ''
}

export function setTokens(accessToken, refreshToken) {
  if (accessToken) uni.setStorageSync(KEYS.access, accessToken)
  if (refreshToken) uni.setStorageSync(KEYS.refresh, refreshToken)
}

export function getUserInfo() {
  return uni.getStorageSync(KEYS.user) || null
}

export function setUserInfo(info) {
  uni.setStorageSync(KEYS.user, info)
}

export function clearAuth() {
  uni.removeStorageSync(KEYS.access)
  uni.removeStorageSync(KEYS.refresh)
  uni.removeStorageSync(KEYS.user)
}

export function isLogin() {
  return !!getAccessToken()
}
