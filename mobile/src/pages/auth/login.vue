<template>
  <view class="login-page">
    <view class="deco deco-1"></view>
    <view class="deco deco-2"></view>
    <view class="deco deco-3"></view>

    <view class="login-card">
      <view class="brand">
        <view class="brand-logo">
          <text class="petal p1"></text>
          <text class="petal p2"></text>
          <text class="petal p3"></text>
          <text class="petal p4"></text>
          <text class="petal p5"></text>
        </view>
        <text class="brand-title">高校勤工助学管理系统</text>
        <text class="brand-sub">学生 · 雇佣单位</text>
      </view>

      <!-- 登录 -->
      <block v-if="!isRegister">
        <view class="field">
          <uni-icons type="person" size="18" color="#8B839B" />
          <input v-model="form.username" class="field-input" placeholder="用户名" placeholder-class="ph" />
        </view>
        <view class="field">
          <uni-icons type="locked" size="18" color="#8B839B" />
          <input v-model="form.password" class="field-input" :password="true" placeholder="密码" placeholder-class="ph" />
        </view>
        <button class="btn-grad login-btn" :loading="loading" :disabled="loading" @click="doLogin">登 录</button>
        <view class="switch-row">
          <text class="switch-link" @click="toggleMode">还没有账号？去注册</text>
        </view>
      </block>

      <!-- 注册 -->
      <block v-else>
        <view class="seg">
          <text class="seg-item" :class="{ active: regForm.userType === 'STUDENT' }" @click="regForm.userType = 'STUDENT'">我是学生</text>
          <text class="seg-item" :class="{ active: regForm.userType === 'EMPLOYER' }" @click="regForm.userType = 'EMPLOYER'">我是单位</text>
        </view>
        <view class="field">
          <uni-icons type="person" size="18" color="#8B839B" />
          <input v-model="regForm.username" class="field-input" placeholder="登录名（3-50位）" placeholder-class="ph" />
        </view>
        <view class="field">
          <uni-icons type="personadd" size="18" color="#8B839B" />
          <input v-model="regForm.nickname" class="field-input" placeholder="昵称/单位名称" placeholder-class="ph" />
        </view>
        <view class="field" v-if="regForm.userType === 'STUDENT'">
          <uni-icons type="paperclip" size="18" color="#8B839B" />
          <input v-model="regForm.studentNo" class="field-input" placeholder="学号" placeholder-class="ph" />
        </view>
        <view class="field" v-if="regForm.userType === 'STUDENT'">
          <uni-icons type="compose" size="18" color="#8B839B" />
          <input v-model="regForm.college" class="field-input" placeholder="学院" placeholder-class="ph" />
        </view>
        <view class="field" v-if="regForm.userType === 'STUDENT'">
          <uni-icons type="compose" size="18" color="#8B839B" />
          <input v-model="regForm.major" class="field-input" placeholder="专业" placeholder-class="ph" />
        </view>
        <view class="field" v-if="regForm.userType === 'EMPLOYER'">
          <uni-icons type="shop" size="18" color="#8B839B" />
          <input v-model="regForm.unitType" class="field-input" placeholder="单位类型（如 CAMPUS_INTERNAL / EXTERNAL）" placeholder-class="ph" />
        </view>
        <view class="field" v-if="regForm.userType === 'EMPLOYER'">
          <uni-icons type="person" size="18" color="#8B839B" />
          <input v-model="regForm.contactName" class="field-input" placeholder="联系人姓名" placeholder-class="ph" />
        </view>
        <view class="field">
          <uni-icons type="phone" size="18" color="#8B839B" />
          <input v-model="regForm.phone" class="field-input" type="number" :placeholder="regForm.userType === 'EMPLOYER' ? '联系手机号（必填）' : '手机号（选填）'" placeholder-class="ph" />
        </view>
        <view class="field">
          <uni-icons type="locked" size="18" color="#8B839B" />
          <input v-model="regForm.password" class="field-input" :password="true" placeholder="密码（6-32位）" placeholder-class="ph" />
        </view>
        <view class="field">
          <uni-icons type="locked-filled" size="18" color="#8B839B" />
          <input v-model="regForm.confirm" class="field-input" :password="true" placeholder="确认密码" placeholder-class="ph" />
        </view>
        <button class="btn-grad login-btn" :loading="loading" :disabled="loading" @click="doRegister">注 册</button>
        <view class="switch-row">
          <text class="switch-link" @click="toggleMode">已有账号？去登录</text>
        </view>
      </block>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { http } from '@/utils/request'
