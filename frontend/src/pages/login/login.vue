<template>
  <view class="login-page">
    <view class="back-float" @click="goBack">← 返回</view>
    <view class="login-card">
      <view class="login-left">
        <view class="left-title">校园失物招领
智能匹配系统</view>
        <view class="left-sub">CAMPUS LOST &amp; FOUND MANAGEMENT</view>
        <view class="left-list">
          <view class="left-item">AI 语义匹配失物与拾物</view>
          <view class="left-item">数据大屏实时可视化</view>
          <view class="left-item">全流程后台审核管理</view>
        </view>
      </view>

      <view class="login-right">
        <view class="tabs">
          <view :class="['tab', mode === 'login' ? 'on' : '']" @click="switchMode('login')">登录</view>
          <view :class="['tab', mode === 'register' ? 'on' : '']" @click="switchMode('register')">注册</view>
        </view>

        <!-- 登录 -->
        <template v-if="mode === 'login'">
          <view class="form-title">欢迎回来</view>
          <view class="form-sub">管理员进入后台，学生进入发布页</view>

          <view class="field">
            <text class="field-icon">👤</text>
            <input v-model="loginForm.username" class="field-input" placeholder="账号" placeholder-class="ph" />
          </view>

          <view class="field">
            <text class="field-icon">🔒</text>
            <input
              v-model="loginForm.password"
              class="field-input"
              password
              placeholder="密码"
              placeholder-class="ph"
              @confirm="submitLogin"
            />
          </view>

          <view class="login-btn" :class="{ loading }" @click="submitLogin">
            {{ loading ? '登录中...' : '登 录' }}
          </view>

          <view class="hint">
            演示账号：admin / 123456（管理员）、zhangsan / 123456（学生）
            <text class="student-entry" @click="goHome">先逛逛首页 →</text>
          </view>
        </template>

        <!-- 注册 -->
        <template v-else>
          <view class="form-title">注册学生账号</view>
          <view class="form-sub">注册成功后自动登录，可直接发布失物 / 拾物</view>

          <view class="field">
            <text class="field-icon">👤</text>
            <input v-model="regForm.username" class="field-input" placeholder="账号（3~20 位字母/数字/下划线）" placeholder-class="ph" />
          </view>

          <view class="field">
            <text class="field-icon">🙂</text>
            <input v-model="regForm.nickname" class="field-input" placeholder="昵称（如：张同学）" placeholder-class="ph" />
          </view>

          <view class="field">
            <text class="field-icon">📱</text>
            <input v-model="regForm.phone" class="field-input" placeholder="手机号（选填）" placeholder-class="ph" />
          </view>

          <view class="field">
            <text class="field-icon">🔒</text>
            <input v-model="regForm.password" class="field-input" password placeholder="密码（至少 6 位）" placeholder-class="ph" />
          </view>

          <view class="field">
            <text class="field-icon">🔒</text>
            <input
              v-model="regForm.confirm"
              class="field-input"
              password
              placeholder="确认密码"
              placeholder-class="ph"
              @confirm="submitRegister"
            />
          </view>

          <view class="login-btn" :class="{ loading }" @click="submitRegister">
            {{ loading ? '注册中...' : '注 册' }}
          </view>

          <view class="hint">
            账号将作为登录凭证，请牢记
            <text class="student-entry" @click="switchMode('login')">已有账号？去登录 →</text>
          </view>
        </template>
      </view>
    </view>
  </view>
</template>

<script>
import { api, auth } from '@/utils/request.js'

