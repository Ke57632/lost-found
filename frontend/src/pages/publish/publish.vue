<template>
  <view class="page">
    <view class="topbar">
      <view class="topbar-left">
        <view class="back-btn" @click="goBack">← 返回</view>
        <view class="brand">
          <text class="brand-icon">🔍</text>
          <text class="brand-name">校园失物招领</text>
          <text class="brand-tag">学生端</text>
        </view>
      </view>
      <view class="nav">
        <text class="nav-link" @click="goHome">首页</text>
        <text class="nav-link" @click="goMy">我的</text>
        <text class="nav-link" @click="goDashboard">数据大屏</text>
        <text v-if="isAdmin" class="nav-link" @click="goAdmin">后台管理</text>
      </view>
    </view>

    <view class="wrap">
      <!-- 当前账号 -->
      <view class="card identity">
        <view class="card-title">当前账号</view>
        <view v-if="currentUser" class="account">
          <view class="avatar">{{ (currentUser.nickname || currentUser.username || '?').slice(0, 1) }}</view>
          <view class="account-main">
            <view class="account-name">{{ currentUser.nickname || currentUser.username }}</view>
            <view class="account-meta">
              @{{ currentUser.username }} · {{ isAdmin ? '管理员' : '学生用户' }}
            </view>
          </view>
          <text class="account-link" @click="goMy">个人中心 →</text>
        </view>
        <view v-else class="account-empty">
          未登录，请先 <text class="account-link" @click="goLogin">登录</text> 后再发布
        </view>
        <view class="tip">发布与认领都会记录在当前登录账号下，无需再手动选择身份</view>
      </view>

      <!-- 类型切换 -->
      <view class="tabs">
        <view :class="['tab', type === 'lost' ? 'on' : '']" @click="switchType('lost')">
          😢 我丢了东西
        </view>
        <view :class="['tab', type === 'found' ? 'on' : '']" @click="switchType('found')">
          🙌 我捡到东西
        </view>
      </view>

      <!-- 发布结果 -->
      <view v-if="result" class="card result">
        <view class="ok">✅ 发布成功</view>
        <view class="res-sub">
          《{{ result.title }}》已进入平台，记录编号 #{{ result.id }}
        </view>

        <view v-if="matching" class="matching">
          <view class="pulse"></view>
          <text>AI 正在语义比对全库记录…（{{ pollCount }}/8）</text>
        </view>

        <view v-else-if="matches.length" class="match-list">
          <view class="match-head">
            为你匹配到 {{ matches.length }} 条{{ type === 'lost' ? '拾物' : '失物' }}记录
          </view>
          <view v-for="m in matches" :key="m.id" class="match">
            <view class="m-top">
              <text class="m-title">{{ m.title }}</text>
              <text class="m-score">{{ m.score }}%</text>
            </view>
            <view class="m-meta">{{ m.category }} · {{ m.location }} · {{ m.time }}</view>
            <view v-if="m.reason" class="m-reason">{{ m.reason }}</view>
            <text :class="['m-tag', m.matchType === 1 ? 'ai' : 'rule']">
              {{ m.matchType === 1 ? 'AI 语义匹配' : '规则兜底' }}
            </text>

            <view v-if="type === 'lost'" class="m-actions">
              <view
                v-if="m.claimApplied"
                class="claim-btn done"
              >
                ✓ 认领申请已提交
              </view>
              <view
                v-else
                class="claim-btn"
                :class="{ loading: claimingId === m.id }"
                @click="applyClaim(m)"
              >
                {{ claimingId === m.id ? '提交中…' : '发起认领' }}
              </view>
            </view>
          </view>
        </view>

        <view v-else-if="!matching" class="no-match">
          暂未匹配到相似记录，已进入待匹配库。管理员确认匹配后会通知你。
        </view>

        <view class="res-actions">
          <view class="btn ghost" @click="reset">再发一条</view>
          <view class="btn" @click="scrollMine">查看我的发布</view>
          <view v-if="loggedIn" class="btn ghost" @click="goMy">我的认领 / 消息</view>
        </view>
      </view>

      <!-- 表单 -->
      <view v-else class="card form">
        <view class="form-row">
          <view class="label">物品名称 <text class="req">*</text></view>
          <input
            v-model="form.title"
            class="input"
            maxlength="100"
            :placeholder="type === 'lost' ? '如：黑色雨伞 / 校园一卡通' : '如：一串钥匙 / 白色耳机'"
            placeholder-class="ph"
          />
        </view>

        <view class="form-row">
          <view class="label">物品类别 <text class="req">*</text></view>
          <view class="chips">
            <view
              v-for="c in categories"
              :key="c"
              :class="['chip', form.category === c ? 'on' : '']"
              @click="form.category = c"
            >
              {{ c }}
            </view>
          </view>
        </view>

        <view class="form-row two">
          <view class="col">
            <view class="label">{{ type === 'lost' ? '丢失' : '捡到' }}地点 <text class="req">*</text></view>
            <input
              v-model="form.location"
              class="input"
              maxlength="100"
              placeholder="如：图书馆三楼自习区"
              placeholder-class="ph"
            />
          </view>
          <view class="col">
            <view class="label">{{ type === 'lost' ? '丢失' : '捡到' }}时间</view>
            <view class="time-row">
              <picker mode="date" :value="date" @change="onDate">
                <view class="picker">{{ date }}</view>
              </picker>
              <picker mode="time" :value="time" @change="onTime">
                <view class="picker">{{ time }}</view>
              </picker>
            </view>
          </view>
        </view>

        <view class="form-row">
          <view class="label">详细描述</view>
          <textarea
            v-model="form.description"
            class="textarea"
            maxlength="1000"
            placeholder="颜色、品牌、磨损痕迹、内部物品等，描述越具体 AI 匹配越准"
            placeholder-class="ph"
          />
        </view>

        <view class="form-row two">
          <view class="col">
            <view class="label">联系方式</view>
            <input
              v-model="form.contact"
              class="input"
              maxlength="50"
              placeholder="手机号或微信号（仅管理员可见）"
              placeholder-class="ph"
            />
          </view>
          <view class="col">
            <view class="label">物品照片</view>
            <view class="upload">
              <view v-if="form.imageUrl" class="thumb">
                <image :src="form.imageUrl" class="thumb-img" mode="aspectFill" />
                <text class="thumb-del" @click="form.imageUrl = ''">×</text>
              </view>
              <view v-else class="upload-btn" @click="chooseImage">
                <text class="upload-plus">＋</text>
                <text class="upload-text">{{ uploading ? '上传中…' : '上传图片' }}</text>
              </view>
            </view>
          </view>
        </view>

        <view class="submit" :class="{ loading }" @click="submit">
          {{ loading ? '发布中…' : (type === 'lost' ? '发布失物' : '发布拾物') }}
        </view>
        <view class="form-tip">
          发布后会立即触发 AI 语义匹配，通常 3~5 秒内出结果
        </view>
      </view>

      <!-- 我的发布 -->
      <view id="mine" class="card mine">
        <view class="card-title">
          我的发布
          <text class="muted">（{{ myItems.length }} 条{{ type === 'lost' ? '失物' : '拾物' }}）</text>
        </view>
        <view class="mine-list">
          <view v-for="it in myItems" :key="it.id" class="mine-row">
            <view class="mine-main">
              <text class="mine-title">{{ it.title }}</text>
              <text class="mine-meta">
                {{ it.category }} · {{ it.location }} · {{ type === 'lost' ? it.lostTime : it.foundTime }}
              </text>
            </view>
            <text :class="['tag', 's' + it.status]">{{ statusText(it.status) }}</text>
          </view>
          <view v-if="!myItems.length" class="empty">还没有发布记录</view>
        </view>
      </view>
    </view>

    <mobile-tabbar active="publish" :unread="unread" />
  </view>
