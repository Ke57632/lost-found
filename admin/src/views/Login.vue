<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-left">
        <div class="left-title">校园失物招领<br />智能匹配系统</div>
        <div class="left-sub">Campus Lost &amp; Found Management</div>
        <ul class="left-list">
          <li>AI 语义匹配失物与拾物</li>
          <li>数据大屏实时可视化</li>
          <li>全流程后台审核管理</li>
        </ul>
      </div>

      <div class="login-right">
        <div class="form-title">后台登录</div>
        <div class="form-sub">请使用管理员账号登录</div>

        <el-form :model="form" @submit.prevent="submit">
          <el-form-item>
            <el-input v-model="form.username" size="large" placeholder="用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="密码"
              :prefix-icon="Lock"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>

        <div class="hint">演示账号：admin / 123456</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'

const router = useRouter()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '123456' })

function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  if (form.username !== 'admin' || form.password !== '123456') {
    ElMessage.error('用户名或密码错误')
    return
  }
  loading.value = true
  setTimeout(() => {
    localStorage.setItem('lf_admin_token', String(Date.now()))
    loading.value = false
    ElMessage.success('登录成功')
    router.replace('/dashboard')
  }, 400)
}
</script>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100vh;
  background:
    radial-gradient(circle at 15% 20%, rgba(47, 111, 237, 0.18), transparent 45%),
    radial-gradient(circle at 85% 80%, rgba(0, 212, 255, 0.12), transparent 45%),
    #f5f7fb;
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
  margin: 48px 0 0;
  padding: 0;
  list-style: none;
  font-size: 13px;
  line-height: 2.4;
  color: rgba(255, 255, 255, 0.85);
}

.left-list li::before {
  content: '·';
  margin-right: 8px;
  color: #9ecbff;
}

.login-right {
  flex: 1;
  padding: 56px 48px;
}

.form-title {
  font-size: 22px;
  font-weight: 600;
}

.form-sub {
  margin: 8px 0 30px;
  font-size: 13px;
  color: #8b93a7;
}

.login-btn {
  width: 100%;
  margin-top: 6px;
}

.hint {
  margin-top: 18px;
  font-size: 12px;
  color: #aab1c0;
  text-align: center;
}
</style>
