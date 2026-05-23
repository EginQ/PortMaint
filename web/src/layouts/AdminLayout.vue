<template>
  <div class="admin-shell">
    <aside class="sidebar">
      <div class="brand">
        <h1>PortMaint</h1>
        <span>审核管理端</span>
      </div>
      <nav>
        <section v-for="group in menuGroups" :key="group.title" class="menu-group">
          <h2>{{ group.title }}</h2>
          <RouterLink
            v-for="item in group.items"
            :key="item.to"
            :to="item.to"
            class="menu-item"
            active-class="is-active"
          >
            {{ item.label }}
          </RouterLink>
        </section>
      </nav>
    </aside>

    <div class="main">
      <header class="topbar">
        <div>
          <strong>港口设备维保管理系统</strong>
          <p>当前用户：{{ userName }} | 角色：{{ roleName }}</p>
        </div>
        <div class="topbar-right">
          <span class="date">{{ today }}</span>
          <button type="button" class="logout" @click="handleLogout">退出登录</button>
        </div>
      </header>

      <main class="content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { authApi } from '@/api'
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { menuGroups } from '@/config/menu'
import { getUser, logout } from '@/utils/auth'

const router = useRouter()

const today = computed(() => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
})

const user = computed(() => getUser())
const userName = computed(() => user.value?.realName || user.value?.username || '未登录')
const roleName = computed(() => user.value?.roleName || '审核人员')

async function handleLogout() {
  try {
    await authApi.logout()
  } catch (e) {
    console.warn('logout request failed', e)
  }
  logout()
  router.replace('/login')
}
</script>

<style scoped>
.admin-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: clamp(220px, 24vw, 280px) minmax(0, 1fr);
  background: radial-gradient(circle at top left, #edf3ff 0%, #f4f7fc 35%, #f6f8fb 100%);
  height: 100vh;
  overflow: hidden;
}

.sidebar {
  background: #10233d;
  color: #d3deea;
  padding: 20px 14px;
  border-right: 1px solid #1d3556;
  min-width: 0;
  height: 100vh;
  overflow-y: auto;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.sidebar::-webkit-scrollbar {
  width: 0;
  height: 0;
}

.brand h1 {
  margin: 0;
  color: #ffffff;
  letter-spacing: 0.4px;
  font-size: 24px;
}

.brand span {
  color: #9db2cb;
  font-size: 12px;
}

.menu-group {
  margin-top: 18px;
}

.menu-group h2 {
  margin: 0 10px 8px;
  font-size: 12px;
  color: #84a2c5;
  font-weight: 600;
}

.menu-item {
  display: block;
  margin: 4px 0;
  padding: 8px 10px;
  border-radius: 8px;
  color: #d3deea;
  text-decoration: none;
  font-size: 14px;
}

.menu-item:hover {
  background: rgba(125, 156, 192, 0.2);
}

.menu-item.is-active {
  background: #274e7d;
  color: #ffffff;
}

.main {
  display: grid;
  grid-template-rows: auto 1fr;
  min-width: 0;
  height: 100vh;
  overflow: hidden;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 14px 24px;
  background: #ffffff;
  border-bottom: 1px solid #e8edf4;
}

.topbar strong {
  font-size: 18px;
  color: #1d2b3a;
}

.topbar p {
  margin: 4px 0 0;
  color: #6b7788;
  font-size: 12px;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.date {
  color: #5f6d7b;
  font-size: 13px;
}

.logout {
  border: 1px solid #d5dfed;
  border-radius: 8px;
  background: #f7f9fc;
  color: #33465a;
  padding: 6px 10px;
  cursor: pointer;
}

.content {
  padding: 20px;
  min-width: 0;
  overflow-y: auto;
}

@media (max-width: 960px) {
  .admin-shell {
    grid-template-columns: 1fr;
  }

  .sidebar {
    border-right: none;
    border-bottom: 1px solid #1d3556;
  }

  .main {
    grid-template-rows: auto 1fr;
  }
}

@media (max-width: 640px) {
  .sidebar {
    padding: 16px 12px;
  }

  .menu-item {
    font-size: 13px;
    padding: 10px;
  }

  .topbar {
    padding: 12px 16px;
  }

  .topbar strong {
    font-size: 16px;
  }

  .topbar-right {
    width: 100%;
    justify-content: space-between;
  }

  .content {
    padding: 16px;
  }
}
</style>
