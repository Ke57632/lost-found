<template>
  <view class="page">
    <!-- 顶栏 -->
    <view class="topbar">
      <view class="brand" @click="goHome">
        <text class="brand-icon">🔍</text>
        <text class="brand-name">校园失物招领</text>
        <text class="brand-tag">首页</text>
      </view>
      <view class="nav">
        <text class="nav-link on" @click="goHome">首页</text>
        <text class="nav-link" @click="goPublish">发布</text>
        <text class="nav-link" @click="goMy">我的</text>
        <text v-if="currentUser" class="nav-link nav-msg-link" @click="goMyNotice">
          消息
          <text v-if="unread > 0" class="nav-badge">{{ unreadText }}</text>
        </text>
        <text class="nav-link" @click="goDashboard">数据大屏</text>
        <text v-if="isAdmin" class="nav-link" @click="goAdmin">后台管理</text>
      </view>
      <view class="nav-auth">
        <view v-if="!currentUser" class="login-btn" @click="goLogin">登录 / 注册</view>
        <template v-else>
          <view class="nav-bell" @click="goMyNotice">
            <text class="nav-bell-icon">🔔</text>
            <text v-if="unread > 0" class="nav-bell-badge">{{ unreadText }}</text>
          </view>
          <text class="nav-user" @click="goMy">👤 {{ currentUser.nickname || currentUser.username }}</text>
          <text class="nav-logout" @click="logout">退出</text>
        </template>
      </view>
    </view>

    <!-- 搜索头图 -->
    <view class="hero">
      <view class="hero-inner">
        <view class="hero-title">校园失物招领墙</view>
        <view class="hero-sub">
          全校师生的失物与拾物都汇总在这里，可按描述、地点、时间快速查找
        </view>
        <view class="search">
          <text class="search-icon">🔍</text>
          <input
            v-model="keywordInput"
            class="search-input"
            confirm-type="search"
            placeholder="搜索物品名称，如：雨伞 / 校园卡 / AirPods"
            placeholder-class="search-ph"
            @confirm="doSearch"
          />
          <view class="search-btn" @click="doSearch">搜索</view>
        </view>
        <view class="hero-stats">
          <text class="stat-num">{{ stats.lost }}</text>
          <text class="stat-label">件失物在寻</text>
          <text class="stat-dot">·</text>
          <text class="stat-num">{{ stats.found }}</text>
          <text class="stat-label">件拾物待认领</text>
        </view>
      </view>
    </view>

    <view class="wrap">
      <!-- 移动端快捷入口 -->
      <view class="mobile-quick">
        <view class="quick-item" @click="goPublishType('lost')">
          <text class="quick-icon">😢</text>
          <text class="quick-label">发布失物</text>
        </view>
        <view class="quick-item" @click="goPublishType('found')">
          <text class="quick-icon">🙌</text>
          <text class="quick-label">发布拾物</text>
        </view>
        <view class="quick-item" @click="goMy">
          <text class="quick-icon">🤝</text>
          <text class="quick-label">我的认领</text>
        </view>
        <view class="quick-item" @click="goDashboard">
          <text class="quick-icon">📊</text>
          <text class="quick-label">数据大屏</text>
        </view>
      </view>

      <!-- 未读消息提示 -->
      <view v-if="currentUser && unread > 0" class="unread-tip" @click="goMyNotice">
        <view class="unread-tip-icon">🔔</view>
        <view class="unread-tip-main">
          <view class="unread-tip-title">你有 {{ unread }} 条未读消息</view>
          <view class="unread-tip-sub">匹配结果、认领审批和核销进度都在这里提醒你</view>
        </view>
        <text class="unread-tip-arrow">查看 →</text>
      </view>

      <!-- 管理员移动端入口 -->
      <view v-if="isAdmin" class="mobile-admin-entry" @click="goAdmin">
        <view class="mobile-admin-icon">🛠️</view>
        <view class="mobile-admin-text">
          <text class="mobile-admin-title">后台管理</text>
          <text class="mobile-admin-desc">数据概览 · 审核 · 用户管理</text>
        </view>
        <text class="mobile-admin-arrow">→</text>
      </view>

      <!-- AI 找物 -->
      <view class="ai-card">
        <view class="ai-head">
          <view class="ai-avatar">🤖</view>
          <view class="ai-head-text">
            <view class="ai-title">问问 AI，帮你找物</view>
            <view class="ai-sub">用一句话描述丢失或捡到的东西，AI 会在全校记录里做语义比对</view>
          </view>
          <text class="ai-badge">DeepSeek 驱动</text>
        </view>
        <view class="ai-input-row">
          <input
            v-model="aiQuery"
            class="ai-input"
            maxlength="300"
            confirm-type="search"
            placeholder="例如：昨天在图书馆丢了一把黑色雨伞"
            placeholder-class="ai-ph"
            @confirm="askAi"
          />
          <view class="ai-btn" :class="{ loading: aiLoading }" @click="askAi">
            {{ aiLoading ? '思考中…' : '问问 AI' }}
          </view>
        </view>
        <view class="ai-examples">
          <text class="ai-example-label">试试：</text>
          <text v-for="q in aiExamples" :key="q" class="ai-example" @click="useAiExample(q)">
            {{ q }}
          </text>
        </view>
      </view>

      <!-- 类型切换 -->
      <view class="tabs">
        <view :class="['tab', type === 'lost' ? 'on' : '']" @click="switchType('lost')">
          😢 失物招领
          <text class="tab-count">{{ stats.lost }}</text>
        </view>
        <view :class="['tab', type === 'found' ? 'on' : '']" @click="switchType('found')">
          🙌 拾物待认领
          <text class="tab-count">{{ stats.found }}</text>
        </view>
      </view>

      <!-- 类别筛选 -->
      <view class="chips">
        <view
          v-for="c in categories"
          :key="c"
          :class="['chip', category === c ? 'on' : '']"
          @click="pickCategory(c)"
        >
          {{ c }}
        </view>
        <text v-if="keyword" class="keyword-pill" @click="clearKeyword">
          关键词：{{ keyword }} ×
        </text>
      </view>

      <!-- 物品卡片 -->
      <view v-if="loading" class="state">加载中…</view>

      <view v-else-if="rows.length" class="grid">
        <view v-for="it in rows" :key="it.id" class="card" @click="openDetail(it)">
          <view class="cover">
            <image
              v-if="it.imageUrl"
              :src="it.imageUrl"
              mode="aspectFill"
              class="cover-img"
              @error="onImgError(it)"
            />
            <view v-else class="cover-empty">
              <text class="cover-emoji">{{ categoryEmoji(it.category) }}</text>
              <text class="cover-hint">暂无图片</text>
            </view>
            <text :class="['badge', 's' + it.status]">{{ statusText(it.status) }}</text>
          </view>
          <view class="card-body">
            <view class="card-top">
              <text class="card-title">{{ it.title }}</text>
              <text class="card-cat">{{ it.category }}</text>
            </view>
            <view class="card-loc">📍 {{ it.location || '地点未填写' }}</view>
            <view class="card-bottom">
              <text class="card-time">{{ timeText(it) }}</text>
              <text class="card-link">查看详情 →</text>
            </view>
          </view>
        </view>
      </view>

      <view v-else class="state empty">
        <view class="empty-icon">🗂️</view>
        <view class="empty-title">没有找到相关记录</view>
        <view class="empty-sub">换个关键词，或者去发布一条{{ type === 'lost' ? '失物' : '拾物' }}信息</view>
        <view class="btn primary" @click="goPublish">去发布</view>
      </view>

      <!-- 分页 -->
      <view v-if="total > 0" class="pager">
        <text class="pager-info">共 {{ total }} 条，第 {{ page + 1 }} 页</text>
        <view class="btn ghost" :class="{ disabled: page === 0 }" @click="prevPage">上一页</view>
        <view class="btn ghost" :class="{ disabled: !hasNext }" @click="nextPage">下一页</view>
      </view>
    </view>

    <!-- 详情弹层 -->
    <view v-if="detail" class="overlay" @click="closeDetail">
      <view class="modal" @click.stop>
        <view class="modal-cover">
          <image
            v-if="detail.imageUrl"
            :src="detail.imageUrl"
            mode="aspectFill"
            class="modal-cover-img"
            @error="onImgError(detail)"
          />
          <view v-else class="cover-empty modal-cover-empty">
            <text class="cover-emoji">{{ categoryEmoji(detail.category) }}</text>
            <text class="cover-hint">暂无图片</text>
          </view>
          <text class="modal-close" @click="closeDetail">×</text>
          <text :class="['badge', 's' + detail.status]">{{ statusText(detail.status, detailType) }}</text>
        </view>

        <view class="modal-body">
          <view class="modal-title">{{ detail.title }}</view>
          <view class="modal-tags">
            <text class="tag">{{ detail.category }}</text>
            <text class="tag ghost">{{ detailType === 'lost' ? '寻物启事' : '拾物招领' }}</text>
            <text class="tag ghost">编号 #{{ detail.id }}</text>
          </view>

          <view class="modal-desc">{{ detail.description || '发布者暂未填写详细描述' }}</view>

          <view class="info">
            <view class="info-row">
              <text class="info-k">地点</text>
              <text class="info-v">{{ detail.location || '未填写' }}</text>
            </view>
            <view class="info-row">
              <text class="info-k">{{ detailType === 'lost' ? '丢失时间' : '拾获时间' }}</text>
              <text class="info-v">{{ timeText(detail, detailType) }}</text>
            </view>
            <view class="info-row">
              <text class="info-k">联系方式</text>
              <text class="info-v">{{ detail.contact || '未填写' }}</text>
            </view>
            <view class="info-row">
              <text class="info-k">发布时间</text>
              <text class="info-v">{{ detail.createTime }}</text>
            </view>
          </view>

          <view class="modal-actions">
            <view class="btn ghost" @click="closeDetail">关闭</view>
            <view v-if="detailType === 'lost'" class="btn primary" @click="goPublishFound">
              我捡到了，去登记
            </view>
            <view
              v-else-if="detail.status === 0"
              class="btn primary"
              :class="{ disabled: claimDone }"
              @click="startClaim"
            >
              {{ claimDone ? '认领申请已提交' : '我要认领' }}
            </view>
          </view>

          <!-- 认领面板 -->
          <view v-if="claimOpen" class="claim-panel">
            <view class="claim-title">选择你登记过的失物</view>
            <view class="claim-tip">认领申请会提交给拾主审核，通过后凭核销码线下领取</view>

            <view
              v-for="l in myLosts"
              :key="l.id"
              :class="['claim-item', claimLostId === l.id ? 'on' : '']"
              @click="claimLostId = l.id"
            >
              <view class="claim-item-main">
                <text class="claim-item-title">{{ l.title }}</text>
                <text class="claim-item-meta">{{ l.category }} · {{ l.location }} · {{ l.lostTime }}</text>
              </view>
              <text class="claim-radio">{{ claimLostId === l.id ? '●' : '○' }}</text>
            </view>

            <view v-if="!myLosts.length" class="claim-empty">
              你还没有登记过失物，先去发布一条失物信息再来认领
            </view>

            <input
              v-if="myLosts.length"
              v-model="claimDesc"
              class="claim-input"
              maxlength="200"
              placeholder="补充说明（选填），如：姓名、学号、物品特征"
              placeholder-class="search-ph"
            />

            <view class="claim-actions">
              <view class="btn ghost" @click="claimOpen = false">取消</view>
              <view v-if="!myLosts.length" class="btn primary" @click="goPublish">去发布失物</view>
              <view
                v-else
                class="btn primary"
                :class="{ disabled: submitting || !claimLostId }"
                @click="submitClaim"
              >
                {{ submitting ? '提交中…' : '提交认领申请' }}
              </view>
            </view>
          </view>
        </view>
      </view>
    </view>

    <!-- AI 结果弹层 -->
    <view v-if="aiOpen" class="overlay" @click="aiOpen = false">
      <view class="modal ai-modal" @click.stop>
        <view class="ai-modal-head">
          <view>
            <view class="ai-modal-title">🤖 AI 找物结果</view>
            <view class="ai-modal-sub">
              {{ aiSource === 'ai' ? 'DeepSeek 语义匹配 · 只检索待处理记录' : 'AI 暂不可用，已按关键词兜底匹配' }}
            </view>
          </view>
          <text class="modal-close ai-close" @click="aiOpen = false">×</text>
        </view>

        <view class="ai-reply">{{ aiReply }}</view>

        <view v-if="aiItems.length" class="ai-results">
          <view
            v-for="m in aiItems"
            :key="m.type + '-' + m.id"
            class="ai-result"
            @click="openAiItem(m)"
          >
            <image v-if="m.imageUrl" :src="m.imageUrl" class="ai-thumb" mode="aspectFill" />
            <view v-else class="ai-thumb-empty">{{ categoryEmoji(m.category) }}</view>
            <view class="ai-result-main">
              <view class="ai-result-top">
                <text class="ai-result-title">{{ m.title }}</text>
                <text class="ai-score">{{ percent(m.score) }}%</text>
              </view>
              <view class="ai-result-meta">
                {{ m.type === 'lost' ? '失物' : '拾物' }} · {{ m.category }} ·
                {{ m.location || '地点未填写' }}
              </view>
              <view v-if="m.reason" class="ai-result-reason">{{ m.reason }}</view>
            </view>
            <text class="ai-go">详情 →</text>
          </view>
        </view>
        <view v-else class="ai-empty">没有找到相似记录，换个描述试试，或者直接发布一条信息。</view>

        <view class="modal-actions">
          <view class="btn ghost" @click="aiOpen = false">关闭</view>
        </view>
      </view>
    </view>

    <mobile-tabbar active="home" />
  </view>
