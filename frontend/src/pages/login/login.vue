<template>
  <view class="login-page">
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
        <view class="form-title">后台登录</view>
        <view class="form-sub">请使用管理员账号登录</view>

        <view class="field">
          <text class="field-icon">👤</text>
          <input v-model="username" class="field-input" placeholder="用户名" placeholder-class="ph" />
        </view>

        <view class="field">
          <text class="field-icon">🔒</text>
          <input
            v-model="password"
            class="field-input"
            password
            placeholder="密码"
            placeholder-class="ph"
            @confirm="submit"
          />
        </view>

        <view class="login-btn" :class="{ loading }" @click="submit">
          {{ loading ? '登录中...' : '登 录' }}
        </view>

        <view class="hint">演示账号：admin / 123456</view>
      </view>
    </view>
  </view>
</template>

<script>
import { auth } from '@/utils/request.js'

export default {
  data() {
    return {
      username: 'admin',
      password: '123456',
      loading: false
    }
  },
  onLoad() {
    if (auth.token) {
      uni.redirectTo({ url: '/pages/admin/admin' })
    }
  },
  methods: {
    submit() {
      if (this.loading) return
      if (!this.username || !this.password) {
        uni.showToast({ title: '请输入用户名和密码', icon: 'none' })
        return
      }
      if (this.username !== 'admin' || this.password !== '123456') {
        uni.showToast({ title: '用户名或密码错误', icon: 'none' })
        return
      }
      this.loading = true
      setTimeout(() => {
        auth.login()
        this.loading = false
        uni.showToast({ title: '登录成功', icon: 'success' })
        uni.redirectTo({ url: '/pages/admin/admin' })
      }, 300)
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
  width: 860px;
  min-height: 460px;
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
  padding: 56px 48px;
}

.form-title {
  font-size: 22px;
  font-weight: 600;
  color: #1f2430;
}

.form-sub {
  margin: 8px 0 30px;
  font-size: 13px;
  color: #8b93a7;
}

.field {
  display: flex;
  align-items: center;
  height: 48px;
  margin-bottom: 18px;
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
  height: 48px;
  margin-top: 6px;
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
  margin-top: 18px;
  font-size: 12px;
  color: #aab1c0;
  text-align: center;
}
</style>