import { setTokens, setUserInfo, isLogin, getUserInfo, clearAuth } from '@/utils/auth'

const isRegister = ref(false)
const loading = ref(false)

const form = reactive({ username: '', password: '' })
const regForm = reactive({
  userType: 'STUDENT',
  username: '',
  nickname: '',
  studentNo: '',
  college: '',
  major: '',
  phone: '',
  unitType: '',
  contactName: '',
  password: '',
  confirm: ''
})

onLoad(() => {
  if (isLogin()) {
    const t = (getUserInfo() || {}).userType
    if (t === 'ADMIN' || !t) {
      clearAuth()
    } else {
      redirectByType(t)
    }
  }
})

function toggleMode() {
  isRegister.value = !isRegister.value
}

function redirectByType(userType) {
  const t = userType || (getUserInfo() || {}).userType
  if (t === 'STUDENT') {
    uni.reLaunch({ url: '/pages/index/index' })
  } else if (t === 'EMPLOYER') {
    uni.reLaunch({ url: '/pages/employer/index' })
  } else {
    clearAuth()
    uni.showToast({ title: '管理端请使用电脑访问', icon: 'none' })
  }
}

async function doLogin() {
  if (!form.username || !form.password) {
    return uni.showToast({ title: '请输入用户名和密码', icon: 'none' })
  }
  if (form.username.length < 3 || form.username.length > 50) {
    return uni.showToast({ title: '登录名长度须为 3-50 位', icon: 'none' })
  }
  if (form.password.length < 6 || form.password.length > 32) {
    return uni.showToast({ title: '密码长度须为 6-32 位', icon: 'none' })
  }
  loading.value = true
  try {
    const res = await http.post('/auth/login', { username: form.username, password: form.password })
    const d = res.data
    setTokens(d.accessToken, d.refreshToken)
    setUserInfo({
      userId: d.userId,
      userType: d.userType,
      nickname: d.nickname,
      permissions: d.permissions
    })
    uni.showToast({ title: '登录成功', icon: 'success' })
    setTimeout(() => redirectByType(d.userType), 400)
  } catch (e) {
    /* toast 已由 request 抛出 */
  } finally {
    loading.value = false
  }
}

