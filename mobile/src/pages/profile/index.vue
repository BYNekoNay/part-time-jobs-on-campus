<template>
  <view class="page">
    <!-- 用户信息（点击编辑资料） -->
    <view class="user-card" @click="openEdit">
      <view class="user-avatar bubble">
        <text class="avatar-text">{{ avatarText }}</text>
      </view>
      <view class="user-info">
        <view class="user-name-row">
          <text class="user-name">{{ profile.nickname || '未设置昵称' }}</text>
          <text class="user-role">{{ roleText }}</text>
        </view>
        <text class="user-account">@{{ profile.username }}</text>
        <text v-if="profile.phone" class="user-phone">{{ profile.phone }}</text>
      </view>
      <uni-icons type="compose" :size="20" color="#FFFFFF" />
    </view>

    <!-- 个人档案 -->
    <view v-if="profile.profile" class="card profile-card">
      <view
        v-for="(val, key) in profileFields"
        :key="key"
        class="profile-row"
      >
        <text class="profile-label">{{ key }}</text>
        <text class="profile-value">{{ val }}</text>
      </view>
    </view>

    <!-- 功能菜单 -->
    <view class="card menu-card">
      <view class="menu-item" @click="go('/pages/attendance/check')">
        <view class="menu-icon bubble"><uni-icons type="calendar" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">考勤打卡</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="go('/pages/leave/list')">
        <view class="menu-icon bubble"><uni-icons type="paperplane" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">请假申请</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="go('/pages/workhours/query')">
        <view class="menu-icon bubble"><uni-icons type="clock" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">我的工时</text>
        <uni-icons type="right" :size="16" color="#C9C0D8" />
      </view>
      <view class="menu-item" @click="go('/pages/salary/list')">
        <view class="menu-icon bubble"><uni-icons type="wallet" :size="20" color="#7B63B8" /></view>
        <text class="menu-text">我的工资</text>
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

    <!-- 编辑资料弹层 -->
    <view v-if="editVisible" class="mask" @click="editVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">编辑资料</text>
          <text class="sheet-close" @click="editVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="field">
            <text class="field-label">昵称</text>
            <input v-model="editForm.nickname" class="field-input" placeholder="请输入昵称" maxlength="30" />
          </view>
          <view class="field">
            <text class="field-label">手机号</text>
            <input v-model="editForm.phone" class="field-input" type="number" placeholder="11 位手机号" maxlength="11" />
          </view>
          <view class="field">
            <text class="field-label">邮箱</text>
            <input v-model="editForm.email" class="field-input" placeholder="选填" maxlength="60" />
          </view>
          <block v-if="profile.userType === 'STUDENT'">
            <view class="field">
              <text class="field-label">姓名</text>
              <input v-model="editForm.name" class="field-input" maxlength="30" />
            </view>
            <view class="field">
              <text class="field-label">学院</text>
              <input v-model="editForm.college" class="field-input" maxlength="50" />
            </view>
            <view class="field">
              <text class="field-label">专业</text>
              <input v-model="editForm.major" class="field-input" maxlength="50" />
            </view>
            <view class="field">
              <text class="field-label">空闲时间</text>
              <input v-model="editForm.freeTime" class="field-input" placeholder="如：周一至周五 18:00-21:00" maxlength="100" />
            </view>
            <view class="field">
              <text class="field-label">兴趣爱好</text>
              <input v-model="editForm.hobbies" class="field-input" placeholder="多个用逗号分隔" maxlength="100" />
            </view>
          </block>
          <block v-else-if="profile.userType === 'EMPLOYER'">
            <view v-if="profile.profile && profile.profile.status !== 'APPROVED'" class="edit-tip">
              <text class="edit-tip-text">单位尚未审核通过，联系人信息请到「单位档案」页修改重提</text>
            </view>
            <block v-else>
              <view class="field">
                <text class="field-label">联系人</text>
                <input v-model="editForm.contactName" class="field-input" maxlength="30" />
              </view>
              <view class="field">
                <text class="field-label">联系电话</text>
                <input v-model="editForm.contactPhone" class="field-input" maxlength="20" />
              </view>
            </block>
          </block>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: editSubmitting }" @click="submitEdit">
            <text class="submit-btn-text">{{ editSubmitting ? '保存中...' : '保存资料' }}</text>
          </view>
        </view>
      </view>
    </view>

    <TabBar current="profile" />
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import TabBar from '@/components/TabBar.vue'
import { getProfile, changePassword, logout, updateProfile } from '@/api/auth'
import { getUserInfo, clearAuth } from '@/utils/auth'
import { guardPage } from '@/utils/guard'

