<template>
  <view class="page-card">
    <view class="toolbar">
      <picker :range="statusLabels" :value="statusIndex" @change="onStatusChange">
        <view class="select">{{ statusLabels[statusIndex] }}</view>
      </picker>
      <view class="spacer"></view>
      <view class="btn btn-plain" @click="fetchList">刷新</view>
    </view>

    <view class="table">
      <view class="tr th">
        <view class="td w-id">ID</view>
        <view class="td w-time">匹配时间</view>
        <view class="td flex1">失物信息</view>
        <view class="td flex1">拾物信息</view>
        <view class="td w-score">置信度</view>
        <view class="td flex-reason">匹配理由</view>
        <view class="td w-type">来源</view>
        <view class="td w-state">状态</view>
        <view class="td w-ops">操作</view>
      </view>

      <view v-for="row in rows" :key="row.id" class="tr">
        <view class="td w-id" data-label="ID">{{ row.id }}</view>
        <view class="td w-time" data-label="匹配时间">{{ row.createTime }}</view>
        <view class="td flex1 ellipsis" data-label="失物信息">{{ row.lostTitle }}</view>
        <view class="td flex1 ellipsis" data-label="拾物信息">{{ row.foundTitle }}</view>
        <view class="td w-score" data-label="置信度">
          <view class="progress">
            <view class="progress-inner" :style="{ width: percent(row.score) }"></view>
          </view>
          <text class="percent-text">{{ percent(row.score) }}</text>
        </view>
        <view class="td flex-reason ellipsis" data-label="匹配理由">{{ row.reason }}</view>
        <view class="td w-type" data-label="来源">
          <text :class="['tag', row.matchType === 1 ? 'tag-ai' : 'tag-rule']">
            {{ row.matchType === 1 ? 'AI 匹配' : '规则兜底' }}
          </text>
        </view>
        <view class="td w-state" data-label="状态">
          <text :class="['tag', 'tag-s' + row.status]">{{ statusText(row.status) }}</text>
        </view>
        <view class="td w-ops">
          <text
            :class="['link', row.status === 1 ? 'link-disabled' : '']"
            @click="row.status !== 1 && setStatus(row, 1)"
          >
            确认
          </text>
          <text
            :class="['link', 'link-danger', row.status === 2 ? 'link-disabled' : '']"
            @click="row.status !== 2 && setStatus(row, 2)"
          >
            驳回
          </text>
        </view>
      </view>

      <view v-if="!loading && !rows.length" class="empty">暂无匹配记录</view>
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
  name: 'match-table',
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      hasNext: false,
      currentPage: 1,
      statusLabels: ['全部状态', '待确认', '已确认', '已驳回'],
      statusIndex: 0,
      query: { page: 0, size: 10, status: null }
    }
  },
  mounted() {
    this.fetchList()
  },
  methods: {
    percent(score) {
      return Math.round(Number(score) * 100) + '%'
    },
    statusText(s) {
      return { 0: '待确认', 1: '已确认', 2: '已驳回' }[s] || '待确认'
    },
    onStatusChange(e) {
      this.statusIndex = Number(e.detail.value)
      const map = [null, 0, 1, 2]
      this.query.status = map[this.statusIndex]
      this.query.page = 0
      this.fetchList()
    },
    async fetchList() {
      this.loading = true
      try {
        const data = await api.matchList(this.query)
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
    async setStatus(row, status) {
      try {
        await api.updateMatchStatus(row.id, status)
        row.status = status
        uni.showToast({ title: status === 1 ? '已确认匹配' : '已驳回匹配', icon: 'success' })
      } catch (e) {
        /* 已统一提示 */
      }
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

.select {
  min-width: 120px;
  height: 34px;
  margin-right: 10px;
  padding: 0 12px;
  font-size: 13px;
  line-height: 34px;
  color: #3a4152;
  background: #f7f9fc;
  border: 1px solid #e6eaf3;
  border-radius: 6px;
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
  padding: 9px 6px;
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
  width: 56px;
}

.w-time {
  width: 160px;
}

.w-score {
  display: flex;
  align-items: center;
  width: 150px;
}

.w-type {
  width: 96px;
}

.w-state {
  width: 84px;
}

.w-ops {
  width: 110px;
}

.flex1 {
  flex: 1;
  min-width: 0;
}

.flex-reason {
  flex: 1.2;
  min-width: 0;
}

.ellipsis {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.progress {
  flex: 1;
  height: 8px;
  border-radius: 4px;
  background: #eef1f7;
  overflow: hidden;
}

.progress-inner {
  height: 100%;
  border-radius: 4px;
  background: linear-gradient(90deg, #2f6fed, #4b8bff);
}

.percent-text {
  width: 42px;
  margin-left: 8px;
  font-size: 12px;
  color: #6b7280;
  text-align: right;
}

.tag {
  display: inline-block;
  padding: 2px 8px;
  font-size: 12px;
  border-radius: 4px;
  white-space: nowrap;
}

.tag-ai {
  color: #15803d;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
}

.tag-rule {
  color: #b45309;
  background: #fffbeb;
  border: 1px solid #fde68a;
}

.tag-s0 {
  color: #6b7280;
  background: #f3f4f6;
  border: 1px solid #e5e7eb;
}

.tag-s1 {
  color: #15803d;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
}

.tag-s2 {
  color: #b91c1c;
  background: #fef2f2;
  border: 1px solid #fecaca;
}

.link {
  margin-right: 14px;
  font-size: 13px;
  color: #2f6fed;
  cursor: pointer;
}

.link-danger {
  color: #e74c3c;
}

.link-disabled {
  color: #c0c6d4;
  cursor: not-allowed;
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
