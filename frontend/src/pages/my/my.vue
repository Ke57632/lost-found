<template>
  <view class="page">
    <view class="topbar">
      <view class="topbar-left">
        <view class="back-btn" @click="goBack">← 返回</view>
        <view class="brand" @click="goPublish">
          <text class="brand-icon">🔍</text>
          <text class="brand-name">校园失物招领</text>
          <text class="brand-tag">个人中心</text>
        </view>
      </view>
      <view class="nav">
        <text class="nav-link" @click="goHome">首页</text>
        <text class="nav-link" @click="goPublish">去发布</text>
        <text class="nav-link" @click="goDashboard">数据大屏</text>
        <text v-if="isAdmin" class="nav-link" @click="goAdmin">后台管理</text>
        <text class="nav-link" @click="logout">退出</text>
      </view>
    </view>

    <view class="wrap">
      <!-- 个人信息 -->
      <view class="profile">
        <view class="avatar">{{ initial }}</view>
        <view class="profile-main">
          <view class="profile-name">{{ user.nickname || user.username }}</view>
          <view class="profile-meta">账号 {{ user.username }} · {{ isAdmin ? '管理员' : '学生用户' }}</view>
        </view>
        <view class="unread-pill" @click="active='notice'">
          <text class="dot" v-if="unread > 0"></text>
          未读消息 {{ unread }}
        </view>
      </view>

      <!-- 标签页 -->
      <view class="tabs">
        <view :class="['tab', active === 'claim' ? 'on' : '']" @click="active = 'claim'">
          我的认领
          <text class="count">{{ claims.length }}</text>
        </view>
        <view :class="['tab', active === 'notice' ? 'on' : '']" @click="active = 'notice'">
          站内消息
          <text v-if="unread > 0" class="badge">{{ unread }}</text>
        </view>
        <view class="tabs-spacer"></view>
        <text class="refresh" @click="loadAll">刷新</text>
      </view>

      <!-- 认领列表 -->
      <view v-if="active === 'claim'" class="list">
        <view v-for="c in claims" :key="c.id" class="card">
          <view class="card-head">
            <view class="pair">
              <text class="pair-title">{{ c.lostTitle }}</text>
              <text class="pair-arrow">⇄</text>
              <text class="pair-title">{{ c.foundTitle }}</text>
            </view>
            <text :class="['state', 's' + c.status]">{{ statusText(c.status) }}</text>
          </view>

          <view class="meta">
            <text>{{ c.category || '其他' }}</text>
            <text class="sep">·</text>
            <text>{{ c.location || '未填写地点' }}</text>
            <text class="sep">·</text>
            <text>申请于 {{ c.createTime }}</text>
          </view>

          <view class="role-line">
            <text v-if="c.claimantId === user.id" class="role-tag me">我是失主</text>
            <text v-if="c.keeperId === user.id" class="role-tag keeper">我是拾主</text>
            <text class="party">失主：{{ c.claimantName }}</text>
            <text class="party">拾主：{{ c.keeperName }}</text>
          </view>

          <view v-if="c.claimDesc" class="desc">{{ c.claimDesc }}</view>
          <view v-if="c.auditRemark" class="remark">审核意见：{{ c.auditRemark }}</view>

          <view v-if="c.status === 1 && c.claimantId === user.id && c.verifyCode" class="verify-box">
            <view>
              <view class="verify-label">线下核销码</view>
              <view class="verify-code">{{ c.verifyCode }}</view>
            </view>
            <view class="verify-tip">请向拾主出示此码完成核销</view>
          </view>

          <view v-if="c.status === 3 && c.completeTime" class="done-line">
            已于 {{ c.completeTime }} 完成核销，物品已归还
          </view>

          <view v-if="c.keeperId === user.id || c.claimantId === user.id" class="actions">
            <template v-if="c.keeperId === user.id && c.status === 0">
              <view class="btn primary" @click="openAudit(c, true)">通过申请</view>
              <view class="btn danger" @click="openAudit(c, false)">驳回</view>
            </template>
            <view v-if="c.keeperId === user.id && c.status === 1" class="btn primary" @click="openVerify(c)">
              线下核销
            </view>
            <text v-if="c.status === 0 && c.claimantId === user.id" class="waiting">等待拾主审核</text>
            <text v-if="c.status === 1 && c.keeperId !== user.id" class="waiting">已通过，等待线下核销</text>
          </view>
        </view>

        <view v-if="!loading && !claims.length" class="empty">
          <view class="empty-icon">🤝</view>
          <view class="empty-title">还没有认领记录</view>
          <view class="empty-sub">在发布页找到匹配记录后，点击「发起认领」</view>
          <view class="btn primary" @click="goPublish">去发布页看看</view>
        </view>
      </view>

      <!-- 消息列表 -->
      <view v-else class="list">
        <view class="notice-tools">
          <text class="notice-count">共 {{ notices.length }} 条消息，未读 {{ unread }} 条</text>
          <text class="link" @click="readAll">全部标为已读</text>
        </view>

        <view
          v-for="n in notices"
          :key="n.id"
          :class="['notice', n.isRead === 0 ? 'unread' : '']"
          @click="readOne(n)"
        >
          <view class="notice-icon" :class="'t-' + n.type">{{ typeIcon(n.type) }}</view>
          <view class="notice-main">
            <view class="notice-head">
              <text class="notice-title">{{ n.title }}</text>
              <text class="notice-time">{{ n.createTime }}</text>
            </view>
            <view class="notice-content">{{ n.content }}</view>
          </view>
          <text v-if="n.isRead === 0" class="unread-dot"></text>
        </view>

        <view v-if="!loading && !notices.length" class="empty">
          <view class="empty-icon">📭</view>
          <view class="empty-title">暂无站内消息</view>
          <view class="empty-sub">AI 匹配成功或认领状态变化时，会在这里提醒你</view>
        </view>
      </view>
    </view>

    <!-- 审核 / 核销弹层 -->
    <view v-if="dialogVisible" class="mask" @click="dialogVisible = false">
      <view class="dialog" @click.stop>
        <view class="dialog-head">
          <text class="dialog-title">{{ dialogMode === 'audit' ? (approved ? '通过认领申请' : '驳回认领申请') : '线下核销' }}</text>
          <text class="dialog-close" @click="dialogVisible = false">✕</text>
        </view>
        <view class="dialog-body">
          <view class="dialog-pair">{{ current.lostTitle }} ⇄ {{ current.foundTitle }}</view>

          <template v-if="dialogMode === 'audit'">
            <view class="field-label">审核意见（选填）</view>
            <textarea v-model="remark" class="textarea" maxlength="255" placeholder="例如：请携带学生证到宿管处领取" />
            <view v-if="approved" class="hint">通过后系统会生成 6 位核销码通知认领人。</view>
          </template>

          <template v-else>
            <view class="hint">请让认领人出示 6 位核销码，确认无误后录入。</view>
            <view class="field-label">核销码</view>
            <input v-model="code" class="input" maxlength="10" placeholder="请输入认领人出示的核销码" />
          </template>
        </view>
        <view class="dialog-foot">
          <view class="btn" @click="dialogVisible = false">取消</view>
          <view class="btn primary" :class="{ loading: submitting }" @click="submitDialog">
            {{ submitting ? '提交中…' : '确认' }}
          </view>
        </view>
      </view>
    </view>

    <mobile-tabbar active="my" :unread="unread" />
  </view>
