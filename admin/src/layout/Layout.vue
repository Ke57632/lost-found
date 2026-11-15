<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="brand">
        <div class="brand-logo">🔍</div>
        <div>
          <div class="brand-name">失物招领</div>
          <div class="brand-sub">后台管理系统</div>
        </div>
      </div>

      <el-menu :default-active="route.path" router class="menu">
        <el-menu-item index="/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据概览</span>
        </el-menu-item>
        <el-menu-item index="/lost">
          <el-icon><Document /></el-icon>
          <span>失物管理</span>
        </el-menu-item>
        <el-menu-item index="/found">
          <el-icon><Box /></el-icon>
          <span>拾物管理</span>
        </el-menu-item>
        <el-menu-item index="/match">
          <el-icon><Connection /></el-icon>
          <span>匹配记录</span>
        </el-menu-item>
        <el-menu-item index="/user">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
      </el-menu>

      <div class="aside-foot">
        <a href="http://localhost:5173" target="_blank">打开数据大屏 ↗</a>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ route.meta.title || '后台管理' }}</div>
        <div class="header-right">
          <span class="env">Spring Boot 3.5 · MySQL 5.7</span>
          <el-dropdown @command="onCommand">
            <span class="user">
              <el-avatar :size="30" style="background: #2f6fed">A</el-avatar>
              <span class="user-name">管理员</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()

function onCommand(cmd) {
  if (cmd !== 'logout') return
  ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    .then(() => {
      localStorage.removeItem('lf_admin_token')
      router.replace('/login')
    })
    .catch(() => {})
}
</script>

<style scoped>
.layout {
  height: 100vh;
}

.aside {
  display: flex;
  flex-direction: column;
  background: #0f1b2d;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 18px 16px;
  color: #ffffff;
}

.brand-logo {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  font-size: 18px;
  border-radius: 10px;
  background: rgba(47, 111, 237, 0.25);
  border: 1px solid rgba(47, 111, 237, 0.5);
}

.brand-name {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 1px;
}

.brand-sub {
  margin-top: 2px;
  font-size: 11px;
  color: #7b8ba6;
  letter-spacing: 1px;
}

.menu {
  flex: 1;
  border-right: none;
  background: transparent;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: #a9b6ca;
  --el-menu-hover-bg-color: rgba(47, 111, 237, 0.16);
  --el-menu-active-color: #ffffff;
}

.menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(47, 111, 237, 0.85), rgba(47, 111, 237, 0.5));
  border-radius: 8px;
  margin: 0 10px;
}

.menu :deep(.el-menu-item) {
  border-radius: 8px;
  margin: 4px 10px;
  height: 44px;
}

.aside-foot {
  padding: 14px 18px 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.aside-foot a {
  font-size: 12px;
  color: #7ea6e8;
  text-decoration: none;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #ffffff;
  border-bottom: 1px solid #eef1f7;
}

.header-title {
  font-size: 17px;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 18px;
}

.env {
  font-size: 12px;
  color: #aab1c0;
}

.user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}

.user-name {
  font-size: 14px;
  color: #3a4152;
}

.main {
  padding: 18px;
  background: #f5f7fb;
  overflow-y: auto;
}
</style>