const profile = ref({})
const pwdVisible = ref(false)
const submitting = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const editVisible = ref(false)
const editSubmitting = ref(false)
const editForm = reactive({
  nickname: '', phone: '', email: '',
  name: '', college: '', major: '', freeTime: '', hobbies: '',
  contactName: '', contactPhone: ''
})

function openEdit() {
  const u = profile.value || {}
  const p = u.profile || {}
  editForm.nickname = u.nickname || ''
  editForm.phone = u.phone || ''
  editForm.email = u.email || ''
  editForm.name = p.name || ''
  editForm.college = p.college || ''
  editForm.major = p.major || ''
  editForm.freeTime = p.freeTime || ''
  editForm.hobbies = p.hobbies || ''
  editForm.contactName = p.contactName || ''
  editForm.contactPhone = p.contactPhone || ''
  editVisible.value = true
}

async function submitEdit() {
  if (editForm.phone && !/^1\d{10}$/.test(editForm.phone)) {
    return uni.showToast({ title: '手机号须为 11 位数字', icon: 'none' })
  }
  editSubmitting.value = true
  try {
    const payload = { nickname: editForm.nickname, phone: editForm.phone, email: editForm.email }
    if (profile.value.userType === 'STUDENT') {
      Object.assign(payload, {
        name: editForm.name, college: editForm.college, major: editForm.major,
        freeTime: editForm.freeTime, hobbies: editForm.hobbies
      })
    } else if (profile.value.userType === 'EMPLOYER' && profile.value.profile?.status === 'APPROVED') {
      Object.assign(payload, { contactName: editForm.contactName, contactPhone: editForm.contactPhone })
    }
    await updateProfile(payload)
    uni.showToast({ title: '资料已更新', icon: 'success' })
    editVisible.value = false
    const res = await getProfile()
    profile.value = res.data || {}
    const u = getUserInfo()
    if (u) {
      u.nickname = profile.value.nickname
      uni.setStorageSync('ws_m_user_info', u)
    }
  } catch (e) { /* toast 已抛 */ } finally {
    editSubmitting.value = false
  }
}

const roleText = computed(() => {
  const t = profile.value.userType
  if (t === 'STUDENT') return '学生'
  if (t === 'EMPLOYER') return '雇佣单位'
  if (t === 'ADMIN') return '管理员'
  return '-'
})

const avatarText = computed(() => {
  const n = profile.value.nickname || profile.value.username || '?'
  return n.slice(0, 1)
})

const profileFields = computed(() => {
  const p = profile.value.profile
  if (!p) return {}
  if (profile.value.userType === 'STUDENT') {
    return {
      姓名: p.name || '-',
      学号: p.studentNo || '-',
      学院: p.college || '-',
      专业: p.major || '-',
      性别: p.gender || '-',
      信誉分: p.reputationScore != null ? p.reputationScore : '-'
    }
  }
  const statusMap = { PENDING_REVIEW: '待审核', APPROVED: '已通过', REJECTED: '已驳回', BLACKLISTED: '已拉黑' }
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
  if (!guardPage('/pages/profile/index')) return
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

.edit-tip { padding: 16rpx 20rpx; background: #FDF3DD; border-radius: $radius-base; }
.edit-tip-text { font-size: 24rpx; color: $cream-deep; line-height: 1.6; }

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
</style>