</template>

<script>
import { api, auth } from '@/utils/request.js'
import MobileTabBar from '@/components/mobile-tabbar/mobile-tabbar.vue'

export default {
  components: { MobileTabBar },
  data() {
    return {
      active: 'claim',
      loading: false,
      claims: [],
      notices: [],
      unread: 0,
      user: {},
      dialogVisible: false,
      dialogMode: 'audit',
      approved: true,
      current: {},
      remark: '',
      code: '',
      submitting: false,
      timer: null
    }
  },
  computed: {
    initial() {
      const name = this.user.nickname || this.user.username || 'U'
      return String(name).slice(0, 1)
    },
    isAdmin() {
      return this.user.role === 1
    }
  },
  onLoad(options) {
    const user = auth.user
    if (!auth.token || !user) {
      uni.showToast({ title: '请先登录', icon: 'none' })
      setTimeout(() => uni.reLaunch({ url: '/pages/login/login' }), 300)
      return
    }
    this.user = user
    if (options && options.tab === 'notice') this.active = 'notice'
    this.loadAll()
    this.timer = setInterval(this.loadUnread, 20000)
  },
  onUnload() {
    if (this.timer) clearInterval(this.timer)
  },
  methods: {
    statusText(s) {
      return { 0: '待审核', 1: '已通过', 2: '已驳回', 3: '已核销' }[s] || '待审核'
    },
    typeIcon(type) {
      return { match: '🤖', claim: '🤝', audit: '🔔', system: '📢' }[type] || '🔔'
    },
    async loadAll() {
      this.loading = true
      try {
        const [claims, notices] = await Promise.all([
          api.myClaims(this.user.id),
          api.notifications(this.user.id, { page: 0, size: 30 })
        ])
        this.claims = claims || []
        this.notices = notices.content || []
        await this.loadUnread()
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.loading = false
      }
    },
    async loadUnread() {
      try {
        const data = await api.unreadCount(this.user.id, true)
        this.unread = data.count || 0
      } catch (e) {
        /* 忽略 */
      }
    },
    openAudit(c, approved) {
      this.current = c
      this.dialogMode = 'audit'
      this.approved = approved
      this.remark = ''
      this.dialogVisible = true
    },
    openVerify(c) {
      this.current = c
      this.dialogMode = 'verify'
      this.code = ''
      this.dialogVisible = true
    },
    async submitDialog() {
      if (this.submitting) return
      this.submitting = true
      try {
        if (this.dialogMode === 'audit') {
          await api.auditClaim(this.current.id, {
            operatorId: this.user.id,
            approved: this.approved,
            remark: this.remark.trim()
          })
          uni.showToast({ title: this.approved ? '已通过申请' : '已驳回申请', icon: 'success' })
        } else {
          if (!this.code.trim()) {
            uni.showToast({ title: '请输入核销码', icon: 'none' })
            this.submitting = false
            return
          }
          await api.verifyClaim(this.current.id, {
            operatorId: this.user.id,
            code: this.code.trim()
          })
          uni.showToast({ title: '核销完成', icon: 'success' })
        }
        this.dialogVisible = false
        this.loadAll()
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.submitting = false
      }
    },
    async readOne(n) {
      if (n.isRead === 1) return
      try {
        await api.readNotification(n.id, this.user.id)
        n.isRead = 1
        this.unread = Math.max(0, this.unread - 1)
      } catch (e) {
        /* 已统一提示 */
      }
    },
    async readAll() {
      try {
        await api.readAllNotifications(this.user.id)
        this.notices.forEach((n) => (n.isRead = 1))
        this.unread = 0
        uni.showToast({ title: '已全部标为已读', icon: 'success' })
      } catch (e) {
        /* 已统一提示 */
      }
    },
    goHome() {
      uni.reLaunch({ url: '/pages/home/home' })
    },
    goBack() {
      const pages = getCurrentPages()
      if (pages.length > 1) uni.navigateBack()
      else uni.reLaunch({ url: '/pages/home/home' })
    },
    goPublish() {
      uni.navigateTo({ url: '/pages/publish/publish' })
    },
    goDashboard() {
      uni.navigateTo({ url: '/pages/dashboard/dashboard' })
    },
    goAdmin() {
      uni.navigateTo({ url: '/pages/admin/admin' })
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
.page {
  min-height: 100vh;
  padding-bottom: 48px;
  background: radial-gradient(circle at 10% 6%, rgba(47, 111, 237, 0.10), transparent 42%),
    radial-gradient(circle at 90% 94%, rgba(0, 212, 255, 0.10), transparent 42%), #f5f7fb;
}

.topbar {
  display: flex; align-items: center; justify-content: space-between;
  height: 64px;
  padding: 0 40px;
  background: #ffffff;
  border-bottom: 1px solid #eaeef6;
}
.topbar-left { display: flex; align-items: center; min-width: 0; }
.back-btn {
  display: flex; align-items: center;
  height: 32px;
  padding: 0 12px;
  margin-right: 14px;
  font-size: 13px;
  color: #4b5563;
  background: #f5f7fb;
  border: 1px solid #e6eaf3;
  border-radius: 16px;
  cursor: pointer;
  flex-shrink: 0;
}
.back-btn:hover { color: #2f6fed; border-color: #b9cdf5; }
.brand { display: flex; align-items: center; cursor: pointer; }
.brand-icon { margin-right: 8px; font-size: 20px; }
.brand-name { font-size: 19px; font-weight: 700; color: #1f2430; letter-spacing: 1px; }
.brand-tag {
  margin-left: 10px; padding: 2px 8px;
  font-size: 11px; color: #2f6fed;
  background: #eef4ff; border: 1px solid #d8e6ff; border-radius: 4px;
}
.nav { display: flex; align-items: center; }
.nav-link { margin-left: 22px; font-size: 13px; color: #6b7280; cursor: pointer; }
.nav-link:hover { color: #2f6fed; }

.wrap { width: 100%; max-width: 1000px; margin: 0 auto; padding: 24px 20px 0; }

.profile {
  display: flex; align-items: center;
  padding: 22px 26px;
  background: linear-gradient(120deg, #1b46a8, #2f6fed 60%, #4b8bff);
  border-radius: 16px;
  box-shadow: 0 14px 36px rgba(47, 111, 237, 0.22);
  color: #ffffff;
}
.avatar {
  display: flex; align-items: center; justify-content: center;
  width: 58px; height: 58px;
  margin-right: 16px;
  font-size: 24px; font-weight: 700;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.35);
  border-radius: 50%;
}
.profile-main { flex: 1; }
.profile-name { font-size: 20px; font-weight: 600; letter-spacing: 1px; }
.profile-meta { margin-top: 6px; font-size: 12px; color: rgba(255, 255, 255, 0.7); }
.unread-pill {
  padding: 8px 16px;
  font-size: 13px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 20px;
  cursor: pointer;
}
.dot { display: inline-block; width: 7px; height: 7px; margin-right: 6px; background: #ffd166; border-radius: 50%; }

.tabs { display: flex; align-items: center; margin: 22px 0 14px; }
.tab {
  position: relative;
  margin-right: 10px;
  padding: 10px 20px;
  font-size: 14px;
  color: #5b6474;
  background: #ffffff;
  border: 1px solid #eaeef6;
  border-radius: 10px;
  cursor: pointer;
}
.tab.on { color: #2f6fed; background: #f2f7ff; border-color: #7ea9f5; font-weight: 600; }
.count { margin-left: 6px; font-size: 12px; color: #9aa4b5; }
.badge {
  display: inline-block;
  min-width: 18px; height: 18px; margin-left: 6px;
  padding: 0 5px;
  font-size: 11px; line-height: 18px;
  text-align: center; color: #ffffff;
  background: #e5484d; border-radius: 9px;
}
.tabs-spacer { flex: 1; }
.refresh { font-size: 13px; color: #2f6fed; cursor: pointer; }

.list { min-height: 200px; }
.card {
  padding: 18px 22px;
  margin-bottom: 14px;
  background: #ffffff;
  border: 1px solid #eaeef6;
  border-radius: 14px;
  box-shadow: 0 5px 20px rgba(31, 36, 48, 0.04);
}
.card-head { display: flex; align-items: center; justify-content: space-between; }
.pair { display: flex; align-items: center; min-width: 0; }
.pair-title { max-width: 300px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 16px; font-weight: 600; color: #1f2430; }
.pair-arrow { margin: 0 10px; color: #2f6fed; }
.state { padding: 4px 10px; font-size: 12px; border-radius: 5px; white-space: nowrap; }
.state.s0 { color: #b45309; background: #fffbeb; border: 1px solid #fde68a; }
.state.s1 { color: #1d4ed8; background: #eff6ff; border: 1px solid #bfdbfe; }
.state.s2 { color: #b91c1c; background: #fef2f2; border: 1px solid #fecaca; }
.state.s3 { color: #15803d; background: #f0fdf4; border: 1px solid #bbf7d0; }

.meta { margin-top: 10px; font-size: 12px; color: #8b93a7; }
.sep { margin: 0 6px; }
.role-line { display: flex; flex-wrap: wrap; align-items: center; margin-top: 10px; }
.role-tag { margin-right: 8px; padding: 2px 8px; font-size: 11px; border-radius: 4px; }
.role-tag.me { color: #1d4ed8; background: #eff6ff; }
.role-tag.keeper { color: #15803d; background: #f0fdf4; }
.party { margin-right: 14px; font-size: 12px; color: #6b7280; }

.desc { margin-top: 12px; padding: 10px 12px; font-size: 13px; line-height: 1.6; color: #3f4a5c; background: #f8fafd; border-radius: 8px; }
.remark { margin-top: 8px; font-size: 12px; color: #8b5e00; }
.verify-box {
  display: flex; align-items: center; justify-content: space-between;
  margin-top: 12px; padding: 12px 16px;
  background: #f2f7ff;
  border: 1px dashed #9dc0ff;
  border-radius: 10px;
}
.verify-label { font-size: 12px; color: #5b6474; }
.verify-code { margin-top: 4px; font-family: Consolas, monospace; font-size: 26px; font-weight: 700; letter-spacing: 5px; color: #2f6fed; }
.verify-tip { font-size: 12px; color: #6b7280; }
.done-line { margin-top: 12px; font-size: 12px; color: #15803d; }

.actions { display: flex; align-items: center; margin-top: 14px; }
.btn {
  height: 36px; padding: 0 20px; margin-right: 10px;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 13px; color: #3a4152;
  background: #ffffff; border: 1px solid #e0e5ef; border-radius: 8px;
  cursor: pointer;
}
.btn.primary { color: #ffffff; background: #2f6fed; border-color: #2f6fed; }
.btn.danger { color: #e5484d; background: #fff5f5; border-color: #fecaca; }
.btn.loading { opacity: 0.65; }
.waiting { font-size: 12px; color: #8b93a7; }

.notice-tools { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.notice-count { font-size: 12px; color: #8b93a7; }
.link { font-size: 13px; color: #2f6fed; cursor: pointer; }

.notice {
  display: flex; align-items: flex-start;
  padding: 16px 18px;
  margin-bottom: 10px;
  background: #ffffff;
  border: 1px solid #eaeef6;
  border-radius: 12px;
  cursor: pointer;
  transition: border-color 0.18s;
}
.notice:hover { border-color: #b9cdf5; }
.notice.unread { background: #fbfdff; border-left: 3px solid #2f6fed; }
.notice-icon {
  display: flex; align-items: center; justify-content: center;
  width: 38px; height: 38px; margin-right: 14px;
  font-size: 18px;
  background: #f2f7ff; border-radius: 10px;
}
.notice-icon.t-claim { background: #f0fdf4; }
.notice-icon.t-audit { background: #fffbeb; }
.notice-main { flex: 1; min-width: 0; }
.notice-head { display: flex; align-items: center; justify-content: space-between; }
.notice-title { font-size: 14px; font-weight: 600; color: #1f2430; }
.notice-time { font-size: 11px; color: #9aa4b5; font-family: Consolas, monospace; }
.notice-content { margin-top: 6px; font-size: 13px; line-height: 1.6; color: #5b6474; }
.unread-dot { width: 8px; height: 8px; margin: 6px 0 0 10px; background: #e5484d; border-radius: 50%; }

.empty { padding: 56px 0; text-align: center; }
.empty-icon { font-size: 40px; }
.empty-title { margin-top: 10px; font-size: 16px; font-weight: 600; color: #3a4152; }
.empty-sub { margin: 8px 0 18px; font-size: 13px; color: #8b93a7; }
.empty .btn { margin: 0 auto; }

.mask { position: fixed; inset: 0; z-index: 99; display: flex; align-items: center; justify-content: center; background: rgba(15, 27, 45, 0.45); }
.dialog { width: 480px; background: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 20px 60px rgba(15, 27, 45, 0.25); }
.dialog-head { display: flex; align-items: center; justify-content: space-between; padding: 16px 20px; border-bottom: 1px solid #eef1f7; }
.dialog-title { font-size: 16px; font-weight: 600; color: #1f2430; }
.dialog-close { color: #9aa4b5; cursor: pointer; }
.dialog-body { padding: 18px 20px; }
.dialog-pair { margin-bottom: 14px; padding: 10px 12px; font-size: 13px; color: #3a4152; background: #f8fafd; border-radius: 8px; }
.field-label { margin-bottom: 8px; font-size: 13px; color: #3c4658; }
.input, .textarea {
  width: 100%; box-sizing: border-box;
  padding: 10px 12px;
  font-size: 13px; color: #1f2430;
  background: #f8fafd; border: 1px solid #e6eaf3; border-radius: 8px;
}
.input { height: 42px; }
.textarea { height: 74px; line-height: 1.6; }
.hint { margin-top: 10px; font-size: 12px; line-height: 1.6; color: #8b93a7; }
.dialog-foot { display: flex; justify-content: flex-end; padding: 14px 20px; background: #fafbfd; border-top: 1px solid #eef1f7; }

@media (max-width: 760px) {
  .topbar { padding: 0 16px; }
  .brand-name { font-size: 16px; }
  .back-btn { padding: 0 10px; margin-right: 10px; }
  .nav-link { margin-left: 12px; }
  .wrap { padding: 16px 12px 0; }
  .profile { padding: 18px; }
  .pair-title { max-width: 120px; }
  .dialog { width: 92%; }
}

/* ===== 移动端 UI ===== */
@media (max-width: 640px) {
  .page { padding-bottom: calc(84px + env(safe-area-inset-bottom)); }

  .topbar {
    position: sticky;
    top: 0;
    z-index: 20;
    height: 56px;
    padding: 0 12px;
  }
  .brand-icon { margin-right: 6px; font-size: 18px; }
  .brand-name { font-size: 16px; letter-spacing: 0; }
  .brand-tag { display: none; }
  .nav { display: none; }
  .back-btn {
    height: 30px;
    padding: 0 10px;
    margin-right: 8px;
    font-size: 12px;
    border-radius: 15px;
  }

  .wrap { padding: 12px 12px 0; }

  .profile { padding: 16px; border-radius: 14px; }
  .avatar { width: 48px; height: 48px; margin-right: 12px; font-size: 20px; }
  .profile-name { font-size: 17px; }
  .profile-meta { margin-top: 4px; font-size: 11px; }
  .unread-pill { padding: 6px 10px; font-size: 11px; white-space: nowrap; }

  .tabs { flex-wrap: wrap; gap: 6px; margin: 14px 0 10px; }
  .tab { margin-right: 0; padding: 8px 12px; font-size: 12px; }
  .tabs-spacer { display: none; }
  .refresh { margin-left: auto; font-size: 12px; }

  .card { padding: 14px; margin-bottom: 10px; border-radius: 12px; }
  .card-head { align-items: flex-start; gap: 8px; }
  .pair { flex-wrap: wrap; }
  .pair-title { max-width: 100%; font-size: 14px; }
  .pair-arrow { margin: 0 6px; }
  .state { padding: 3px 8px; font-size: 11px; }
  .meta { margin-top: 8px; font-size: 11px; line-height: 1.6; }
  .role-line { gap: 4px; margin-top: 8px; }
  .party { margin-right: 8px; font-size: 11px; }
  .desc { margin-top: 10px; padding: 9px 10px; font-size: 12px; }
  .remark { font-size: 11px; }
  .verify-box {
    flex-direction: column;
    align-items: flex-start;
    gap: 6px;
    padding: 10px 12px;
  }
  .verify-code { font-size: 22px; letter-spacing: 4px; }
  .verify-tip { font-size: 11px; }
  .done-line { font-size: 11px; }
  .actions { flex-wrap: wrap; gap: 8px; margin-top: 12px; }
  .btn { margin-right: 0; }
  .waiting { font-size: 11px; }

  .notice { padding: 12px; }
  .notice-icon { width: 34px; height: 34px; margin-right: 10px; font-size: 16px; }
  .notice-head { align-items: flex-start; gap: 6px; }
  .notice-title { font-size: 13px; }
  .notice-time { font-size: 10px; white-space: nowrap; }
  .notice-content { margin-top: 5px; font-size: 12px; line-height: 1.55; }
  .notice-tools { margin-bottom: 8px; }
  .notice-count { font-size: 11px; }
  .link { font-size: 12px; }

  .empty { padding: 42px 0; }
  .empty-icon { font-size: 36px; }
  .empty-title { font-size: 15px; }
  .empty-sub { font-size: 12px; }

  .mask { align-items: flex-end; }
  .dialog {
    width: 100%;
    max-height: 88vh;
    border-radius: 16px 16px 0 0;
    overflow-y: auto;
  }
  .dialog-body { padding: 16px; }
  .dialog-foot { padding: 12px 16px calc(12px + env(safe-area-inset-bottom)); }
}
</style>
