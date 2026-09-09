<template>
  <div class="login-page">
    <div class="deco deco-1"></div>
    <div class="deco deco-2"></div>
    <div class="deco deco-3"></div>

    <div class="login-card">
      <div class="brand">
        <div class="brand-logo">
          <span class="petal p1"></span><span class="petal p2"></span><span class="petal p3"></span><span class="petal p4"></span><span class="petal p5"></span>
        </div>
        <h2>高校勤工助学管理系统</h2>
        <p>学生 · 雇佣单位 · 学校管理员</p>
      </div>

      <el-tabs v-model="activeTab" stretch>
        <el-tab-pane label="登录" name="login">
          <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" size="large" @keyup.enter="handleLogin">
            <el-form-item prop="username">
              <el-input v-model="loginForm.username" placeholder="学号 / 单位账号 / 管理员账号" clearable>
                <template #prefix><el-icon><User /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="loginForm.password" type="password" placeholder="密码" show-password>
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-button type="primary" size="large" class="submit" :loading="loading" @click="handleLogin">
              登 录
            </el-button>
          </el-form>
          <div class="footer-links">
            <el-link type="primary" @click="openRegister">学生/单位注册</el-link>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="registerVisible" title="注册账号" width="480px" destroy-on-close>
      <el-form ref="regFormRef" :model="regForm" :rules="regRules" label-width="90px">
        <el-radio-group v-model="regForm.userType" class="reg-type">
          <el-radio-button value="STUDENT">我是学生</el-radio-button>
          <el-radio-button value="EMPLOYER">我是雇佣单位</el-radio-button>
        </el-radio-group>

        <el-form-item label="登录名" prop="username">
          <el-input v-model="regForm.username" placeholder="学号或单位登录账号" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="regForm.password" type="password" show-password placeholder="6-32 位" />
        </el-form-item>
        <el-form-item label="姓名/昵称" prop="nickname">
          <el-input v-model="regForm.nickname" />
        </el-form-item>

        <template v-if="regForm.userType === 'STUDENT'">
          <el-form-item label="学号" prop="studentNo">
            <el-input v-model="regForm.studentNo" />
          </el-form-item>
          <el-form-item label="姓名" prop="name">
            <el-input v-model="regForm.name" />
          </el-form-item>
          <el-form-item label="学院" prop="college">
            <el-input v-model="regForm.college" />
          </el-form-item>
          <el-form-item label="专业" prop="major">
            <el-input v-model="regForm.major" />
          </el-form-item>
        </template>

        <template v-else>
          <el-form-item label="单位名称" prop="unitName">
            <el-input v-model="regForm.unitName" />
          </el-form-item>
          <el-form-item label="单位类型" prop="unitType">
            <el-radio-group v-model="regForm.unitType">
              <el-radio value="CAMPUS_INTERNAL">校内</el-radio>
              <el-radio value="EXTERNAL">校外</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="负责人" prop="contactName">
            <el-input v-model="regForm.contactName" />
          </el-form-item>
          <el-form-item label="联系方式" prop="contactPhone">
            <el-input v-model="regForm.contactPhone" />
          </el-form-item>
          <el-form-item label="企业类型" prop="category">
            <el-input v-model="regForm.category" placeholder="校内部门名 / 企业类型" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="registerVisible = false">取消</el-button>
        <el-button type="primary" :loading="regLoading" @click="handleRegister">注册</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { login as loginApi, register as registerApi } from '@/api/auth'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('login')
const loading = ref(false)
const registerVisible = ref(false)
const regLoading = ref(false)

const loginForm = reactive({ username: '', password: '' })
const loginRules = {
  username: [{ required: true, message: '请输入登录名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const regForm = reactive({
  userType: 'STUDENT',
  username: '',
  password: '',
  nickname: '',
  studentNo: '',
  name: '',
  college: '',
  major: '',
  unitName: '',
  unitType: 'CAMPUS_INTERNAL',
  category: '',
  contactName: '',
  contactPhone: ''
})
const regRules = {
  username: [{ required: true, message: '请输入登录名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入姓名/昵称', trigger: 'blur' }]
}

const handleLogin = async () => {
  loading.value = true
  try {
    const res = await loginApi(loginForm)
    userStore.setAuth(res.data)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/dashboard')
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}

const openRegister = () => {
  registerVisible.value = true
}

const handleRegister = async () => {
  regLoading.value = true
  try {
    await registerApi(regForm)
    ElMessage.success('注册成功，请登录')
    registerVisible.value = false
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    regLoading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100%;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(rgba(255, 255, 255, 0.22) 3px, transparent 3px) 0 0 / 26px 26px,
    linear-gradient(135deg, #C9B4EA 0%, #B79FDF 48%, #D9C9EF 100%);
}

.deco {
  position: absolute;
  border-radius: 30% 70% 55% 45% / 45% 45% 55% 55%;
}
.deco-1 {
  width: 320px; height: 320px; left: -90px; top: -110px;
  background: rgba(255, 255, 255, 0.18);
  transform: rotate(24deg);
}
.deco-2 {
  width: 240px; height: 240px; right: -60px; bottom: -80px;
  background: rgba(231, 199, 131, 0.28);
  transform: rotate(-18deg);
}
.deco-3 {
  width: 110px; height: 110px; right: 14%; top: 12%;
  background: rgba(255, 255, 255, 0.2);
  transform: rotate(40deg);
}

.login-card {
  position: relative;
  z-index: 2;
  width: 440px;
  padding: 44px 40px 30px;
  background: rgba(255, 255, 255, 0.97);
  border-radius: 18px;
  box-shadow: 0 20px 60px rgba(123, 99, 184, 0.28);
}

.brand {
  text-align: center;
  margin-bottom: 22px;
}
.brand-logo {
  position: relative;
  width: 52px;
  height: 52px;
  margin: 0 auto 14px;
}
.petal {
  position: absolute;
  width: 24px;
  height: 24px;
  border-radius: 50% 50% 50% 0;
  background: linear-gradient(135deg, #C3ADE8, #AE96DC);
  transform-origin: 100% 100%;
  box-shadow: 0 4px 10px rgba(174, 150, 220, 0.35);
}
.p1 { top: 1px; left: 1px; transform: rotate(0deg); }
.p2 { top: 1px; left: 14px; transform: rotate(72deg); }
.p3 { top: 14px; left: 1px; transform: rotate(288deg); }
.p4 { top: 14px; left: 14px; transform: rotate(216deg); }
.p5 { top: 8px; left: 8px; width: 28px; height: 28px; border-radius: 50%; background: var(--cream, #E7C783); box-shadow: none; }

.brand h2 {
  font-size: 22px;
  font-weight: 700;
  color: #4A3F5C;
  letter-spacing: 2px;
}
.brand p {
  margin-top: 8px;
  color: #8B839B;
  font-size: 13px;
  letter-spacing: 1px;
}

.submit {
  width: 100%;
  margin-top: 8px;
  height: 44px;
  font-size: 15px;
  letter-spacing: 4px;
}

.footer-links {
  margin-top: 16px;
  text-align: center;
}

.reg-type {
  display: block;
  text-align: center;
  margin-bottom: 18px;
}
</style>