</template>

<script>
import { api, auth, BASE_URL } from '@/utils/request.js'
import MobileTabBar from '@/components/mobile-tabbar/mobile-tabbar.vue'

const CATEGORIES = ['证件', '电子产品', '书籍', '钥匙', '其他']

function pad(n) {
  return n < 10 ? '0' + n : String(n)
}

function nowParts() {
  const d = new Date()
  return {
    date: `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`,
    time: `${pad(d.getHours())}:${pad(d.getMinutes())}`
  }
}

export default {
  components: { MobileTabBar },
  data() {
    const t = nowParts()
    return {
      currentUser: null,
      userId: null,
      unread: 0,
      type: 'lost',
      categories: CATEGORIES,
      date: t.date,
      time: t.time,
      form: {
        title: '',
        category: '其他',
        location: '',
        description: '',
        contact: '',
        imageUrl: ''
      },
      loading: false,
      uploading: false,
      result: null,
      matches: [],
      matching: false,
      pollCount: 0,
      claimingId: null,
      myItems: []
    }
  },
  computed: {
    loggedIn() {
      return !!auth.token
    },
    isAdmin() {
      return !!this.currentUser && this.currentUser.role === 1
    }
  },
  onLoad(options) {
    if (options && (options.type === 'lost' || options.type === 'found')) {
      this.type = options.type
    }
    const user = auth.token ? auth.user : null
    if (!user) {
      uni.showToast({ title: '请先登录后再发布', icon: 'none' })
      const target = '/pages/publish/publish?type=' + this.type
      setTimeout(
        () => uni.redirectTo({ url: '/pages/login/login?redirect=' + encodeURIComponent(target) }),
        500
      )
      return
    }
    this.currentUser = user
    this.userId = user.id
    this.loadMine()
    this.loadUnread()
  },
  onShow() {
    this.currentUser = auth.token ? auth.user : null
    if (this.currentUser) this.userId = this.currentUser.id
    this.loadUnread()
  },
  methods: {
    async loadUnread() {
      if (!this.userId) return
      try {
        const data = await api.unreadCount(this.userId, true)
        this.unread = (data && data.count) || 0
      } catch (e) {
        /* 静默失败，不打断发布流程 */
      }
    },
    switchType(type) {
      if (this.type === type) return
      this.type = type
      this.result = null
      this.matches = []
      this.form.category = '其他'
      this.loadMine()
    },
    onDate(e) {
      this.date = e.detail.value
    },
    onTime(e) {
      this.time = e.detail.value
    },
    chooseImage() {
      if (this.uploading) return
      uni.chooseImage({
        count: 1,
        sizeType: ['compressed'],
        success: (res) => {
          const path = res.tempFilePaths && res.tempFilePaths[0]
          if (!path) return
          this.uploading = true
          uni.uploadFile({
            url: BASE_URL + '/api/file/upload',
            filePath: path,
            name: 'file',
            success: (up) => {
              this.uploading = false
              try {
                const body = JSON.parse(up.data)
                if (body.code === 200 && body.data) {
                  this.form.imageUrl = body.data
                  uni.showToast({ title: '图片已上传', icon: 'success' })
                } else {
                  uni.showToast({ title: body.message || '上传失败', icon: 'none' })
                }
              } catch (e) {
                uni.showToast({ title: '上传失败', icon: 'none' })
              }
            },
            fail: () => {
              this.uploading = false
              uni.showToast({ title: '上传失败', icon: 'none' })
            }
          })
        }
      })
    },
    validate() {
      if (!this.form.title.trim()) return '请填写物品名称'
      if (!this.form.category) return '请选择物品类别'
      if (!this.form.location.trim()) return '请填写地点'
      if (this.form.description.length > 1000) return '描述最多 1000 字'
      return ''
    },
    async submit() {
      if (this.loading) return
      if (!this.currentUser || !this.userId) {
        uni.showToast({ title: '请先登录后再发布', icon: 'none' })
        const target = '/pages/publish/publish?type=' + this.type
        setTimeout(
          () => uni.redirectTo({ url: '/pages/login/login?redirect=' + encodeURIComponent(target) }),
          500
        )
        return
      }
      const err = this.validate()
      if (err) {
        uni.showToast({ title: err, icon: 'none' })
        return
      }
      this.loading = true
      try {
        const payload = {
          userId: this.userId,
          title: this.form.title.trim(),
          category: this.form.category,
          description: this.form.description.trim(),
          location: this.form.location.trim(),
          time: `${this.date} ${this.time}:00`,
          imageUrl: this.form.imageUrl || null,
          contact: this.form.contact.trim(),
          type: this.type
        }
        const id =
          this.type === 'lost' ? await api.publishLost(payload) : await api.publishFound(payload)
        this.result = { id, title: payload.title }
        this.matches = []
        this.pollCount = 0
        this.loadMine()
        this.pollMatches(id)
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.loading = false
      }
    },
    async pollMatches(id) {
      this.matching = true
      for (let i = 0; i < 8; i++) {
        this.pollCount = i + 1
        await new Promise((r) => setTimeout(r, 1200))
        try {
          const list =
            this.type === 'lost' ? await api.matchByLost(id) : await api.matchByFound(id)
          if (list && list.length) {
            await this.buildMatches(list.slice(0, 3))
            break
          }
        } catch (e) {
          break
        }
      }
      this.matching = false
    },
    async buildMatches(records) {
      const items = await Promise.all(
        records.map(async (r) => {
          try {
            const detail =
              this.type === 'lost'
                ? await api.foundDetail(r.foundId)
                : await api.lostDetail(r.lostId)
            return {
              id: r.id,
              lostId: r.lostId,
              foundId: r.foundId,
              title: detail.title,
              category: detail.category,
              location: detail.location,
              time: this.type === 'lost' ? detail.foundTime : detail.lostTime,
              score: (Number(r.aiScore) * 100).toFixed(0),
              reason: r.aiReason,
              matchType: r.matchType,
              claimApplied: false
            }
          } catch (e) {
            return null
          }
        })
      )
      this.matches = items.filter(Boolean)
    },
    reset() {
      const t = nowParts()
      this.result = null
      this.matches = []
      this.date = t.date
      this.time = t.time
      this.form = { title: '', category: '其他', location: '', description: '', contact: '', imageUrl: '' }
      this.loadMine()
    },
    async loadMine() {
      try {
        const list =
          this.type === 'lost'
            ? await api.myLost(this.userId)
            : await api.myFound(this.userId)
        this.myItems = (list || []).slice(0, 8)
      } catch (e) {
        this.myItems = []
      }
    },
    statusText(s) {
      return this.type === 'lost'
        ? { 0: '待寻找', 1: '已匹配', 2: '已找到', 3: '已关闭' }[s] || '未知'
        : { 0: '待认领', 1: '已匹配', 2: '已归还', 3: '已关闭' }[s] || '未知'
    },
    scrollMine() {
      // #ifdef H5
      const el = document.getElementById('mine')
      if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
      // #endif
    },
    async applyClaim(m) {
      if (this.claimingId) return
      if (!this.result || !m.foundId) return
      this.claimingId = m.id
      try {
        await api.applyClaim({
          lostId: this.result.id,
          foundId: m.foundId,
          operatorId: this.userId,
          claimDesc: `失物「${this.result.title}」与拾物「${m.title}」匹配，申请认领`
        })
        m.claimApplied = true
        uni.showToast({ title: '认领申请已提交', icon: 'success' })
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.claimingId = null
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
    goMy() {
      uni.navigateTo({ url: '/pages/my/my' })
    },
    goDashboard() {
      uni.navigateTo({ url: '/pages/dashboard/dashboard' })
    },
    goLogin() {
      uni.navigateTo({ url: '/pages/login/login' })
    },
    goAdmin() {
      uni.navigateTo({ url: '/pages/admin/admin' })
    }
  }
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding-bottom: 48px;
  background: radial-gradient(circle at 12% 8%, rgba(47, 111, 237, 0.10), transparent 42%),
    radial-gradient(circle at 88% 92%, rgba(0, 212, 255, 0.10), transparent 42%), #f5f7fb;
}

/* ===== 顶栏 ===== */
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

.brand { display: flex; align-items: center; }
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

/* ===== 容器 ===== */
.wrap {
  width: 100%;
  max-width: 1080px;
  margin: 0 auto;
  padding: 24px 20px 0;
}

.card {
  padding: 22px 26px;
  margin-bottom: 16px;
  background: #ffffff;
  border: 1px solid #eaeef6;
  border-radius: 14px;
  box-shadow: 0 6px 24px rgba(31, 36, 48, 0.05);
}

.card-title { font-size: 16px; font-weight: 600; color: #1f2430; }
.muted { font-size: 13px; font-weight: 400; color: #98a1b3; }

/* ===== 身份 ===== */
.chips { display: flex; flex-wrap: wrap; margin-top: 12px; }
.chip {
  padding: 7px 18px;
  margin: 0 10px 8px 0;
  font-size: 14px;
  color: #4b5563;
  background: #f6f8fc;
  border: 1px solid #e6eaf3;
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.18s;
}
.chip:hover { border-color: #b9cdf5; }
.chip.on {
  color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  border-color: #2f6fed;
}
.tip { margin-top: 6px; font-size: 12px; color: #a2aabc; }

/* 当前账号 */
.account { display: flex; align-items: center; margin-top: 14px; }
.avatar {
  width: 46px; height: 46px;
  display: flex; align-items: center; justify-content: center;
  font-size: 19px; font-weight: 700;
  color: #2f6fed;
  background: #eef4ff;
  border-radius: 50%;
  flex-shrink: 0;
}
.account-main { flex: 1; min-width: 0; margin-left: 12px; }
.account-name { font-size: 15px; font-weight: 600; color: #1f2430; }
.account-meta { margin-top: 3px; font-size: 12px; color: #98a1b3; }
.account-link { font-size: 13px; color: #2f6fed; cursor: pointer; flex-shrink: 0; }
.account-empty { margin-top: 12px; font-size: 14px; color: #7b8496; }

/* ===== 类型切换 ===== */
.tabs { display: flex; margin-bottom: 16px; }
.tab {
  flex: 1;
  height: 52px;
  margin-right: 12px;
  display: flex; align-items: center; justify-content: center;
  font-size: 15px;
  color: #5b6474;
  background: #ffffff;
  border: 1px solid #eaeef6;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.18s;
}
.tab:last-child { margin-right: 0; }
.tab:hover { border-color: #b9cdf5; }
.tab.on {
  color: #2f6fed;
  background: #f2f7ff;
  border-color: #7ea9f5;
  font-weight: 600;
}

/* ===== 表单 ===== */
.form-row { margin-bottom: 20px; }
.form-row.two { display: flex; }
.form-row.two .col { flex: 1; }
.form-row.two .col:first-child { margin-right: 20px; }

.label { margin-bottom: 9px; font-size: 13px; font-weight: 600; color: #3c4658; }
.req { color: #e5484d; }

.input,
.textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 12px 14px;
  font-size: 14px;
  color: #1f2430;
  background: #f8fafd;
  border: 1px solid #e6eaf3;
  border-radius: 8px;
}

/* uni-app H5 的 uni-input 默认高度为 1.4em，叠加 padding 后内容区会被压成 0，需显式给输入框高度 */
.input {
  height: 46px;
}
.input:focus,
.textarea:focus { border-color: #7ea9f5; background: #ffffff; }
.textarea { height: 96px; line-height: 1.6; }
.ph { color: #b4bccb; }

.time-row { display: flex; }
.picker {
  padding: 12px 14px;
  margin-right: 10px;
  font-size: 14px;
  color: #1f2430;
  background: #f8fafd;
  border: 1px solid #e6eaf3;
  border-radius: 8px;
  cursor: pointer;
}

/* 上传 */
.upload { display: flex; align-items: center; }
.upload-btn {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  width: 108px; height: 76px;
  color: #8b93a7;
  background: #f8fafd;
  border: 1px dashed #cfd8e6;
  border-radius: 8px;
  cursor: pointer;
}
.upload-btn:hover { border-color: #7ea9f5; color: #2f6fed; }
.upload-plus { font-size: 22px; line-height: 1; }
.upload-text { margin-top: 4px; font-size: 12px; }

.thumb { position: relative; width: 108px; height: 76px; }
.thumb-img { width: 108px; height: 76px; border-radius: 8px; }
.thumb-del {
  position: absolute; top: -7px; right: -7px;
  width: 20px; height: 20px; line-height: 18px;
  text-align: center;
  font-size: 14px;
  color: #ffffff;
  background: rgba(31, 36, 48, 0.65);
  border-radius: 50%;
  cursor: pointer;
}

.submit {
  height: 50px;
  margin-top: 6px;
  display: flex; align-items: center; justify-content: center;
  font-size: 15px; font-weight: 600; letter-spacing: 2px;
  color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  border-radius: 10px;
  cursor: pointer;
}
.submit:hover { box-shadow: 0 8px 20px rgba(47, 111, 237, 0.28); }
.submit.loading { opacity: 0.7; }
.form-tip { margin-top: 12px; font-size: 12px; color: #a2aabc; text-align: center; }

/* ===== 结果 ===== */
.result { border-color: #bfe3c8; background: linear-gradient(180deg, #fbfffc, #ffffff); }
.ok { font-size: 20px; font-weight: 700; color: #157347; }
.res-sub { margin-top: 8px; font-size: 13px; color: #5b6474; }

.matching {
  display: flex; align-items: center;
  margin-top: 18px;
  font-size: 14px;
  color: #2f6fed;
}
.pulse {
  width: 10px; height: 10px;
  margin-right: 10px;
  background: #2f6fed;
  border-radius: 50%;
  animation: pulse 1s infinite;
}
@keyframes pulse {
  0% { opacity: 0.25; transform: scale(0.7); }
  50% { opacity: 1; transform: scale(1); }
  100% { opacity: 0.25; transform: scale(0.7); }
}

.match-list { margin-top: 18px; }
.match-head { font-size: 14px; font-weight: 600; color: #1f2430; margin-bottom: 10px; }
.match {
  padding: 14px 16px;
  margin-bottom: 10px;
  background: #ffffff;
  border: 1px solid #e6eaf3;
  border-left: 3px solid #2f6fed;
  border-radius: 10px;
}
.m-top { display: flex; align-items: center; justify-content: space-between; }
.m-title { font-size: 15px; font-weight: 600; color: #1f2430; }
.m-score { font-size: 18px; font-weight: 700; color: #2f6fed; }
.m-meta { margin-top: 6px; font-size: 12px; color: #7b8494; }
.m-reason {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.6;
  color: #3f4a5c;
  background: #f6f9ff;
  border-radius: 6px;
  padding: 8px 10px;
}
.m-tag {
  display: inline-block;
  margin-top: 10px;
  padding: 2px 8px;
  font-size: 11px;
  border-radius: 4px;
}
.m-tag.ai { color: #6d28d9; background: #f5f0ff; border: 1px solid #e2d4ff; }
.m-tag.rule { color: #b45309; background: #fffbeb; border: 1px solid #fde68a; }

.m-actions { display: flex; justify-content: flex-end; margin-top: -24px; }
.claim-btn {
  padding: 6px 16px;
  font-size: 12px;
  color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  border-radius: 6px;
  cursor: pointer;
}
.claim-btn:hover { box-shadow: 0 6px 16px rgba(47, 111, 237, 0.28); }
.claim-btn.loading { opacity: 0.65; }
.claim-btn.done { color: #15803d; background: #f0fdf4; border: 1px solid #bbf7d0; }

.no-match {
  margin-top: 18px;
  padding: 16px;
  font-size: 13px;
  line-height: 1.7;
  color: #6b7280;
  background: #f8fafd;
  border-radius: 8px;
}

.res-actions { display: flex; margin-top: 20px; }
.btn {
  height: 42px;
  padding: 0 26px;
  margin-right: 12px;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 14px;
  color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  border: none;
  border-radius: 8px;
  cursor: pointer;
}
.btn.ghost {
  color: #2f6fed;
  background: #f2f7ff;
  border: 1px solid #b9cdf5;
}

/* ===== 我的发布 ===== */
.mine-list { margin-top: 12px; }
.mine-row {
  display: flex; align-items: center; justify-content: space-between;
  padding: 12px 2px;
  border-bottom: 1px solid #f0f3f8;
}
.mine-row:last-child { border-bottom: none; }
.mine-main { display: flex; flex-direction: column; min-width: 0; }
.mine-title { font-size: 14px; font-weight: 600; color: #1f2430; }
.mine-meta { margin-top: 4px; font-size: 12px; color: #8b93a7; }
.empty { padding: 22px 0; text-align: center; font-size: 13px; color: #a2aabc; }

.tag { padding: 3px 10px; font-size: 12px; border-radius: 4px; }
.tag.s0 { color: #b45309; background: #fffbeb; border: 1px solid #fde68a; }
.tag.s1 { color: #1d4ed8; background: #eff6ff; border: 1px solid #bfdbfe; }
.tag.s2 { color: #157347; background: #f0fdf4; border: 1px solid #bbf7d0; }
.tag.s3 { color: #6b7280; background: #f3f4f6; border: 1px solid #e5e7eb; }

@media (max-width: 760px) {
  .topbar { padding: 0 16px; }
  .brand-name { font-size: 16px; }
  .back-btn { padding: 0 10px; margin-right: 10px; }
  .wrap { padding: 16px 12px 0; }
  .card { padding: 18px 16px; }
  .form-row.two { display: block; }
  .form-row.two .col:first-child { margin-right: 0; }
  .form-row.two .col { margin-bottom: 18px; }
  .brand-tag { display: none; }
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
  .card { padding: 16px; margin-bottom: 12px; border-radius: 14px; }
  .card-title { font-size: 15px; }
  .muted { font-size: 12px; }

  .account { margin-top: 10px; }
  .avatar { width: 42px; height: 42px; font-size: 17px; }
  .account-name { font-size: 14px; }
  .account-meta { font-size: 11px; }
  .account-link { font-size: 12px; }
  .account-empty { font-size: 13px; }
  .tip { font-size: 11px; line-height: 1.55; }

  .tabs { gap: 8px; margin-bottom: 12px; }
  .tab {
    height: 46px;
    margin-right: 0;
    font-size: 13px;
    border-radius: 10px;
  }

  .form-row { margin-bottom: 16px; }
  .form-row.two { display: block; }
  .form-row.two .col:first-child { margin-right: 0; }
  .form-row.two .col { margin-bottom: 16px; }
  .label { margin-bottom: 7px; font-size: 12px; }
  .input { height: 44px; font-size: 13px; }
  .textarea { height: 110px; font-size: 13px; }
  .time-row { gap: 8px; }
  .picker { margin-right: 0; padding: 11px 12px; font-size: 13px; }
  .upload-btn, .thumb, .thumb-img { width: 100px; }
  .upload-btn { height: 72px; }
  .thumb, .thumb-img { height: 72px; }
  .submit { height: 48px; font-size: 14px; }
  .form-tip { font-size: 11px; line-height: 1.5; }

  .result .ok { font-size: 18px; }
  .res-sub { font-size: 12px; line-height: 1.6; }
  .match-list { margin-top: 14px; }
  .match { padding: 12px 14px; }
  .m-title { font-size: 14px; }
  .m-score { font-size: 16px; }
  .m-meta { font-size: 11px; line-height: 1.5; }
  .m-reason { font-size: 12px; }
  .m-actions { margin-top: 8px; justify-content: flex-start; }
  .res-actions { flex-wrap: wrap; gap: 8px; }
  .res-actions .btn { margin-right: 0; }

  .mine-row { align-items: flex-start; gap: 8px; }
  .mine-title { font-size: 13px; }
  .mine-meta { font-size: 11px; line-height: 1.5; }
}
</style>
