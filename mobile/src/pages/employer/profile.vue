<template>
  <view class="page">
    <!-- 用户信息 -->
    <view class="user-card">
      <view class="user-avatar bubble">
        <text class="avatar-text">{{ avatarText }}</text>
      </view>
      <view class="user-info">
        <view class="user-name-row">
          <text class="user-name">{{ profile.nickname || '未设置名称' }}</text>
          <text class="user-role">雇佣单位</text>
        </view>
        <text class="user-account">@{{ profile.username }}</text>
        <text v-if="profile.phone" class="user-phone">{{ profile.phone }}</text>
      </view>
      <uni-icons type="right" :size="18" color="#B9B0C9" />
    </view>

    <!-- 单位档案 -->
    <view v-if="profile.profile" class="card profile-card">
      <view v-for="(val, key) in profileFields" :key="key" class="profile-row">
        <text class="profile-label">{{ key }}</text>
        <text class="profile-value">{{ val }}</text>
      </view>
      <view v-if="profile.profile.status === 'REJECTED'" class="resubmit-box">
        <text v-if="profile.profile.rejectReason" class="reject-text">驳回原因：{{ profile.profile.rejectReason }}</text>
        <view class="submit-btn" @click="openResubmit">
          <text class="submit-btn-text">修改资料并重新提交审核</text>
        </view>
      </view>
    </view>

    <!-- 功能菜单 -->
    <view class="card menu-card">
      <view class="menu-item" @click="go('/pages/employer/applications')">
        <view class="menu-icon bubble"><uni-icons type="compose" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">报名审核</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="go('/pages/employer/workhours')">
        <view class="menu-icon bubble"><uni-icons type="calendar" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">工时确认与请假审核</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="go('/pages/employer/salary')">
        <view class="menu-icon bubble"><uni-icons type="wallet" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">工资结算</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="go('/pages/employments/list')">
        <view class="menu-icon bubble"><uni-icons type="briefcase" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">雇佣管理</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="go('/pages/reputation/index')">
        <view class="menu-icon bubble"><uni-icons type="star-filled" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">信誉与评价</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="go('/pages/dispute/list')">
        <view class="menu-icon bubble"><uni-icons type="flag" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">劳动纠纷</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="go('/pages/message/index')">
        <view class="menu-icon bubble"><uni-icons type="chatbubble" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">消息中心</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="openPwd">
        <view class="menu-icon bubble"><uni-icons type="locked" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">修改密码</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
    </view>

    <view class="logout-btn" @click="doLogout">
      <text class="logout-text">退出登录</text>
    </view>

    <!-- 单位资料重提弹层 -->
    <view v-if="resubmitVisible" class="mask" @click="resubmitVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">重新提交审核</text>
          <text class="sheet-close" @click="resubmitVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="field">
            <text class="field-label">单位类型（必填）</text>
            <input v-model="resubmitForm.unitType" class="field-input" placeholder="如：企业、个体工商户、事业单位" />
          </view>
          <view class="field">
            <text class="field-label">经营分类</text>
            <input v-model="resubmitForm.category" class="field-input" placeholder="如：餐饮、教育培训" />
          </view>
          <view class="field">
            <text class="field-label">联系人（必填）</text>
            <input v-model="resubmitForm.contactName" class="field-input" placeholder="请输入联系人姓名" />
          </view>
          <view class="field">
            <text class="field-label">联系电话（必填）</text>
            <input v-model="resubmitForm.contactPhone" class="field-input" placeholder="请输入联系电话" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="submitResubmit">
            <text class="submit-btn-text">{{ submitting ? '提交中...' : '重新提交审核' }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 修改密码弹层 -->
    <view v-if="pwdVisible" class="mask" @click="pwdVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">修改密码</text>
          <text class="sheet-close" @click="pwdVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="field">
            <text class="field-label">原密码</text>
            <input v-model="pwdForm.oldPassword" class="field-input" password placeholder="请输入原密码" />
          </view>
          <view class="field">
            <text class="field-label">新密码</text>
            <input v-model="pwdForm.newPassword" class="field-input" password placeholder="6-32 位新密码" />
          </view>
          <view class="field">
            <text class="field-label">确认新密码</text>
            <input v-model="pwdForm.confirm" class="field-input" password placeholder="再次输入新密码" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="submitPwd">
            <text class="submit-btn-text">{{ submitting ? '提交中...' : '确认修改' }}</text>
          </view>
        </view>
      </view>
    </view>

    <TabBar current="profile" type="employer" />
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import TabBar from '@/components/TabBar.vue'
import { getProfile, changePassword, logout, resubmitEmployer } from '@/api/auth'
import { getUserInfo, clearAuth } from '@/utils/auth'
import { guardPage } from '@/utils/guard'

const profile = ref({})
const pwdVisible = ref(false)
const submitting = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const resubmitVisible = ref(false)
const resubmitForm = reactive({ unitType: '', category: '', contactName: '', contactPhone: '' })
const statusMap = { PENDING_REVIEW: '待审核', APPROVED: '已通过', REJECTED: '已驳回', BLACKLISTED: '已拉黑' }

const avatarText = computed(() => {
  const n = profile.value.nickname || profile.value.username || '?'
  return n.slice(0, 1)
})

const profileFields = computed(() => {
  const p = profile.value.profile
  if (!p) return {}
  return {
    单位名称: p.unitName || '-',
    单位类型: p.unitType || '-',
    经营分类: p.category || '-',
    联系人: p.contactName || '-',
    联系电话: p.contactPhone || '-',
    审核状态: statusMap[p.status] || p.status || '-',
    信用等级: p.reputationLevel || '-'
  }
})

function openResubmit() {
  const p = profile.value.profile || {}
  resubmitForm.unitType = p.unitType || ''
  resubmitForm.category = p.category || ''
  resubmitForm.contactName = p.contactName || ''
  resubmitForm.contactPhone = p.contactPhone || ''
  resubmitVisible.value = true
}

async function submitResubmit() {
  if (!resubmitForm.unitType.trim() || !resubmitForm.contactName.trim() || !resubmitForm.contactPhone.trim()) {
    return uni.showToast({ title: '请填写单位类型、联系人和联系电话', icon: 'none' })
  }
  submitting.value = true
  try {
    await resubmitEmployer({
      unitType: resubmitForm.unitType.trim(),
      category: resubmitForm.category.trim(),
      contactName: resubmitForm.contactName.trim(),
      contactPhone: resubmitForm.contactPhone.trim()
    })
    uni.showToast({ title: '已重新提交，等待审核', icon: 'success' })
    resubmitVisible.value = false
    loadProfile()
  } catch (e) { /* toast 已抛 */ } finally {
    submitting.value = false
  }
}

async function loadProfile() {
  try {
    const res = await getProfile()
    profile.value = res.data || {}
  } catch (e) { /* toast 已抛 */ }
}

function go(url) {
  uni.navigateTo({ url })
}

function openPwd() {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirm = ''
  pwdVisible.value = true
}

async function submitPwd() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) {
    return uni.showToast({ title: '请填写完整', icon: 'none' })
  }
  if (pwdForm.newPassword.length < 6) {
    return uni.showToast({ title: '新密码至少 6 位', icon: 'none' })
  }
  if (pwdForm.newPassword !== pwdForm.confirm) {
    return uni.showToast({ title: '两次密码不一致', icon: 'none' })
  }
  submitting.value = true
  try {
    await changePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    uni.showToast({ title: '修改成功，请重新登录', icon: 'success' })
    setTimeout(() => {
      pwdVisible.value = false
      doLogout(false)
    }, 800)
  } catch (e) { /* toast 已抛 */ } finally {
    submitting.value = false
  }
}