async function doRegister() {
  const username = (regForm.username || '').trim()
  const nickname = (regForm.nickname || '').trim()
  const phone = (regForm.phone || '').trim()
  if (!username || !regForm.password || !nickname) {
    return uni.showToast({ title: '请填写登录名、昵称/单位名称和密码', icon: 'none' })
  }
  if (username.length < 3 || username.length > 50) {
    return uni.showToast({ title: '登录名长度须为 3-50 位', icon: 'none' })
  }
  if (regForm.password.length < 6 || regForm.password.length > 32) {
    return uni.showToast({ title: '密码长度须为 6-32 位', icon: 'none' })
  }
  if (regForm.password !== regForm.confirm) {
    return uni.showToast({ title: '两次密码不一致', icon: 'none' })
  }
  if (regForm.userType === 'EMPLOYER') {
    if (!phone) return uni.showToast({ title: '请填写联系手机号', icon: 'none' })
    if (!(regForm.unitType || '').trim()) return uni.showToast({ title: '请填写单位类型', icon: 'none' })
    if (!(regForm.contactName || '').trim()) return uni.showToast({ title: '请填写联系人姓名', icon: 'none' })
  }
  if (phone && !/^1[3-9]\d{9}$/.test(phone)) {
    return uni.showToast({ title: '手机号格式不正确', icon: 'none' })
  }
  if (regForm.userType === 'STUDENT' && !(regForm.studentNo || '').trim()) {
    return uni.showToast({ title: '请填写学号', icon: 'none' })
  }
  loading.value = true
  try {
    // 字段与后端 RegisterRequest 对齐：学生用 name，单位用 unitName
    const payload = {
      userType: regForm.userType,
      username,
      password: regForm.password,
      nickname,
      phone: phone || null
    }
    if (regForm.userType === 'STUDENT') {
      payload.name = nickname
      payload.studentNo = (regForm.studentNo || '').trim()
      payload.college = (regForm.college || '').trim()
      payload.major = (regForm.major || '').trim()
    } else {
      payload.unitName = nickname
      payload.unitType = (regForm.unitType || '').trim()
      payload.contactName = (regForm.contactName || '').trim()
      payload.contactPhone = phone
    }
    await http.post('/auth/register', payload)
    uni.showToast({ title: '注册成功，请登录', icon: 'success' })
    form.username = username
    form.password = ''
    isRegister.value = false
  } catch (e) {
    /* toast 已抛出 */
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60rpx 40rpx;
  background:
    radial-gradient(rgba(255, 255, 255, 0.24) 3rpx, transparent 3rpx) 0 0 / 52rpx 52rpx,
    linear-gradient(135deg, #C9B4EA 0%, #B79FDF 48%, #D9C9EF 100%);
}

.deco {
  position: absolute;
  border-radius: 30% 70% 55% 45% / 45% 45% 55% 55%;
}
.deco-1 {
  width: 640rpx; height: 640rpx; left: -180rpx; top: -220rpx;
  background: rgba(255, 255, 255, 0.18);
  transform: rotate(24deg);
}
.deco-2 {
  width: 480rpx; height: 480rpx; right: -120rpx; bottom: -160rpx;
  background: rgba(231, 199, 131, 0.28);
  transform: rotate(-18deg);
}
.deco-3 {
  width: 220rpx; height: 220rpx; right: 12%; top: 10%;
  background: rgba(255, 255, 255, 0.20);
  transform: rotate(40deg);
}

.login-card {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 640rpx;
  padding: 64rpx 56rpx 40rpx;
  background: rgba(255, 255, 255, 0.97);
  border-radius: 36rpx;
  box-shadow: 0 20rpx 80rpx rgba(123, 99, 184, 0.28);
}

.brand {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 44rpx;
}

.brand-logo {
  position: relative;
  width: 104rpx;
  height: 104rpx;
  margin-bottom: 20rpx;
}

.petal {
  position: absolute;
  width: 48rpx;
  height: 48rpx;
  border-radius: 50% 50% 50% 0;
  background: linear-gradient(135deg, #C3ADE8, #AE96DC);
  transform-origin: 100% 100%;
  box-shadow: 0 6rpx 16rpx rgba(174, 150, 220, 0.35);
}
.p1 { top: 2rpx; left: 2rpx; transform: rotate(0deg); }
.p2 { top: 2rpx; left: 28rpx; transform: rotate(72deg); }
.p3 { top: 28rpx; left: 2rpx; transform: rotate(288deg); }
.p4 { top: 28rpx; left: 28rpx; transform: rotate(216deg); }
.p5 { top: 16rpx; left: 16rpx; width: 56rpx; height: 56rpx; border-radius: 50%; background: $cream; box-shadow: none; }

.brand-title {
  font-size: 40rpx;
  font-weight: 700;
  color: $ink;
  letter-spacing: 2rpx;
}

.brand-sub {
  margin-top: 8rpx;
  font-size: 24rpx;
  color: $ink-2;
}

.field {
  display: flex;
  align-items: center;
  gap: 16rpx;
  height: 92rpx;
  padding: 0 28rpx;
  margin-bottom: 28rpx;
  background: $primary-soft-2;
  border: 1rpx solid rgba(174, 150, 220, 0.18);
  border-radius: $radius-round;
}

.field-input {
  flex: 1;
  height: 90rpx;
  font-size: 28rpx;
  color: $ink;
}

.ph {
  color: $info;
}

.login-btn {
  width: 100%;
  height: 92rpx;
  line-height: 92rpx;
  margin-top: 8rpx;
  font-size: 32rpx;
  letter-spacing: 8rpx;
}

.switch-row {
  margin-top: 28rpx;
  text-align: center;
}

.switch-link {
  font-size: 26rpx;
  color: $primary-deep;
}

.seg {
  display: flex;
  gap: 20rpx;
  margin-bottom: 28rpx;
}

.seg-item {
  flex: 1;
  text-align: center;
  padding: 16rpx 0;
  font-size: 26rpx;
  color: $info;
  background: $primary-soft-2;
  border-radius: $radius-round;
  border: 1rpx solid transparent;
}

.seg-item.active {
  color: $primary-deep;
  font-weight: 600;
  background: $primary-soft;
  border-color: rgba(174, 150, 220, 0.4);
}

</style>
