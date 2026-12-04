<template>
  <view class="admin">
    <view class="aside">
      <view class="brand">
        <view class="brand-logo">🔍</view>
        <view class="brand-text">
          <view class="brand-name">失物招领</view>
          <view class="brand-sub">后台管理系统</view>
        </view>
        <view class="mobile-aside-actions">
          <text class="mobile-action" @click="goBack">首页</text>
          <text class="mobile-action" @click="openScreen">大屏</text>
          <text class="mobile-action" @click="logout">退出</text>
        </view>
      </view>

      <view class="menu">
        <view
          v-for="item in menus"
          :key="item.key"
          :class="['menu-item', active === item.key ? 'active' : '']"
          @click="active = item.key"
        >
          <text class="menu-icon">{{ item.icon }}</text>
          <text>{{ item.label }}</text>
        </view>
      </view>

      <view class="aside-foot">
        <text class="back-home" @click="goBack">← 返回首页</text>
        <text class="screen-link" @click="openScreen">打开数据大屏 ↗</text>
      </view>
    </view>

    <view class="body">
      <view class="header">
        <view class="header-title">{{ currentTitle }}</view>
        <view class="header-right">
          <text class="env">Spring Boot 3.5 · MySQL 5.7</text>
          <view class="user">
            <view class="avatar">A</view>
            <text class="user-name">管理员</text>
            <text class="logout" @click="logout">退出</text>
          </view>
        </view>
      </view>

      <scroll-view class="content" scroll-y>
        <view class="content-inner">
          <view class="page-head">
            <view class="page-title">{{ currentTitle }}</view>
            <view class="page-desc">{{ currentDesc }}</view>
          </view>

          <overview-panel v-if="active === 'overview'" />
          <item-table v-else-if="active === 'lost'" type="lost" />
          <item-table v-else-if="active === 'found'" type="found" />
          <match-table v-else-if="active === 'match'" />
          <claim-table v-else-if="active === 'claim'" />
          <user-table v-else-if="active === 'user'" />
        </view>
      </scroll-view>
    </view>
  </view>
</template>

<script>
import { api, auth } from '@/utils/request.js'

const MENUS = [
  { key: 'overview', label: '数据概览', icon: '📊', desc: '平台核心指标与最新匹配情况' },
  { key: 'lost', label: '失物管理', icon: '🎒', desc: '管理所有用户发布的失物信息，可修改状态或删除违规内容' },
  { key: 'found', label: '拾物管理', icon: '🙌', desc: '管理所有用户发布的拾物信息，可修改状态或删除违规内容' },
  { key: 'match', label: '匹配记录', icon: '🔗', desc: 'AI 自动生成的失物-拾物匹配结果，人工确认后计入成功率' },
  { key: 'claim', label: '认领审批', icon: '🤝', desc: '审核失主发起的认领申请，线下核销后完成物品归还闭环' },
  { key: 'user', label: '用户管理', icon: '👥', desc: '查看通过演示账号登录的用户信息' }
]

export default {
  data() {
    return {
      active: 'overview',
      menus: MENUS
    }
  },
  computed: {
    currentTitle() {
      const item = MENUS.find((m) => m.key === this.active)
      return item ? item.label : ''
    },
    currentDesc() {
      const item = MENUS.find((m) => m.key === this.active)
      return item ? item.desc : ''
    }
  },
  onLoad() {
    if (!auth.token) {
      uni.redirectTo({ url: '/pages/login/login' })
      return
    }
    if (!auth.isAdmin()) {
      uni.reLaunch({ url: '/pages/publish/publish' })
    }
  },
  methods: {
    goBack() {
      const pages = getCurrentPages()
      if (pages.length > 1) uni.navigateBack()
      else uni.reLaunch({ url: '/pages/home/home' })
    },
    openScreen() {
      // #ifdef H5
      window.open(window.location.origin + window.location.pathname + '#/pages/dashboard/dashboard')
      // #endif
    },
    logout() {
      uni.showModal({
        title: '提示',
        content: '确定退出登录吗？',
        success: (res) => {
          if (!res.confirm) return
          api.logout().catch(() => {})
          auth.logout()
          uni.reLaunch({ url: '/pages/login/login' })
        }
      })
    }
  }
}
</script>

<style scoped>
.admin {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: #f5f7fb;
}

.aside {
  display: flex;
  flex-direction: column;
  width: 220px;
  flex: 0 0 220px;
  background: #0f1b2d;
}

.brand {
  display: flex;
  align-items: center;
  padding: 18px 18px 16px;
  color: #ffffff;
}

.brand-text {
  min-width: 0;
}

.mobile-aside-actions {
  display: none;
}

.brand-logo {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  margin-right: 10px;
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
  padding: 6px 0;
}

