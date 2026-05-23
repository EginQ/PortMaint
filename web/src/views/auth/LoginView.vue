<template>
  <div class="login-page">
    <div class="panel">
      <h1>PortMaint 管理端</h1>
      <p>设备维保审核与统计平台</p>

      <form @submit.prevent="submitLogin" class="form">
        <label>
          用户名
          <input v-model.trim="form.username" type="text" placeholder="请输入用户名" autocomplete="username" />
        </label>

        <label>
          密码
          <input v-model.trim="form.password" type="password" placeholder="请输入密码" autocomplete="current-password" />
        </label>

        <button type="submit" :disabled="loading">{{ loading ? '登录中...' : '登录' }}</button>
      </form>

      <p class="hint">测试账号：auditor / 123456</p>
      <p v-if="error" class="error">{{ error }}</p>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '@/api'
import { setToken, setUser } from '@/utils/auth'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const error = ref('')

const form = reactive({
  username: '',
  password: ''
})

async function submitLogin() {
  error.value = ''

  if (!form.username || !form.password) {
    error.value = '请输入用户名和密码'
    return
  }

  loading.value = true

  try {
    const data = await authApi.login({
      username: form.username,
      password: form.password
    })

    if (!data.accessToken) {
      throw new Error('登录响应缺少 accessToken')
    }

    setToken(data.accessToken)
    const profile = await authApi.profile()
    setUser(profile || data.user || {
      username: form.username,
      realName: form.username,
      roleName: '审核人员'
    })
  } catch (e) {
    error.value = e.message || '登录失败'
    loading.value = false
    return
  }

  loading.value = false
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
  router.replace(redirect || '/')
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background: linear-gradient(135deg, #10233d 0%, #23446d 60%, #3b6d9c 100%);
}

.panel {
  width: 100%;
  max-width: 420px;
  background: #ffffff;
  border-radius: 12px;
  padding: 28px;
  box-shadow: 0 24px 50px rgba(8, 23, 41, 0.26);
}

.panel h1 {
  margin: 0;
  color: #1a2a3d;
  font-size: 24px;
}

.panel p {
  margin: 8px 0 0;
  color: #607083;
  font-size: 13px;
}

.form {
  margin-top: 18px;
  display: grid;
  gap: 12px;
}

label {
  display: grid;
  gap: 6px;
  color: #2a3a4a;
  font-size: 13px;
}

input {
  border: 1px solid #ccd7e5;
  border-radius: 8px;
  padding: 10px 12px;
  font-size: 14px;
}

button {
  margin-top: 6px;
  border: none;
  border-radius: 8px;
  background: #1f4fa6;
  color: #ffffff;
  font-size: 14px;
  padding: 10px;
  cursor: pointer;
}

button:disabled {
  opacity: 0.75;
  cursor: not-allowed;
}

.hint {
  margin-top: 14px;
  font-size: 12px;
  color: #6f7f90;
}

.error {
  margin-top: 8px;
  color: #c73535;
}
</style>
