<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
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
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1d2b3a 0%, #2f5d8a 100%);
}

.login-card {
  width: 420px;
  padding: 40px 36px 28px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.25);
}

.brand {
  text-align: center;
  margin-bottom: 24px;
}

.brand h2 {
  font-size: 22px;
  color: #1d2b3a;
}

.brand p {
  margin-top: 8px;
  color: #909399;
  font-size: 13px;
}

.submit {
  width: 100%;
  margin-top: 8px;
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