export default {
  data() {
    return {
      mode: 'login',
      loading: false,
      redirect: '',
      loginForm: { username: 'admin', password: '123456' },
      regForm: { username: '', nickname: '', phone: '', password: '', confirm: '' }
    }
  },
  onLoad(options) {
    if (options && options.mode === 'register') {
      this.mode = 'register'
    }
    if (options && options.redirect) {
      this.redirect = decodeURIComponent(options.redirect)
    }
    if (auth.token && auth.user) {
      uni.reLaunch({ url: this.redirect || auth.homePage() })
    }
  },
  methods: {
    goBack() {
      const pages = getCurrentPages()
      if (pages.length > 1) uni.navigateBack()
      else uni.reLaunch({ url: '/pages/home/home' })
    },
    switchMode(mode) {
      this.mode = mode
      if (mode === 'login') {
        this.loginForm.username = this.loginForm.username || ''
      }
    },
    validateLogin() {
      if (!this.loginForm.username.trim()) return '请输入账号'
      if (!this.loginForm.password) return '请输入密码'
      return ''
    },
    validateRegister() {
      const f = this.regForm
      if (!/^[a-zA-Z0-9_]{3,20}$/.test(f.username.trim())) return '账号需为 3~20 位字母、数字或下划线'
      if (!f.nickname.trim()) return '请输入昵称'
      if (f.password.length < 6) return '密码至少 6 位'
      if (f.password !== f.confirm) return '两次密码不一致'
      return ''
    },
    async submitLogin() {
      if (this.loading) return
      const err = this.validateLogin()
      if (err) {
        uni.showToast({ title: err, icon: 'none' })
        return
      }
      this.loading = true
      try {
        const data = await api.login({
          username: this.loginForm.username.trim(),
          password: this.loginForm.password
        })
        auth.login(data.token, data.user)
        uni.showToast({ title: '登录成功', icon: 'success' })
        setTimeout(() => uni.reLaunch({ url: this.redirect || auth.homePage() }), 400)
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.loading = false
      }
    },
    async submitRegister() {
      if (this.loading) return
      const err = this.validateRegister()
      if (err) {
        uni.showToast({ title: err, icon: 'none' })
        return
      }
      this.loading = true
      try {
        await api.register({
          username: this.regForm.username.trim(),
          password: this.regForm.password,
          nickname: this.regForm.nickname.trim(),
          phone: this.regForm.phone.trim()
        })
        const data = await api.login({
          username: this.regForm.username.trim(),
          password: this.regForm.password
        })
        auth.login(data.token, data.user)
        uni.showToast({ title: '注册成功', icon: 'success' })
        setTimeout(() => uni.reLaunch({ url: this.redirect || auth.homePage() }), 500)
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.loading = false
      }
    },
    goPublish() {
      uni.navigateTo({ url: '/pages/publish/publish' })
    },
    goHome() {
      uni.reLaunch({ url: '/pages/home/home' })
    }
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100vh;
  background: radial-gradient(circle at 15% 20%, rgba(47, 111, 237, 0.18), transparent 45%),
    radial-gradient(circle at 85% 80%, rgba(0, 212, 255, 0.12), transparent 45%), #f5f7fb;
}

.login-card {
  display: flex;
  width: 880px;
  min-height: 540px;
  background: #ffffff;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(31, 36, 48, 0.12);
}

.login-left {
  width: 46%;
  padding: 52px 40px;
  color: #ffffff;
  background: linear-gradient(150deg, #2f6fed 0%, #1b46a8 60%, #12306f 100%);
}

.left-title {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.5;
  letter-spacing: 1px;
}

.left-sub {
  margin-top: 10px;
  font-size: 11px;
  letter-spacing: 1.5px;
  color: rgba(255, 255, 255, 0.65);
}

.left-list {
  margin-top: 48px;
}

.left-item {
  position: relative;
  padding-left: 14px;
  font-size: 13px;
  line-height: 2.4;
  color: rgba(255, 255, 255, 0.85);
}

.left-item::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  width: 5px;
  height: 5px;
  margin-top: -2px;
  border-radius: 50%;
  background: #9ecbff;
}

.login-right {
  flex: 1;
  padding: 40px 48px;
}

/* 登录 / 注册 切换 */
.tabs {
  display: flex;
  margin-bottom: 24px;
  border-bottom: 1px solid #eef1f7;
}
.tab {
  flex: 1;
  padding: 10px 0 12px;
  text-align: center;
  font-size: 15px;
  color: #8b93a7;
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: all 0.18s;
}
.tab.on {
  font-weight: 600;
  color: #2f6fed;
  border-bottom-color: #2f6fed;
}

.form-title {
  font-size: 21px;
  font-weight: 600;
  color: #1f2430;
}

.form-sub {
  margin: 8px 0 22px;
  font-size: 12px;
  color: #8b93a7;
}

.field {
  display: flex;
  align-items: center;
  height: 46px;
  margin-bottom: 14px;
  padding: 0 14px;
  background: #f7f9fc;
  border: 1px solid #e6eaf3;
  border-radius: 8px;
}

.field-icon {
  margin-right: 8px;
  font-size: 15px;
  opacity: 0.65;
}

.field-input {
  flex: 1;
  height: 100%;
  font-size: 14px;
  color: #1f2430;
}

.ph {
  color: #b4bccb;
}

.login-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 46px;
  margin-top: 8px;
  font-size: 15px;
  letter-spacing: 2px;
  color: #ffffff;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
  border-radius: 8px;
  cursor: pointer;
}

.login-btn.loading {
  opacity: 0.75;
}

.hint {
  margin-top: 16px;
  font-size: 12px;
  line-height: 1.8;
  color: #aab1c0;
  text-align: center;
}
.student-entry {
  display: block;
  font-size: 13px;
  color: #2f6fed;
  cursor: pointer;
}
.student-entry:hover {
  text-decoration: underline;
}

.back-float {
  position: fixed;
  top: 24px;
  left: 24px;
  z-index: 10;
  display: flex; align-items: center;
  height: 34px;
  padding: 0 16px;
  font-size: 13px;
  color: #4b5563;
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid #e6eaf3;
  border-radius: 17px;
  cursor: pointer;
  backdrop-filter: blur(6px);
}
.back-float:hover { color: #2f6fed; border-color: #b9cdf5; }

/* ===== 移动端 UI ===== */
@media (max-width: 640px) {
  .login-page {
    display: block;
    height: auto;
    min-height: 100vh;
    padding: 0;
    background: #f5f7fb;
  }

  .back-float {
    top: 14px;
    left: 14px;
    height: 30px;
    padding: 0 12px;
    font-size: 12px;
    border-radius: 15px;
  }

  .login-card {
    display: block;
    width: 100%;
    min-height: 100vh;
    border-radius: 0;
    box-shadow: none;
    background: transparent;
  }

  .login-left {
    width: 100%;
    padding: 76px 22px 30px;
    border-radius: 0 0 24px 24px;
    background: linear-gradient(150deg, #2f6fed 0%, #1b46a8 62%, #12306f 100%);
  }
  .left-title { font-size: 24px; line-height: 1.35; }
  .left-sub { margin-top: 8px; font-size: 9px; letter-spacing: 1px; }
  .left-list { display: none; }

  .login-right {
    position: relative;
    margin-top: -16px;
    padding: 24px 22px calc(32px + env(safe-area-inset-bottom));
    background: #ffffff;
    border-radius: 24px 24px 0 0;
  }
  .tabs { margin-bottom: 18px; }
  .tab { padding: 8px 0 10px; font-size: 14px; }
  .form-title { font-size: 20px; }
  .form-sub { margin: 6px 0 18px; font-size: 11px; }
  .field { height: 46px; margin-bottom: 12px; }
  .field-input { font-size: 14px; }
  .login-btn { height: 48px; font-size: 15px; }
  .hint { margin-top: 14px; font-size: 11px; line-height: 1.7; }
  .student-entry { font-size: 12px; }
}
</style>