.menu-item {
  display: flex;
  align-items: center;
  height: 44px;
  margin: 4px 10px;
  padding: 0 14px;
  font-size: 14px;
  color: #a9b6ca;
  border-radius: 8px;
  cursor: pointer;
}

.menu-item:hover {
  background: rgba(47, 111, 237, 0.16);
}

.menu-item.active {
  color: #ffffff;
  background: linear-gradient(90deg, rgba(47, 111, 237, 0.85), rgba(47, 111, 237, 0.5));
}

.menu-icon {
  margin-right: 10px;
  font-size: 15px;
}

.aside-foot {
  padding: 14px 18px 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.back-home {
  display: block;
  margin-bottom: 10px;
  font-size: 12px;
  color: #9fb3cc;
  cursor: pointer;
}
.back-home:hover { color: #ffffff; }

.screen-link {
  font-size: 12px;
  color: #7ea6e8;
  cursor: pointer;
}

.body {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex: 0 0 56px;
  padding: 0 20px;
  background: #ffffff;
  border-bottom: 1px solid #eef1f7;
}

.header-title {
  font-size: 17px;
  font-weight: 600;
  white-space: nowrap;
  color: #1f2430;
}

.header-right {
  display: flex;
  align-items: center;
}

.env {
  margin-right: 20px;
  font-size: 12px;
  color: #aab1c0;
}

.user {
  display: flex;
  align-items: center;
}

.avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  margin-right: 8px;
  font-size: 13px;
  color: #ffffff;
  background: #2f6fed;
  border-radius: 50%;
}

.user-name {
  margin-right: 16px;
  font-size: 14px;
  color: #3a4152;
}

.logout {
  font-size: 13px;
  color: #8b93a7;
  cursor: pointer;
}

.content {
  flex: 1;
  min-height: 0;
  background: #f5f7fb;
}

.content-inner {
  padding: 18px;
}

.page-head {
  margin-bottom: 14px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: #1f2430;
}

.page-desc {
  margin-top: 4px;
  font-size: 13px;
  color: #8b93a7;
}

/* ===== 移动端后台 ===== */
@media (max-width: 640px) {
  .admin {
    flex-direction: column;
    height: 100vh;
    height: 100dvh;
  }

  .aside {
    width: 100%;
    flex: 0 0 auto;
  }

  .brand {
    padding: 10px 14px 8px;
  }

  .brand-logo {
    width: 32px;
    height: 32px;
    margin-right: 8px;
    font-size: 16px;
    border-radius: 8px;
  }

  .brand-name {
    font-size: 14px;
    letter-spacing: 0;
  }

  .brand-sub {
    margin-top: 1px;
    font-size: 10px;
    letter-spacing: 0;
  }

  .mobile-aside-actions {
    display: flex;
    align-items: center;
    gap: 6px;
    margin-left: auto;
  }

  .mobile-action {
    padding: 4px 8px;
    font-size: 11px;
    color: #b6c5da;
    background: rgba(255, 255, 255, 0.06);
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 10px;
  }

  .mobile-action:active {
    color: #ffffff;
    background: rgba(47, 111, 237, 0.6);
  }

  .menu {
    display: flex;
    flex: 0 0 auto;
    gap: 8px;
    padding: 0 12px 10px;
    overflow-x: auto;
    overflow-y: hidden;
    white-space: nowrap;
    -webkit-overflow-scrolling: touch;
  }

  .menu::-webkit-scrollbar {
    display: none;
  }

  .menu-item {
    flex: 0 0 auto;
    height: 34px;
    margin: 0;
    padding: 0 12px;
    font-size: 12px;
    background: rgba(255, 255, 255, 0.06);
    border-radius: 17px;
  }

  .menu-item.active {
    background: #2f6fed;
  }

  .menu-icon {
    margin-right: 4px;
    font-size: 13px;
  }

  .aside-foot {
    display: none;
  }

  .body {
    min-height: 0;
  }

  .header {
    display: none;
  }

  .content-inner {
    padding: 12px 12px calc(20px + env(safe-area-inset-bottom));
  }

  .page-head {
    margin-bottom: 10px;
  }

  .page-title {
    font-size: 18px;
  }

  .page-desc {
    margin-top: 3px;
    font-size: 11.5px;
    line-height: 1.55;
  }

  .content-inner :deep(.page-card) {
    padding: 12px;
    border-radius: 12px;
    overflow: visible;
  }

  .content-inner :deep(.toolbar) {
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 12px;
  }

  .content-inner :deep(.toolbar > uni-picker),
  .content-inner :deep(.toolbar > picker) {
    flex: 1 1 calc(50% - 4px);
    min-width: 0;
  }

  .content-inner :deep(.toolbar .select) {
    width: 100%;
    min-width: 0;
    height: 36px;
    margin: 0;
    line-height: 36px;
    box-sizing: border-box;
  }

  .content-inner :deep(.toolbar .search) {
    width: 100%;
    flex: 1 1 100%;
    height: 36px;
    margin: 0;
    box-sizing: border-box;
  }

  .content-inner :deep(.toolbar .btn) {
    height: 36px;
    margin: 0;
    padding: 0 12px;
    line-height: 34px;
    text-align: center;
    box-sizing: border-box;
  }

  .content-inner :deep(.toolbar .spacer) {
    display: none;
  }

  .content-inner :deep(.table) {
    min-width: 0;
    font-size: 13px;
  }

  .content-inner :deep(.table .th) {
    display: none;
  }

  .content-inner :deep(.table .tr:not(.th)) {
    display: block;
    margin-bottom: 10px;
    padding: 12px;
    background: #ffffff;
    border: 1px solid #eef1f7;
    border-radius: 12px;
    box-shadow: 0 4px 14px rgba(31, 36, 48, 0.04);
  }

  .content-inner :deep(.table .tr:not(.th) .td) {
    display: block;
    width: auto;
    padding: 5px 0;
    font-size: 13px;
    border-bottom: 1px dashed #f2f4f8;
  }

  .content-inner :deep(.table .tr:not(.th) .td:last-child) {
    border-bottom: 0;
  }

  .content-inner :deep(.table .tr:not(.th) .td::before) {
    content: attr(data-label);
    display: block;
    margin-bottom: 2px;
    font-size: 10px;
    line-height: 1.2;
    color: #9aa4b5;
  }

  .content-inner :deep(.table .tr:not(.th) .td.w-ops) {
    display: flex;
    justify-content: flex-end;
    gap: 18px;
    padding-top: 10px;
  }

  .content-inner :deep(.table .tr:not(.th) .td.w-ops::before) {
    display: none;
  }

  .content-inner :deep(.table .tr:not(.th) .td.w-ops .link) {
    margin: 0;
  }

  .content-inner :deep(.table .tr:not(.th) .ellipsis) {
    overflow: visible;
    white-space: normal;
    text-overflow: clip;
  }

  .content-inner :deep(.table .tr:not(.th) .thumb) {
    width: 48px;
    height: 48px;
  }

  .content-inner :deep(.table .tr:not(.th) .title) {
    font-size: 14px;
    font-weight: 600;
  }

  .content-inner :deep(.table .tr:not(.th) .w-score .progress) {
    display: inline-block;
    width: calc(100% - 54px);
    vertical-align: middle;
  }

  .content-inner :deep(.table .tr:not(.th) .w-score .percent-text) {
    display: inline-block;
    width: 44px;
    margin-left: 8px;
    vertical-align: middle;
  }

  .content-inner :deep(.pager) {
    flex-wrap: wrap;
    gap: 8px;
    justify-content: flex-end;
    margin-top: 12px;
  }

  .content-inner :deep(.pager-info) {
    flex: 1 1 100%;
    margin: 0;
  }

  .content-inner :deep(.pager .btn) {
    margin: 0;
  }

  .content-inner :deep(.empty) {
    padding: 20px 0;
  }

  .content-inner :deep(.mask) {
    align-items: flex-end;
  }

  .content-inner :deep(.dialog) {
    width: 100%;
    max-width: none;
    max-height: 88vh;
    border-radius: 16px 16px 0 0;
  }

  .content-inner :deep(.dialog-head) {
    padding: 14px 16px;
  }

  .content-inner :deep(.dialog-body) {
    padding: 14px 16px 18px;
  }

  .content-inner :deep(.dialog-foot) {
    padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
  }

  .content-inner :deep(.desc-row) {
    display: block;
  }

  .content-inner :deep(.desc-item) {
    padding: 6px 0;
  }

  .content-inner :deep(.desc-label) {
    width: 72px;
  }

  .content-inner :deep(.detail-img) {
    height: 180px;
  }

  .content-inner :deep(.kpi-grid) {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
    margin-bottom: 12px;
  }

  .content-inner :deep(.kpi-card) {
    margin: 0;
    padding: 14px;
  }

  .content-inner :deep(.kpi-card:last-child) {
    grid-column: span 2;
  }

  .content-inner :deep(.kpi-value) {
    font-size: 24px;
  }

  .content-inner :deep(.chart-row) {
    display: block;
    margin-bottom: 12px;
  }

  .content-inner :deep(.trend-panel) {
    margin: 0 0 12px;
  }

  .content-inner :deep(.panel) {
    padding: 14px;
    border-radius: 12px;
  }

  .content-inner :deep(.chart-box) {
    height: 220px;
  }
}
</style>