</template>

<script>
import { api, auth } from '@/utils/request.js'
import MobileTabBar from '@/components/mobile-tabbar/mobile-tabbar.vue'

const CATEGORIES = ['全部', '证件', '电子产品', '书籍', '钥匙', '运动器材', '其他']

export default {
  components: { MobileTabBar },
  data() {
    return {
      type: 'lost',
      categories: CATEGORIES,
      category: '全部',
      keywordInput: '',
      keyword: '',
      rows: [],
      total: 0,
      page: 0,
      size: 9,
      hasNext: false,
      loading: false,
      stats: { lost: 0, found: 0 },
      detail: null,
      detailType: 'lost',
      claimOpen: false,
      myLosts: [],
      claimLostId: null,
      claimDesc: '',
      submitting: false,
      claimedFoundIds: [],
      currentUser: null,
      unread: 0,
      unreadTimer: null,
      aiQuery: '',
      aiExamples: [
        '昨天在图书馆丢了一把黑色雨伞',
        '捡到一个白色无线耳机',
        '校园卡丢了，在三食堂附近'
      ],
      aiLoading: false,
      aiOpen: false,
      aiReply: '',
      aiSource: '',
      aiItems: []
    }
  },
  computed: {
    isAdmin() {
      return !!this.currentUser && this.currentUser.role === 1
    },
    claimDone() {
      if (!this.detail) return false
      return this.claimedFoundIds.indexOf(this.detail.id) > -1
    },
    unreadText() {
      return this.unread > 99 ? '99+' : String(this.unread)
    }
  },
  onLoad() {
    this.refreshUser()
    this.fetchList()
    this.loadStats()
    this.loadUnread()
    this.unreadTimer = setInterval(this.loadUnread, 30000)
  },
  onShow() {
    this.refreshUser()
    this.loadUnread()
  },
  onUnload() {
    if (this.unreadTimer) {
      clearInterval(this.unreadTimer)
      this.unreadTimer = null
    }
  },
  methods: {
    user() {
      return auth.user
    },
    refreshUser() {
      this.currentUser = auth.token ? auth.user : null
      if (!this.currentUser) this.unread = 0
    },
    async loadUnread() {
      if (!auth.token || !this.currentUser) {
        this.unread = 0
        return
      }
      try {
        const data = await api.unreadCount(this.currentUser.id, true)
        this.unread = (data && data.count) || 0
      } catch (e) {
        /* 静默失败，不打断首页浏览 */
      }
    },
    statusText(s, t) {
      if ((t || this.type) === 'lost') {
        return { 0: '待寻找', 1: '已匹配', 2: '已找到', 3: '已关闭' }[s] || '待寻找'
      }
      return { 0: '待认领', 1: '已匹配', 2: '已归还', 3: '已关闭' }[s] || '待认领'
    },
    timeText(it, t) {
      return (t || this.type) === 'lost' ? it.lostTime : it.foundTime
    },
    categoryEmoji(c) {
      return {
        证件: '🪪',
        电子产品: '🎧',
        书籍: '📚',
        钥匙: '🔑',
        运动器材: '🏸',
        衣物: '🧥',
        其他: '🎒'
      }[c] || '🔎'
    },
    onImgError(it) {
      it.imageUrl = ''
    },
    async fetchList() {
      this.loading = true
      try {
        const params = {
          page: this.page,
          size: this.size,
          keyword: this.keyword || undefined,
          category: this.category === '全部' ? undefined : this.category
        }
        const data =
          this.type === 'lost' ? await api.publicLost(params) : await api.publicFound(params)
        this.rows = data.content || []
        this.total = data.total || 0
        this.hasNext = !!data.hasNext
        this.page = data.page || 0
      } catch (e) {
        this.rows = []
        this.total = 0
        this.hasNext = false
      } finally {
        this.loading = false
      }
    },
    async loadStats() {
      try {
        const [lost, found] = await Promise.all([
          api.publicLost({ page: 0, size: 1 }),
          api.publicFound({ page: 0, size: 1 })
        ])
        this.stats = { lost: lost.total || 0, found: found.total || 0 }
      } catch (e) {
        /* 忽略，保持默认值 */
      }
    },
    switchType(type) {
      if (this.type === type) return
      this.type = type
      this.page = 0
      this.fetchList()
    },
    pickCategory(c) {
      if (this.category === c) return
      this.category = c
      this.page = 0
      this.fetchList()
    },
    doSearch() {
      this.keyword = (this.keywordInput || '').trim()
      this.page = 0
      this.fetchList()
    },
    clearKeyword() {
      this.keyword = ''
      this.keywordInput = ''
      this.page = 0
      this.fetchList()
    },
    prevPage() {
      if (this.page === 0) return
      this.page -= 1
      this.fetchList()
    },
    nextPage() {
      if (!this.hasNext) return
      this.page += 1
      this.fetchList()
    },
    percent(score) {
      const n = Number(score || 0)
      return Math.round(Math.max(0, Math.min(1, n)) * 100)
    },
    useAiExample(q) {
      this.aiQuery = q
      this.askAi()
    },
    async askAi() {
      if (this.aiLoading) return
      const query = (this.aiQuery || '').trim()
      if (!query) {
        uni.showToast({ title: '先描述一下丢失或捡到的物品', icon: 'none' })
        return
      }
      this.aiLoading = true
      try {
        const data = await api.aiSearch({ query })
        this.aiReply = (data && data.reply) || '已完成语义比对。'
        this.aiSource = (data && data.source) || 'rule'
        this.aiItems = (data && data.items) || []
        this.aiOpen = true
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.aiLoading = false
      }
    },
    async openAiItem(m) {
      try {
        const detail =
          m.type === 'lost' ? await api.lostDetail(m.id) : await api.foundDetail(m.id)
        this.aiOpen = false
        this.detailType = m.type
        this.detail = detail
        this.claimOpen = false
        this.claimLostId = null
        this.claimDesc = ''
      } catch (e) {
        /* 已统一提示 */
      }
    },
    openDetail(it) {
      this.detailType = this.type
      this.detail = it
      this.claimOpen = false
      this.claimLostId = null
      this.claimDesc = ''
    },
    closeDetail() {
      this.detail = null
      this.claimOpen = false
    },
    async startClaim() {
      if (this.claimDone || this.submitting) return
      const user = this.user()
      if (!auth.token || !user) {
        uni.showToast({ title: '请先登录后再认领', icon: 'none' })
        setTimeout(() => uni.navigateTo({ url: '/pages/login/login' }), 400)
        return
      }
      if (user.role === 1) {
        uni.showToast({ title: '管理员账号不能发起认领', icon: 'none' })
        return
      }
      if (this.detail && this.detail.userId === user.id) {
        uni.showToast({ title: '这是你发布的拾物，无需认领', icon: 'none' })
        return
      }
      if (!this.myLosts.length) {
        try {
          this.myLosts = (await api.myLost(user.id)) || []
        } catch (e) {
          this.myLosts = []
        }
      }
      if (!this.claimedFoundIds.length) {
        try {
          const claims = (await api.myClaims(user.id)) || []
          this.claimedFoundIds = claims
            .filter((c) => c.claimantId === user.id)
            .map((c) => c.foundId)
        } catch (e) {
          /* 忽略 */
        }
      }
      if (this.claimDone) {
        uni.showToast({ title: '你已提交过该物品的认领', icon: 'none' })
        return
      }
      this.claimOpen = true
    },
    async submitClaim() {
      if (this.submitting) return
      if (!this.claimLostId) {
        uni.showToast({ title: '请选择你丢失的物品', icon: 'none' })
        return
      }
      const user = this.user()
      this.submitting = true
      try {
        await api.applyClaim({
          lostId: this.claimLostId,
          foundId: this.detail.id,
          operatorId: user.id,
          claimDesc: (this.claimDesc || '').trim() || null
        })
        this.claimedFoundIds.push(this.detail.id)
        this.claimOpen = false
        this.claimDesc = ''
        uni.showToast({ title: '认领申请已提交，等待拾主审核', icon: 'none' })
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.submitting = false
      }
    },
    goHome() {
      uni.reLaunch({ url: '/pages/home/home' })
    },
    goPublish() {
      if (!auth.token || !auth.user) {
        uni.showToast({ title: '请先登录后再发布', icon: 'none' })
        uni.navigateTo({
          url: '/pages/login/login?redirect=' + encodeURIComponent('/pages/publish/publish')
        })
        return
      }
      uni.navigateTo({ url: '/pages/publish/publish' })
    },
    goPublishType(type) {
      if (!auth.token || !auth.user) {
        uni.showToast({ title: '请先登录后再发布', icon: 'none' })
        uni.navigateTo({
          url: '/pages/login/login?redirect=' + encodeURIComponent('/pages/publish/publish?type=' + type)
        })
        return
      }
      uni.navigateTo({ url: '/pages/publish/publish?type=' + type })
    },
    goPublishFound() {
      this.closeDetail()
      uni.navigateTo({ url: '/pages/publish/publish?type=found' })
    },
    goMy() {
      if (!auth.token) {
        uni.navigateTo({ url: '/pages/login/login' })
        return
      }
      uni.navigateTo({ url: '/pages/my/my' })
    },
    goMyNotice() {
      if (!auth.token) {
        uni.navigateTo({ url: '/pages/login/login' })
        return
      }
      uni.navigateTo({ url: '/pages/my/my?tab=notice' })
    },
    goDashboard() {
      uni.navigateTo({ url: '/pages/dashboard/dashboard' })
    },
    goLogin() {
      uni.navigateTo({ url: '/pages/login/login' })
    },
    goAdmin() {
      uni.navigateTo({ url: '/pages/admin/admin' })
    },
    logout() {
      uni.showModal({
        title: '退出登录',
        content: '确定要退出当前账号吗？',
        success: (res) => {
          if (!res.confirm) return
          if (auth.token) api.logout().catch(() => {})
          auth.logout()
          this.currentUser = null
          this.unread = 0
          uni.showToast({ title: '已退出登录', icon: 'none' })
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
  background: #f5f7fb;
}

/* ===== 顶栏 ===== */
.topbar {
  display: flex; align-items: center; justify-content: space-between;
  height: 64px;
  padding: 0 40px;
  background: #ffffff;
  border-bottom: 1px solid #eaeef6;
}
.brand { display: flex; align-items: center; cursor: pointer; }
.brand-icon { font-size: 20px; margin-right: 8px; }
.brand-name { font-size: 19px; font-weight: 700; color: #1f2430; letter-spacing: 1px; }
.brand-tag {
  margin-left: 10px;
  padding: 2px 8px;
  font-size: 11px;
  color: #2f6fed;
  background: #eef4ff;
  border: 1px solid #d8e6ff;
  border-radius: 4px;
}
.nav { display: flex; align-items: center; }
.nav-link {
  margin-left: 22px;
  font-size: 13px;
  color: #6b7280;
  cursor: pointer;
}
.nav-link:hover { color: #2f6fed; }
.nav-link.on { color: #2f6fed; font-weight: 600; }
.nav-msg-link { display: inline-flex; align-items: center; }
.nav-badge {
  display: inline-block;
  min-width: 17px;
  height: 17px;
  margin-left: 5px;
  padding: 0 5px;
  box-sizing: border-box;
  font-size: 10px;
  line-height: 17px;
  font-weight: 600;
  text-align: center;
  color: #ffffff;
  background: #e5484d;
  border-radius: 9px;
}
.nav-bell { display: none; }
.nav-auth { display: flex; align-items: center; margin-left: 20px; }
.login-btn {
  height: 34px;
  padding: 0 18px;
  display: flex; align-items: center;
  font-size: 13px; color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  border-radius: 17px;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(47, 111, 237, 0.25);
}
.nav-user { font-size: 13px; color: #1f2430; cursor: pointer; }
.nav-logout { margin-left: 12px; font-size: 12px; color: #98a1b3; cursor: pointer; }
.nav-logout:hover { color: #e5484d; }

/* ===== 头图 ===== */
.hero {
  background: radial-gradient(circle at 18% 20%, rgba(47, 111, 237, 0.55), transparent 46%),
    radial-gradient(circle at 82% 0%, rgba(0, 212, 255, 0.35), transparent 42%),
    linear-gradient(135deg, #0f1b2d 0%, #16294a 100%);
}
.hero-inner {
  max-width: 1080px;
  margin: 0 auto;
  padding: 42px 20px 40px;
  text-align: center;
}
.hero-title {
  font-size: 30px;
  font-weight: 700;
  color: #ffffff;
  letter-spacing: 2px;
}
.hero-sub {
  margin-top: 10px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.66);
}
.search {
  display: flex; align-items: center;
  max-width: 680px;
  height: 52px;
  margin: 24px auto 0;
  padding: 0 6px 0 18px;
  background: rgba(255, 255, 255, 0.96);
  border-radius: 26px;
  box-shadow: 0 10px 30px rgba(8, 18, 36, 0.35);
}
.search-icon { font-size: 16px; margin-right: 10px; }
.search-input { flex: 1; height: 100%; font-size: 14px; color: #1f2430; }
.search-ph { color: #a2aabc; }
.search-btn {
  height: 40px;
  padding: 0 24px;
  display: flex; align-items: center;
  font-size: 14px; color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  border-radius: 20px;
  cursor: pointer;
}
.hero-stats {
  margin-top: 18px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
}
.stat-num { font-size: 20px; font-weight: 700; color: #ffffff; margin-right: 6px; }
.stat-dot { margin: 0 12px; color: rgba(255, 255, 255, 0.4); }

/* ===== 内容区 ===== */
.wrap { max-width: 1080px; margin: 0 auto; padding: 22px 20px 0; }

/* ===== 未读消息提示 ===== */
.unread-tip {
  display: flex;
  align-items: center;
  margin-bottom: 14px;
  padding: 12px 16px;
  background: linear-gradient(90deg, #fff8eb, #fffdf8);
  border: 1px solid #fde7bf;
  border-radius: 12px;
  cursor: pointer;
  box-shadow: 0 4px 14px rgba(180, 120, 0, 0.06);
}
.unread-tip:active { opacity: 0.9; }
.unread-tip-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  margin-right: 12px;
  font-size: 18px;
  background: #fff1d6;
  border: 1px solid #fbe1b2;
  border-radius: 10px;
  flex-shrink: 0;
}
.unread-tip-main { flex: 1; min-width: 0; }
.unread-tip-title { font-size: 14px; font-weight: 600; color: #8a5a00; }
.unread-tip-sub { margin-top: 2px; font-size: 12px; color: #9a7b45; }
.unread-tip-arrow { margin-left: 10px; font-size: 12px; color: #b7791f; white-space: nowrap; }

/* ===== AI 找物 ===== */
.ai-card {
  margin-bottom: 18px;
  padding: 20px 22px;
  background: linear-gradient(120deg, #f2f7ff 0%, #eef3ff 45%, #f7f4ff 100%);
  border: 1px solid #dbe6fb;
  border-radius: 16px;
}
.ai-head { display: flex; align-items: center; }
.ai-avatar {
  width: 44px; height: 44px;
  display: flex; align-items: center; justify-content: center;
  font-size: 24px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(47, 111, 237, 0.12);
  flex-shrink: 0;
}
.ai-head-text { flex: 1; min-width: 0; margin-left: 12px; }
.ai-title { font-size: 16px; font-weight: 700; color: #1f2430; }
.ai-sub { margin-top: 3px; font-size: 12px; color: #7b8496; }
.ai-badge {
  padding: 3px 10px;
  font-size: 11px;
  color: #2f6fed;
  background: #ffffff;
  border: 1px solid #d8e6ff;
  border-radius: 10px;
  white-space: nowrap;
  flex-shrink: 0;
}
.ai-input-row { display: flex; margin-top: 14px; }
.ai-input {
  flex: 1;
  height: 44px;
  padding: 0 16px;
  font-size: 14px;
  color: #1f2430;
  background: #ffffff;
  border: 1px solid #dbe6fb;
  border-radius: 10px;
  box-sizing: border-box;
}
.ai-ph { color: #a2aabc; }
.ai-btn {
  margin-left: 10px;
  padding: 0 22px;
  height: 44px;
  display: flex; align-items: center; justify-content: center;
  font-size: 14px; color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  border-radius: 10px;
  cursor: pointer;
  white-space: nowrap;
  flex-shrink: 0;
}
.ai-btn.loading { opacity: 0.7; pointer-events: none; }
.ai-examples { display: flex; flex-wrap: wrap; align-items: center; margin-top: 10px; }
.ai-example-label { font-size: 12px; color: #98a1b3; }
.ai-example {
  margin: 4px 8px 0 0;
  padding: 4px 10px;
  font-size: 12px;
  color: #4b5563;
  background: rgba(255, 255, 255, 0.85);
  border: 1px dashed #cfdcf5;
  border-radius: 14px;
  cursor: pointer;
}
.ai-example:hover { color: #2f6fed; border-color: #7ea9f5; }

.tabs { display: flex; margin-bottom: 14px; }
.tab {
  height: 50px;
  margin-right: 12px;
  padding: 0 26px;
  display: flex; align-items: center;
  font-size: 15px;
  color: #5b6474;
  background: #ffffff;
  border: 1px solid #eaeef6;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.18s;
}
.tab:hover { border-color: #b9cdf5; }
.tab.on {
  color: #2f6fed;
  background: #f2f7ff;
  border-color: #7ea9f5;
  font-weight: 600;
}
.tab-count {
  margin-left: 8px;
  padding: 0 8px;
  font-size: 12px;
  line-height: 20px;
  color: #2f6fed;
  background: #e6efff;
  border-radius: 10px;
}

.chips { display: flex; flex-wrap: wrap; align-items: center; margin-bottom: 18px; }
.chip {
  padding: 6px 18px;
  margin: 0 10px 8px 0;
  font-size: 13px;
  color: #4b5563;
  background: #ffffff;
  border: 1px solid #e6eaf3;
  border-radius: 18px;
  cursor: pointer;
  transition: all 0.18s;
}
.chip:hover { border-color: #b9cdf5; }
.chip.on {
  color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  border-color: #2f6fed;
}
.keyword-pill {
  margin: 0 0 8px 4px;
  padding: 6px 14px;
  font-size: 12px;
  color: #2f6fed;
  background: #eef4ff;
  border: 1px dashed #b9cdf5;
  border-radius: 16px;
  cursor: pointer;
}

/* ===== 卡片 ===== */
.grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  grid-gap: 18px;
}
.card {
  background: #ffffff;
  border: 1px solid #eaeef6;
  border-radius: 14px;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.18s, box-shadow 0.18s;
}
.card:hover {
  transform: translateY(-3px);
  box-shadow: 0 14px 32px rgba(31, 36, 48, 0.12);
}
.cover { position: relative; height: 168px; background: #eef2f9; }
.cover-img { width: 100%; height: 100%; display: block; }
.cover-empty {
  width: 100%; height: 100%;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #eef3ff, #e6ecfa);
}
.cover-emoji { font-size: 46px; }
.cover-hint { margin-top: 8px; font-size: 12px; color: #98a1b3; }
.badge {
  position: absolute; top: 12px; right: 12px;
  padding: 3px 10px;
  font-size: 11px;
  border-radius: 10px;
  background: rgba(47, 111, 237, 0.92);
  color: #ffffff;
}
.badge.s1 { background: rgba(245, 158, 11, 0.94); }
.badge.s2 { background: rgba(16, 185, 129, 0.94); }
.badge.s3 { background: rgba(107, 114, 128, 0.9); }

.card-body { padding: 14px 16px 16px; }
.card-top { display: flex; align-items: center; justify-content: space-between; }
.card-title {
  flex: 1;
  font-size: 16px; font-weight: 600; color: #1f2430;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.card-cat {
  margin-left: 8px;
  padding: 2px 8px;
  font-size: 11px;
  color: #2f6fed;
  background: #eef4ff;
  border-radius: 4px;
  flex-shrink: 0;
}
.card-loc {
  margin-top: 10px;
  font-size: 12px;
  color: #7b8496;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.card-bottom {
  display: flex; align-items: center; justify-content: space-between;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed #eef1f7;
}
.card-time { font-size: 11px; color: #a2aabc; }
.card-link { font-size: 12px; color: #2f6fed; }

/* ===== 状态 ===== */
.state {
  padding: 70px 0;
  text-align: center;
  color: #98a1b3;
  font-size: 14px;
}
.empty-icon { font-size: 44px; }
.empty-title { margin-top: 14px; font-size: 16px; color: #4b5563; font-weight: 600; }
.empty-sub { margin-top: 8px; font-size: 13px; color: #98a1b3; }

.btn {
  display: inline-flex; align-items: center; justify-content: center;
  height: 38px;
  padding: 0 20px;
  font-size: 13px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.18s;
}
.btn.primary {
  color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  box-shadow: 0 4px 12px rgba(47, 111, 237, 0.28);
}
.btn.ghost {
  color: #4b5563;
  background: #ffffff;
  border: 1px solid #e2e8f2;
}
.btn.ghost:hover { border-color: #b9cdf5; color: #2f6fed; }
.btn.disabled { opacity: 0.5; pointer-events: none; }
.empty .btn { margin-top: 18px; }

/* ===== 分页 ===== */
.pager {
  display: flex; align-items: center; justify-content: flex-end;
  margin-top: 20px;
}
.pager-info { margin-right: 14px; font-size: 12px; color: #8b93a7; }
.pager .btn { margin-left: 10px; }

/* ===== 详情弹层 ===== */
.overlay {
  position: fixed; left: 0; right: 0; top: 0; bottom: 0;
  z-index: 99;
  display: flex; align-items: flex-start; justify-content: center;
  padding: 40px 16px;
  background: rgba(15, 27, 45, 0.55);
  overflow-y: auto;
}
.modal {
  width: 100%;
  max-width: 640px;
  background: #ffffff;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 24px 60px rgba(8, 18, 36, 0.35);
}
.modal-cover { position: relative; height: 280px; background: #eef2f9; }
.modal-cover-img { width: 100%; height: 100%; display: block; }
.modal-cover-empty { height: 100%; }
.modal-close {
  position: absolute; top: 14px; right: 16px;
  width: 32px; height: 32px;
  display: flex; align-items: center; justify-content: center;
  font-size: 20px;
  color: #ffffff;
  background: rgba(15, 27, 45, 0.45);
  border-radius: 50%;
  cursor: pointer;
}
.modal-cover .badge { left: 16px; right: auto; }
.modal-body { padding: 22px 26px 26px; }
.modal-title { font-size: 22px; font-weight: 700; color: #1f2430; }
.modal-tags { display: flex; flex-wrap: wrap; margin-top: 10px; }
.tag {
  margin: 0 8px 8px 0;
  padding: 3px 10px;
  font-size: 12px;
  color: #2f6fed;
  background: #eef4ff;
  border-radius: 4px;
}
.tag.ghost { color: #7b8496; background: #f5f7fb; }
.modal-desc {
  margin-top: 14px;
  padding: 14px 16px;
  font-size: 14px;
  line-height: 1.7;
  color: #4b5563;
  background: #f8fafd;
  border-radius: 10px;
  white-space: pre-wrap;
}
.info { margin-top: 16px; }
.info-row {
  display: flex;
  padding: 8px 0;
  font-size: 13px;
  border-bottom: 1px dashed #eef1f7;
}
.info-row:last-child { border-bottom: none; }
.info-k { width: 82px; flex-shrink: 0; color: #98a1b3; }
.info-v { flex: 1; color: #1f2430; word-break: break-all; }
.modal-actions {
  display: flex; justify-content: flex-end;
  margin-top: 20px;
}
.modal-actions .btn { margin-left: 10px; }

/* ===== 认领面板 ===== */
.claim-panel {
  margin-top: 16px;
  padding: 16px 18px;
  background: #f8fafd;
  border: 1px solid #e6ecfa;
  border-radius: 12px;
}
.claim-title { font-size: 14px; font-weight: 600; color: #1f2430; }
.claim-tip { margin-top: 4px; font-size: 12px; color: #98a1b3; }
.claim-item {
  display: flex; align-items: center;
  margin-top: 10px;
  padding: 10px 12px;
  background: #ffffff;
  border: 1px solid #e6eaf3;
  border-radius: 10px;
  cursor: pointer;
}
.claim-item.on { border-color: #2f6fed; background: #f2f7ff; }
.claim-item-main { flex: 1; min-width: 0; }
.claim-item-title { font-size: 14px; color: #1f2430; font-weight: 600; }
.claim-item-meta {
  margin-top: 3px;
  font-size: 12px;
  color: #98a1b3;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.claim-radio { margin-left: 12px; color: #2f6fed; font-size: 16px; }
.claim-empty {
  margin-top: 12px;
  padding: 12px;
  font-size: 13px;
  color: #7b8496;
  background: #ffffff;
  border: 1px dashed #dfe6f2;
  border-radius: 10px;
}
.claim-input {
  height: 40px;
  margin-top: 12px;
  padding: 0 12px;
  font-size: 13px;
  background: #ffffff;
  border: 1px solid #e6eaf3;
  border-radius: 10px;
}
.claim-actions { display: flex; justify-content: flex-end; margin-top: 14px; }
.claim-actions .btn { margin-left: 10px; }

/* ===== AI 结果弹层 ===== */
.ai-modal { max-width: 680px; padding: 22px 26px 24px; }
.ai-modal-head { display: flex; align-items: flex-start; justify-content: space-between; }
.ai-modal-title { font-size: 18px; font-weight: 700; color: #1f2430; }
.ai-modal-sub { margin-top: 4px; font-size: 12px; color: #98a1b3; }
.ai-close {
  position: static;
  width: 30px; height: 30px;
  color: #7b8496;
  background: #f2f5fa;
  flex-shrink: 0;
}
.ai-close:hover { color: #1f2430; }
.ai-reply {
  margin-top: 14px;
  padding: 14px 16px;
  font-size: 14px;
  line-height: 1.7;
  color: #3c4658;
  background: #f2f7ff;
  border-left: 3px solid #2f6fed;
  border-radius: 8px;
}
.ai-results { margin-top: 14px; }
.ai-result {
  display: flex; align-items: center;
  padding: 12px;
  margin-bottom: 10px;
  background: #ffffff;
  border: 1px solid #eaeef6;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.18s;
}
.ai-result:hover {
  border-color: #7ea9f5;
  box-shadow: 0 8px 22px rgba(47, 111, 237, 0.12);
  transform: translateY(-1px);
}
.ai-thumb {
  width: 64px; height: 64px;
  border-radius: 10px;
  background: #eef2f9;
  flex-shrink: 0;
}
.ai-thumb-empty {
  width: 64px; height: 64px;
  display: flex; align-items: center; justify-content: center;
  font-size: 26px;
  background: linear-gradient(135deg, #eef3ff, #e6ecfa);
  border-radius: 10px;
  flex-shrink: 0;
}
.ai-result-main { flex: 1; min-width: 0; margin-left: 12px; }
.ai-result-top { display: flex; align-items: center; }
.ai-result-title {
  font-size: 15px; font-weight: 600; color: #1f2430;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.ai-score {
  margin-left: 8px;
  padding: 1px 8px;
  font-size: 11px;
  color: #e07b00;
  background: #fff5e6;
  border-radius: 8px;
  flex-shrink: 0;
}
.ai-result-meta {
  margin-top: 4px;
  font-size: 12px;
  color: #98a1b3;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.ai-result-reason {
  margin-top: 4px;
  font-size: 12px;
  color: #5b6474;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.ai-go { margin-left: 10px; font-size: 12px; color: #2f6fed; flex-shrink: 0; }
.ai-empty {
  margin-top: 14px;
  padding: 22px;
  font-size: 13px;
  color: #98a1b3;
  text-align: center;
  background: #f8fafd;
  border: 1px dashed #dfe6f2;
  border-radius: 10px;
}

/* ===== 响应式 ===== */
@media (max-width: 900px) {
  .topbar { padding: 0 18px; }
  .nav-link { margin-left: 14px; }
  .grid { grid-template-columns: repeat(2, 1fr); }
  .hero-title { font-size: 24px; }
}
@media (max-width: 640px) {
  .nav { display: none; }
  .nav-auth { margin-left: auto; }
  .grid { grid-template-columns: 1fr; }
  .hero-inner { padding: 30px 18px; }
  .search { height: 46px; }
  .modal-cover { height: 200px; }
  .modal-body { padding: 18px 18px 22px; }
  .overlay { padding: 16px 10px; }
  .ai-card { padding: 16px; }
  .ai-badge { display: none; }
  .ai-input-row { flex-direction: column; }
  .ai-btn { margin: 10px 0 0; }
  .ai-modal { padding: 18px 16px 20px; }
}

/* ===== 移动端 UI ===== */
.mobile-quick { display: none; }
.mobile-admin-entry { display: none; }

@media (max-width: 640px) {
  .page { padding-bottom: calc(84px + env(safe-area-inset-bottom)); }

  .topbar {
    position: sticky;
    top: 0;
    z-index: 20;
    height: 56px;
    padding: 0 14px;
  }
  .brand-icon { margin-right: 6px; font-size: 18px; }
  .brand-name { font-size: 16px; letter-spacing: 0; }
  .brand-tag { display: none; }
  .nav { display: none; }
  .nav-auth { margin-left: auto; }
  .nav-bell {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 30px;
    height: 30px;
    margin-right: 6px;
    font-size: 16px;
    background: #f5f7fb;
    border: 1px solid #eaeef6;
    border-radius: 50%;
    flex-shrink: 0;
  }
  .nav-bell-badge {
    position: absolute;
    top: -4px;
    right: -4px;
    min-width: 16px;
    height: 16px;
    padding: 0 4px;
    box-sizing: border-box;
    font-size: 9px;
    line-height: 16px;
    font-weight: 600;
    text-align: center;
    color: #ffffff;
    background: #e5484d;
    border: 1px solid #ffffff;
    border-radius: 8px;
  }
  .login-btn { height: 30px; padding: 0 12px; font-size: 12px; border-radius: 15px; }
  .nav-user {
    max-width: 96px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 12px;
  }
  .nav-logout { margin-left: 8px; font-size: 11px; }

  .hero-inner { padding: 24px 14px 22px; text-align: left; }
  .hero-title { font-size: 23px; letter-spacing: 1px; }
  .hero-sub { margin-top: 6px; font-size: 11.5px; line-height: 1.55; }
  .search { height: 44px; margin-top: 16px; padding: 0 5px 0 14px; border-radius: 22px; }
  .search-input { font-size: 12.5px; }
  .search-btn { height: 34px; padding: 0 14px; font-size: 12px; border-radius: 17px; }
  .hero-stats { margin-top: 12px; font-size: 11px; text-align: left; }
  .stat-num { font-size: 16px; }
  .stat-dot { margin: 0 8px; }

  .wrap { padding: 14px 12px 0; }

  .unread-tip { margin-bottom: 10px; padding: 11px 12px; border-radius: 12px; }
  .unread-tip-icon { width: 32px; height: 32px; margin-right: 9px; font-size: 16px; border-radius: 9px; }
  .unread-tip-title { font-size: 13px; }
  .unread-tip-sub { font-size: 10.5px; line-height: 1.45; }
  .unread-tip-arrow { margin-left: 6px; font-size: 11px; }

  .mobile-quick {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 8px;
    margin-bottom: 12px;
  }
  .quick-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 68px;
    background: #ffffff;
    border: 1px solid #eaeef6;
    border-radius: 14px;
    box-shadow: 0 4px 14px rgba(31, 36, 48, 0.04);
  }
  .quick-icon { font-size: 20px; line-height: 1; }
  .quick-label { margin-top: 5px; font-size: 10px; color: #5b6474; }

  .mobile-admin-entry {
    display: flex;
    align-items: center;
    margin-bottom: 12px;
    padding: 12px 14px;
    color: #ffffff;
    background: linear-gradient(135deg, #1f4fa8 0%, #2f6fed 58%, #4b8bff 100%);
    border-radius: 14px;
    box-shadow: 0 8px 22px rgba(47, 111, 237, 0.24);
  }
  .mobile-admin-entry:active { opacity: 0.9; }
  .mobile-admin-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 38px;
    height: 38px;
    margin-right: 10px;
    font-size: 20px;
    background: rgba(255, 255, 255, 0.18);
    border: 1px solid rgba(255, 255, 255, 0.24);
    border-radius: 11px;
  }
  .mobile-admin-text { display: flex; flex-direction: column; min-width: 0; }
  .mobile-admin-title { font-size: 14px; font-weight: 600; letter-spacing: 0.5px; }
  .mobile-admin-desc { margin-top: 2px; font-size: 10.5px; color: rgba(255, 255, 255, 0.72); }
  .mobile-admin-arrow { margin-left: auto; font-size: 18px; color: rgba(255, 255, 255, 0.82); }

  .ai-card { padding: 14px; border-radius: 14px; }
  .ai-head { align-items: flex-start; }
  .ai-avatar { width: 38px; height: 38px; font-size: 20px; border-radius: 10px; }
  .ai-head-text { margin-left: 10px; }
  .ai-title { font-size: 14px; }
  .ai-sub { font-size: 11px; line-height: 1.45; }
  .ai-badge { display: none; }
  .ai-input-row { flex-direction: column; margin-top: 10px; }
  .ai-input { height: 42px; font-size: 13px; }
  .ai-btn { height: 42px; margin: 8px 0 0; }
  .ai-examples {
    margin-top: 8px;
    flex-wrap: nowrap;
    overflow-x: auto;
    padding-bottom: 2px;
  }
  .ai-example { flex-shrink: 0; }

  .tabs { gap: 8px; margin-bottom: 10px; }
  .tab {
    flex: 1;
    height: 44px;
    margin-right: 0;
    padding: 0 12px;
    justify-content: center;
    font-size: 13px;
    border-radius: 10px;
  }
  .chips {
    flex-wrap: nowrap;
    overflow-x: auto;
    margin-bottom: 12px;
    padding-bottom: 2px;
  }
  .chip { flex-shrink: 0; margin-bottom: 0; padding: 5px 14px; font-size: 12px; }
  .keyword-pill { flex-shrink: 0; }

  .grid { grid-template-columns: 1fr; gap: 10px; }
  .card { display: flex; align-items: stretch; }
  .cover { width: 112px; height: 112px; flex-shrink: 0; }
  .cover-emoji { font-size: 34px; }
  .cover-hint { margin-top: 5px; font-size: 10px; }
  .badge { top: 8px; right: 8px; padding: 2px 7px; font-size: 10px; }
  .card-body {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-width: 0;
    padding: 10px 12px;
  }
  .card-top { align-items: flex-start; }
  .card-title { font-size: 14px; }
  .card-cat { margin-left: 6px; padding: 1px 6px; font-size: 10px; }
  .card-loc { margin-top: 6px; font-size: 11px; }
  .card-bottom { margin-top: auto; padding-top: 7px; }
  .card-time { font-size: 10px; }
  .card-link { font-size: 11px; }

  .state { padding: 48px 0; }
  .pager { flex-wrap: wrap; justify-content: center; gap: 8px; margin-top: 14px; }
  .pager-info { width: 100%; margin-right: 0; text-align: center; }
  .pager .btn { margin-left: 0; }

  .overlay { padding: 0; align-items: flex-end; }
  .modal {
    max-width: 100%;
    max-height: 92vh;
    border-radius: 18px 18px 0 0;
    overflow-y: auto;
  }
  .modal-cover { height: 210px; }
  .modal-body { padding: 16px 16px 22px; }
  .modal-title { font-size: 19px; }
  .modal-actions {
    position: sticky;
    bottom: 0;
    padding: 10px 0 0;
    background: #ffffff;
  }
  .modal-actions .btn { flex: 1; margin-left: 8px; }
  .modal-actions .btn:first-child { margin-left: 0; }

  .ai-modal {
    max-width: 100%;
    max-height: 92vh;
    padding: 18px 16px 22px;
    border-radius: 18px 18px 0 0;
    overflow-y: auto;
  }
  .ai-result { align-items: flex-start; }
  .ai-thumb, .ai-thumb-empty { width: 52px; height: 52px; border-radius: 8px; }
  .ai-result-title { font-size: 13px; }
  .ai-result-meta, .ai-result-reason { font-size: 11px; }
  .ai-score { font-size: 10px; }
  .ai-go { display: none; }
}
</style>
