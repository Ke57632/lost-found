<template>
  <view class="page-card">
    <view class="toolbar">
      <input
        v-model="query.keyword"
        class="search"
        placeholder="搜索昵称 / 账号"
        placeholder-class="ph"
        @confirm="reload"
      />
      <view class="btn btn-primary" @click="reload">查询</view>
      <view class="spacer"></view>
      <view class="btn btn-primary" @click="openCreate">＋ 新增用户</view>
      <view class="btn btn-plain" @click="fetchList">刷新</view>
    </view>

    <view class="table">
      <view class="tr th">
        <view class="td w-id">ID</view>
        <view class="td w-name">昵称</view>
        <view class="td flex1">账号</view>
        <view class="td w-role">角色</view>
        <view class="td w-phone">手机号</view>
        <view class="td w-time">注册时间</view>
        <view class="td w-ops">操作</view>
      </view>

      <view v-for="row in rows" :key="row.id" class="tr">
        <view class="td w-id" data-label="ID">{{ row.id }}</view>
        <view class="td w-name" data-label="昵称">{{ row.nickname }}</view>
        <view class="td flex1 ellipsis" data-label="账号">{{ row.username || row.openid || '-' }}</view>
        <view class="td w-role" data-label="角色">
          <text :class="['tag', row.role === 1 ? 'tag-admin' : 'tag-user']">
            {{ row.role === 1 ? '管理员' : '普通用户' }}
          </text>
        </view>
        <view class="td w-phone" data-label="手机号">{{ row.phone || '-' }}</view>
        <view class="td w-time" data-label="注册时间">{{ row.createTime }}</view>
        <view class="td w-ops" data-label="操作">
          <text v-if="row.id === currentUserId" class="muted">当前账号</text>
          <text v-else class="link link-danger" @click="remove(row)">删除</text>
        </view>
      </view>

      <view v-if="!loading && !rows.length" class="empty">暂无用户</view>
    </view>

    <view class="pager">
      <text class="pager-info">共 {{ total }} 条，第 {{ currentPage }} 页</text>
      <view class="btn btn-plain" :class="{ disabled: query.page === 0 }" @click="prevPage">上一页</view>
      <view class="btn btn-plain" :class="{ disabled: !hasNext }" @click="nextPage">下一页</view>
    </view>

    <!-- 新增用户弹层 -->
    <view v-if="createVisible" class="mask" @click="closeCreate">
      <view class="dialog" @click.stop>
        <view class="dialog-head">
          <text class="dialog-title">新增用户</text>
          <text class="dialog-close" @click="closeCreate">✕</text>
        </view>

        <view class="dialog-body">
          <view class="form-item">
            <text class="form-label"><text class="required">*</text> 登录账号</text>
            <input
              v-model="form.username"
              class="form-input"
              maxlength="20"
              placeholder="3~20 位字母、数字或下划线"
              placeholder-class="ph"
            />
          </view>

          <view class="form-item">
            <text class="form-label"><text class="required">*</text> 昵称</text>
            <input
              v-model="form.nickname"
              class="form-input"
              maxlength="20"
              placeholder="例如：张同学"
              placeholder-class="ph"
            />
          </view>

          <view class="form-row">
            <view class="form-item form-half">
              <text class="form-label"><text class="required">*</text> 登录密码</text>
              <input
                v-model="form.password"
                class="form-input"
                password
                maxlength="32"
                placeholder="至少 6 位"
                placeholder-class="ph"
              />
            </view>

            <view class="form-item form-half">
              <text class="form-label">手机号</text>
              <input
                v-model="form.phone"
                class="form-input"
                maxlength="20"
                placeholder="选填"
                placeholder-class="ph"
              />
            </view>
          </view>

          <view class="form-item">
            <text class="form-label"><text class="required">*</text> 角色</text>
            <picker :range="roleLabels" :value="form.role" @change="onRoleChange">
              <view class="form-input role-select">{{ roleLabels[form.role] }}</view>
            </picker>
          </view>

          <view class="form-hint">
            新增用户可直接使用账号密码登录；普通用户进入学生端，管理员可进入后台管理。
          </view>
        </view>

        <view class="dialog-foot">
          <view class="btn btn-plain" @click="closeCreate">取消</view>
          <view class="btn btn-primary" :class="{ disabled: submitting }" @click="submitCreate">
            {{ submitting ? '创建中…' : '确认创建' }}
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { api, auth } from '@/utils/request.js'

