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
        <text class="nav-link" @click="goDashboard">数据大屏</text>
        <text class="nav-link" @click="goLogin">后台管理</text>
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
          <text :class="['badge', 's' + detail.status]">{{ statusText(detail.status) }}</text>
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
              <text class="info-v">{{ timeText(detail) }}</text>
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
  </view>
</template>

<script>
import { api, auth } from '@/utils/request.js'

const CATEGORIES = ['全部', '证件', '电子产品', '书籍', '钥匙', '运动器材', '其他']

export default {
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
      claimedFoundIds: []
    }
  },
  computed: {
    claimDone() {
      if (!this.detail) return false
      return this.claimedFoundIds.indexOf(this.detail.id) > -1
    }
  },
  onLoad() {
    this.fetchList()
    this.loadStats()
  },
  methods: {
    user() {
      return auth.user
    },
    statusText(s) {
      if (this.type === 'lost') {
        return { 0: '待寻找', 1: '已匹配', 2: '已找到', 3: '已关闭' }[s] || '待寻找'
      }
      return { 0: '待认领', 1: '已匹配', 2: '已归还', 3: '已关闭' }[s] || '待认领'
    },
    timeText(it) {
      return this.type === 'lost' ? it.lostTime : it.foundTime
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
      uni.navigateTo({ url: '/pages/publish/publish' })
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
    goDashboard() {
      uni.navigateTo({ url: '/pages/dashboard/dashboard' })
    },
    goLogin() {
      uni.navigateTo({ url: '/pages/login/login' })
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
  margin-top: 24px;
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

/* ===== 响应式 ===== */
@media (max-width: 900px) {
  .topbar { padding: 0 18px; }
  .nav-link { margin-left: 14px; }
  .grid { grid-template-columns: repeat(2, 1fr); }
  .hero-title { font-size: 24px; }
}
@media (max-width: 640px) {
  .nav { display: none; }
  .grid { grid-template-columns: 1fr; }
  .hero-inner { padding: 30px 18px; }
  .search { height: 46px; }
  .modal-cover { height: 200px; }
  .modal-body { padding: 18px 18px 22px; }
  .overlay { padding: 16px 10px; }
}
</style>
