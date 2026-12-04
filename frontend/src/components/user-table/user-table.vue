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
      </view>

      <view v-if="!loading && !rows.length" class="empty">暂无用户</view>
    </view>

    <view class="pager">
      <text class="pager-info">共 {{ total }} 条，第 {{ currentPage }} 页</text>
      <view class="btn btn-plain" :class="{ disabled: query.page === 0 }" @click="prevPage">上一页</view>
      <view class="btn btn-plain" :class="{ disabled: !hasNext }" @click="nextPage">下一页</view>
    </view>
  </view>
</template>

<script>
import { api } from '@/utils/request.js'

export default {
  name: 'user-table',
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      hasNext: false,
      currentPage: 1,
      query: { page: 0, size: 10, keyword: '' }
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
  width: 150px;
}

.w-role {
  width: 100px;
}

.w-phone {
  width: 140px;
}

.w-time {
  width: 170px;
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
</style>