const EMPTY_FORM = () => ({
  username: '',
  nickname: '',
  password: '',
  phone: '',
  role: 0
})

export default {
  name: 'user-table',
  data() {
    const current = auth.user
    return {
      loading: false,
      submitting: false,
      rows: [],
      total: 0,
      hasNext: false,
      currentPage: 1,
      currentUserId: current ? current.id : null,
      query: { page: 0, size: 10, keyword: '' },
      roleLabels: ['普通用户', '管理员'],
      createVisible: false,
      form: EMPTY_FORM()
    }
  },
  mounted() {
    this.fetchList()
  },
  methods: {
    async fetchList() {
      this.loading = true
      try {
        const data = await api.userList({
          page: this.query.page,
          size: this.query.size,
          keyword: this.query.keyword || undefined
        })
        this.rows = data.content || []
        this.total = data.total || 0
        this.hasNext = !!data.hasNext
        this.currentPage = (data.page || 0) + 1
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.loading = false
      }
    },
    reload() {
      this.query.page = 0
      this.fetchList()
    },
    prevPage() {
      if (this.query.page === 0) return
      this.query.page -= 1
      this.fetchList()
    },
    nextPage() {
      if (!this.hasNext) return
      this.query.page += 1
      this.fetchList()
    },
    openCreate() {
      this.form = EMPTY_FORM()
      this.createVisible = true
    },
    closeCreate() {
      if (this.submitting) return
      this.createVisible = false
    },
    onRoleChange(e) {
      this.form.role = Number(e.detail.value)
    },
    validateForm() {
      const f = this.form
      if (!/^[a-zA-Z0-9_]{3,20}$/.test((f.username || '').trim())) {
        return '账号需为 3~20 位字母、数字或下划线'
      }
      if (!(f.nickname || '').trim()) return '请填写昵称'
      if (!(f.password || '') || f.password.length < 6) return '密码至少 6 位'
      if (f.password.length > 32) return '密码最多 32 位'
      if ((f.phone || '').trim().length > 20) return '手机号最多 20 位'
      return ''
    },
    async submitCreate() {
      if (this.submitting) return
      const err = this.validateForm()
      if (err) {
        uni.showToast({ title: err, icon: 'none' })
        return
      }
      this.submitting = true
      try {
        await api.createUser({
          username: this.form.username.trim(),
          nickname: this.form.nickname.trim(),
          password: this.form.password,
          phone: this.form.phone.trim() || null,
          role: this.form.role
        })
        uni.showToast({ title: '用户创建成功', icon: 'success' })
        this.createVisible = false
        this.query.page = 0
        this.fetchList()
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.submitting = false
      }
    },
    remove(row) {
      if (row.id === this.currentUserId) {
        uni.showToast({ title: '不能删除当前登录账号', icon: 'none' })
        return
      }
      const name = row.nickname || row.username || row.id
      uni.showModal({
        title: '删除用户',
        content: `确定删除「${name}」吗？该用户发布的失物、拾物及关联的认领、消息会一并清理，且不可恢复。`,
        confirmColor: '#e74c3c',
        success: async (res) => {
          if (!res.confirm) return
          try {
            await api.deleteUser(row.id)
            uni.showToast({ title: '用户已删除', icon: 'success' })
            if (this.rows.length === 1 && this.query.page > 0) {
              this.query.page -= 1
            }
            this.fetchList()
          } catch (e) {
            /* 已统一提示 */
          }
        }
      })
    }
  }
}
</script>

<style scoped>
.page-card {
  padding: 18px 20px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(31, 36, 48, 0.05);
}

.toolbar {
  display: flex;
  align-items: center;
  margin-bottom: 14px;
}