async function doLogout(callApi = true) {
  try {
    if (callApi) await logout()
  } catch (e) { /* 忽略登出接口异常 */ }
  clearAuth()
  uni.reLaunch({ url: '/pages/auth/login' })
}

onShow(() => {
  if (!guardPage('/pages/employer/profile')) return
  getProfile()
    .then((res) => {
      profile.value = res.data || {}
      const u = getUserInfo()
      if (u) {
        u.nickname = profile.value.nickname
        uni.setStorageSync('ws_m_user_info', u)
      }
    })
    .catch(() => { /* toast 已抛 */ })
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 160rpx;
}

.user-card {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: 36rpx 32rpx;
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%);
  border-radius: 28rpx;
  box-shadow: 0 12rpx 40rpx rgba(174, 150, 220, 0.35);
}
.user-avatar {
  width: 108rpx;
  height: 108rpx;
  background: rgba(255, 255, 255, 0.92);
  flex-shrink: 0;
}
.avatar-text { font-size: 44rpx; font-weight: 700; color: $primary-deep; }
.user-info { flex: 1; }
.user-name-row {
  display: flex;
  align-items: center;
  gap: 14rpx;
}
.user-name { font-size: 34rpx; font-weight: 700; color: #fff; }
.user-role {
  font-size: 20rpx;
  color: $primary-deep;
  background: rgba(255, 255, 255, 0.92);
  padding: 4rpx 14rpx;
  border-radius: $radius-round;
}
.user-account { display: block; margin-top: 8rpx; font-size: 24rpx; color: rgba(255, 255, 255, 0.85); }
.user-phone { display: block; margin-top: 4rpx; font-size: 22rpx; color: rgba(255, 255, 255, 0.75); }

.profile-card {
  margin-top: 20rpx;
  padding: 24rpx 28rpx;
}
.profile-row {
  display: flex;
  align-items: center;
  padding: 14rpx 0;
  border-bottom: 1rpx solid rgba(174, 150, 220, 0.1);
}
.profile-row:last-child { border-bottom: none; }
.profile-label { width: 160rpx; font-size: 24rpx; color: $info; }
.profile-value { flex: 1; font-size: 26rpx; color: $ink; }

.menu-card {
  margin-top: 20rpx;
  padding: 8rpx 28rpx;
}
.menu-item {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 24rpx 0;
  border-bottom: 1rpx solid rgba(174, 150, 220, 0.1);
}
.menu-item:last-child { border-bottom: none; }
.menu-icon {
  width: 68rpx;
  height: 68rpx;
  background: $primary-soft;
  flex-shrink: 0;
}
.menu-text { flex: 1; font-size: 28rpx; color: $ink; }

.logout-btn {
  margin-top: 32rpx;
  height: 92rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: $card-bg;
  border-radius: $radius-round;
  box-shadow: $shadow-sm;
}
.logout-text { font-size: 28rpx; color: $danger; }

.mask {
  position: fixed;
  inset: 0;
  z-index: 200;
  background: rgba(74, 63, 92, 0.45);
  display: flex;
  align-items: flex-end;
}
.sheet {
  width: 100%;
  background: $bg-page;
  border-radius: 32rpx 32rpx 0 0;
  padding: 32rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
  max-height: 82vh;
  overflow-y: auto;
}
.sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28rpx;
}
.sheet-title { font-size: 32rpx; font-weight: 700; color: $ink; }
.sheet-close { padding: 8rpx; }
.sheet-body { display: flex; flex-direction: column; gap: 24rpx; }
.field { display: flex; flex-direction: column; gap: 12rpx; }
.field-label { font-size: 26rpx; color: $ink-2; font-weight: 500; }
.field-input {
  background: $card-bg;
  border: 1rpx solid rgba(174, 150, 220, 0.15);
  border-radius: $radius-base;
  padding: 20rpx 24rpx;
  font-size: 26rpx;
  color: $ink;
}
.sheet-foot { margin-top: 32rpx; }
.submit-btn {
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%);
  border-radius: $radius-round;
  box-shadow: 0 6rpx 24rpx rgba(174, 150, 220, 0.35);
}
.submit-btn.disabled { opacity: 0.6; }
.submit-btn-text { font-size: 30rpx; color: #fff; letter-spacing: 4rpx; }
.resubmit-box { margin-top: 24rpx; display: flex; flex-direction: column; gap: 16rpx; }
.reject-text { color: $danger; font-size: 24rpx; }
</style>

