<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>用户与角色</h1>
        <p>维护系统用户的角色归属和启用状态。</p>
      </div>
      <input v-model.trim="keyword" class="search-input" type="text" placeholder="搜索用户名、姓名、角色" />
    </header>

    <div class="table-card">
      <table>
        <thead>
          <tr>
            <th>用户名</th>
            <th>姓名</th>
            <th>手机号</th>
            <th>角色</th>
            <th>状态</th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in filteredRows" :key="item.id">
            <td>{{ item.username }}</td>
            <td>{{ item.realName || '-' }}</td>
            <td>{{ item.phone || '-' }}</td>
            <td>
              <select v-model="item.roleId" class="inline-select">
                <option v-for="role in roles" :key="role.id" :value="role.id">{{ role.roleName }}</option>
              </select>
            </td>
            <td>
              <select v-model="item.status" class="inline-select">
                <option value="ENABLED">ENABLED</option>
                <option value="DISABLED">DISABLED</option>
              </select>
            </td>
            <td>{{ item.createTime || '-' }}</td>
            <td>
              <button class="save-btn" type="button" @click="saveUser(item)">保存</button>
            </td>
          </tr>
          <tr v-if="!filteredRows.length">
            <td colspan="7" class="empty-cell">暂无用户数据</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { systemApi } from '@/api'

const rows = ref([])
const roles = ref([])
const keyword = ref('')

const filteredRows = computed(() => {
  if (!keyword.value) return rows.value
  const query = keyword.value.toLowerCase()
  return rows.value.filter((item) =>
    [item.username, item.realName, item.roleName, item.status]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(query))
  )
})

async function loadData() {
  const [users, roleList] = await Promise.all([
    systemApi.listUsers(),
    systemApi.listRoles()
  ])
  rows.value = users
  roles.value = roleList
}

async function saveUser(item) {
  await systemApi.updateUser(item.id, {
    roleId: item.roleId,
    status: item.status
  })
  const matchedRole = roles.value.find((role) => role.id === item.roleId)
  item.roleName = matchedRole ? matchedRole.roleName : item.roleName
}

onMounted(loadData)
</script>

<style scoped>
.page { display: grid; gap: 16px; }
.page-header { display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.page-header h1 { margin: 0; font-size: 24px; }
.page-header p { margin: 8px 0 0; color: #627385; }
.search-input { min-width: 260px; padding: 10px 12px; border: 1px solid #d7e0eb; border-radius: 10px; }
.table-card { background: #fff; border: 1px solid #e7edf5; border-radius: 14px; overflow: hidden; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 14px 16px; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; vertical-align: top; }
th { background: #f8fafc; color: #4c6177; }
.inline-select { min-width: 120px; padding: 8px 10px; border: 1px solid #d7e0eb; border-radius: 8px; background: #fff; }
.save-btn { border: none; border-radius: 8px; background: #1f67c1; color: #fff; padding: 8px 12px; cursor: pointer; }
.empty-cell { text-align: center; color: #748396; }
</style>