.search {
  width: 240px;
  height: 34px;
  margin-right: 10px;
  padding: 0 12px;
  font-size: 13px;
  background: #f7f9fc;
  border: 1px solid #e6eaf3;
  border-radius: 6px;
}

.ph {
  color: #b4bccb;
}

.btn {
  height: 34px;
  margin-right: 10px;
  padding: 0 16px;
  font-size: 13px;
  line-height: 32px;
  color: #3a4152;
  background: #ffffff;
  border: 1px solid #e0e5ef;
  border-radius: 6px;
  cursor: pointer;
}

.btn-primary {
  color: #ffffff;
  background: #2f6fed;
  border-color: #2f6fed;
}

.btn-plain {
  background: #f7f9fc;
}

.btn.disabled {
  color: #b4bccb;
  cursor: not-allowed;
}

.spacer {
  flex: 1;
}

.table {
  font-size: 13px;
}

.tr {
  display: flex;
  align-items: center;
  padding: 10px 6px;
  border-bottom: 1px solid #f0f2f7;
}

.th {
  font-size: 12px;
  color: #8b93a7;
  background: #fafbfd;
}

.td {
  padding-right: 10px;
  color: #3a4152;
}

.w-id {
  width: 70px;
}

.w-name {
  width: 140px;
}

.w-role {
  width: 100px;
}

.w-phone {
  width: 130px;
}

.w-time {
  width: 170px;
}

.w-ops {
  width: 96px;
}

.flex1 {
  flex: 1;
  min-width: 0;
}

.ellipsis {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.tag {
  display: inline-block;
  padding: 2px 8px;
  font-size: 12px;
  border-radius: 4px;
}

.tag-admin {
  color: #b91c1c;
  background: #fef2f2;
  border: 1px solid #fecaca;
}

.tag-user {
  color: #6b7280;
  background: #f3f4f6;
  border: 1px solid #e5e7eb;
}

.link {
  font-size: 13px;
  color: #2f6fed;
  cursor: pointer;
}

.link-danger {
  color: #e74c3c;
}

.muted {
  font-size: 12px;
  color: #aab1c0;
}

.empty {
  padding: 30px 0;
  font-size: 13px;
  color: #aab1c0;
  text-align: center;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  margin-top: 16px;
}

.pager-info {
  margin-right: auto;
  font-size: 12px;
  color: #8b93a7;
}

/* 新增用户弹层 */
.mask {
  position: fixed;
  left: 0;
  top: 0;
  right: 0;
  bottom: 0;
  z-index: 99;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(15, 23, 42, 0.45);
}

.dialog {
  width: 460px;
  max-height: 86vh;
  overflow-y: auto;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 20px 50px rgba(15, 23, 42, 0.25);
}

.dialog-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #eef1f7;
}

.dialog-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2430;
}

.dialog-close {
  font-size: 16px;
  color: #8b93a7;
  cursor: pointer;
}

.dialog-body {
  padding: 16px 20px 6px;
}

.form-item {
  margin-bottom: 14px;
}

.form-row {
  display: flex;
  gap: 12px;
}

.form-half {
  flex: 1;
  min-width: 0;
}

.form-label {
  display: block;
  margin-bottom: 6px;
  font-size: 13px;
  color: #3c4658;
}

.required {
  color: #e5484d;
}

.form-input {
  width: 100%;
  height: 38px;
  padding: 0 12px;
  box-sizing: border-box;
  font-size: 13px;
  color: #1f2430;
  background: #f8fafd;
  border: 1px solid #e6eaf3;
  border-radius: 8px;
}

.role-select {
  line-height: 38px;
}

.form-hint {
  margin-bottom: 12px;
  padding: 10px 12px;
  font-size: 12px;
  line-height: 1.6;
  color: #8b93a7;
  background: #f8fafd;
  border-radius: 8px;
}

.dialog-foot {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  background: #fafbfd;
  border-top: 1px solid #eef1f7;
}

.dialog-foot .btn:last-child {
  margin-right: 0;
}
</style>
