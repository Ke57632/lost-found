<template>
  <view class="page-card">
    <view class="toolbar">
      <picker :range="statusLabels" :value="statusIndex" @change="onStatusChange">
        <view class="select">{{ statusLabels[statusIndex] }}</view>
      </picker>

      <picker :range="categoryLabels" :value="categoryIndex" @change="onCategoryChange">
        <view class="select">{{ categoryLabels[categoryIndex] }}</view>
      </picker>

      <input
        v-model="query.keyword"
        class="search"
        placeholder="搜索标题 / 描述"
        placeholder-class="ph"
        @confirm="reload"
      />

      <view class="btn btn-primary" @click="reload">查询</view>
      <view class="btn" @click="reset">重置</view>
      <view class="spacer"></view>
      <view class="btn btn-plain" @click="fetchList">刷新</view>
    </view>

    <view class="table">
      <view class="tr th">
        <view class="td w-id">ID</view>
        <view class="td w-img">图片</view>
        <view class="td flex-title">物品名称</view>
        <view class="td w-cat">类别</view>
        <view class="td flex-loc">地点</view>
        <view class="td w-time">{{ type === 'lost' ? '丢失时间' : '拾取时间' }}</view>
        <view class="td w-state">状态</view>
        <view class="td w-create">发布时间</view>
        <view class="td w-ops">操作</view>
      </view>

      <view v-for="row in rows" :key="row.id" class="tr">
        <view class="td w-id" data-label="ID">{{ row.id }}</view>
        <view class="td w-img" data-label="图片">
          <image
            v-if="row.imageUrl"
            :src="row.imageUrl"
            mode="aspectFill"
            class="thumb"
            @click="preview(row.imageUrl)"
          />
          <text v-else class="no-img">无</text>
        </view>
        <view class="td flex-title ellipsis" data-label="物品名称">{{ row.title }}</view>
        <view class="td w-cat" data-label="类别">{{ row.category }}</view>
        <view class="td flex-loc ellipsis" data-label="地点">{{ row.location }}</view>
        <view class="td w-time" :data-label="type === 'lost' ? '丢失时间' : '拾取时间'">{{ row.lostTime || row.foundTime }}</view>
        <view class="td w-state" data-label="状态">
          <text :class="['tag', 'tag-s' + row.status]">{{ statusText(row.status) }}</text>
        </view>
        <view class="td w-create" data-label="发布时间">{{ row.createTime }}</view>
        <view class="td w-ops">
          <text class="link" @click="openDetail(row)">详情</text>
          <text class="link" @click="chooseStatus(row)">状态</text>
          <text class="link link-danger" @click="remove(row)">删除</text>
        </view>
      </view>

      <view v-if="!loading && !rows.length" class="empty">暂无数据</view>
    </view>

    <view class="pager">
      <text class="pager-info">共 {{ total }} 条，第 {{ currentPage }} 页</text>
      <view class="btn btn-plain" :class="{ disabled: query.page === 0 }" @click="prevPage">上一页</view>
      <view class="btn btn-plain" :class="{ disabled: !hasNext }" @click="nextPage">下一页</view>
    </view>

    <!-- 详情弹层 -->
    <view v-if="detailVisible" class="mask" @click="detailVisible = false">
      <view class="dialog" @click.stop>
        <view class="dialog-head">
          <text class="dialog-title">详细信息</text>
          <text class="dialog-close" @click="detailVisible = false">✕</text>
        </view>

        <view v-if="detail" class="dialog-body">
          <view class="desc-row">
            <view class="desc-item"><text class="desc-label">ID</text><text>{{ detail.id }}</text></view>
            <view class="desc-item"><text class="desc-label">类别</text><text>{{ detail.category }}</text></view>
          </view>
          <view class="desc-row full">
            <view class="desc-item"><text class="desc-label">物品名称</text><text>{{ detail.title }}</text></view>
          </view>
          <view class="desc-row">
            <view class="desc-item"><text class="desc-label">地点</text><text>{{ detail.location }}</text></view>
            <view class="desc-item">
              <text class="desc-label">{{ type === 'lost' ? '丢失时间' : '拾取时间' }}</text>
              <text>{{ detail.lostTime || detail.foundTime }}</text>
            </view>
          </view>
          <view class="desc-row">
            <view class="desc-item"><text class="desc-label">联系方式</text><text>{{ detail.contact || '未填写' }}</text></view>
            <view class="desc-item"><text class="desc-label">发布用户</text><text>{{ detail.userId }}</text></view>
          </view>
          <view class="desc-row full">
            <view class="desc-item"><text class="desc-label">描述</text><text>{{ detail.description || '无' }}</text></view>
          </view>
          <view class="desc-row">
            <view class="desc-item">
              <text class="desc-label">状态</text>
              <text :class="['tag', 'tag-s' + detail.status]">{{ statusText(detail.status) }}</text>
            </view>
            <view class="desc-item"><text class="desc-label">发布时间</text><text>{{ detail.createTime }}</text></view>
          </view>

          <image
            v-if="detail.imageUrl"
            :src="detail.imageUrl"
            mode="aspectFit"
            class="detail-img"
            @click="preview(detail.imageUrl)"
          />
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { api } from '@/utils/request.js'

const STATUS_LABELS = ['全部状态', '待处理', '已匹配', '已完成', '已关闭']
const CATEGORY_LABELS = ['全部类别', '证件', '电子产品', '书籍', '衣物', '钥匙', '运动器材', '其他']

export default {
  name: 'item-table',
  props: {
    type: {
      type: String,
      default: 'lost'
    }
  },
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      hasNext: false,
      currentPage: 1,
      statusLabels: STATUS_LABELS,
      statusIndex: 0,
      categoryLabels: CATEGORY_LABELS,
      categoryIndex: 0,
      query: {
        page: 0,
        size: 10,
        status: null,
        category: '',
        keyword: ''
      },
      detailVisible: false,
      detail: null
    }
  },
  mounted() {
    this.fetchList()
  },
  methods: {
    statusText(s) {
      if (this.type === 'lost') {
        return { 0: '待寻找', 1: '已匹配', 2: '已找到', 3: '已关闭' }[s] || '未知'
      }
      return { 0: '待认领', 1: '已匹配', 2: '已归还', 3: '已关闭' }[s] || '未知'
    },
    onStatusChange(e) {
      this.statusIndex = Number(e.detail.value)
      const map = [null, 0, 1, 2, 3]
      this.query.status = map[this.statusIndex]
      this.reload()
    },
    onCategoryChange(e) {
      this.categoryIndex = Number(e.detail.value)
      this.query.category = this.categoryIndex === 0 ? '' : CATEGORY_LABELS[this.categoryIndex]
      this.reload()
    },
    async fetchList() {
      this.loading = true
      try {
        const params = {
          page: this.query.page,
          size: this.query.size,
          status: this.query.status,
          category: this.query.category || undefined,
          keyword: this.query.keyword || undefined
        }
        const data =
          this.type === 'lost' ? await api.lostList(params) : await api.foundList(params)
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
    reset() {
      this.statusIndex = 0
      this.categoryIndex = 0
      this.query.status = null
      this.query.category = ''
      this.query.keyword = ''
      this.reload()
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
    openDetail(row) {
      this.detail = row
      this.detailVisible = true
    },
    preview(url) {
      if (!url) return
      uni.previewImage({ urls: [url], current: url })
    },
    chooseStatus(row) {
      const options =
        this.type === 'lost'
          ? ['待处理', '已匹配', '已找到', '已关闭']
          : ['待认领', '已匹配', '已归还', '已关闭']
      uni.showActionSheet({
        itemList: options,
        success: (res) => this.changeStatus(row, res.tapIndex)
      })
    },
    async changeStatus(row, status) {
      try {
        if (this.type === 'lost') {
          await api.updateLostStatus(row.id, status)
        } else {
          await api.updateFoundStatus(row.id, status)
        }
        row.status = status
        uni.showToast({ title: '状态已更新', icon: 'success' })
      } catch (e) {
        /* 已统一提示 */
      }
    },
    remove(row) {
      uni.showModal({
        title: '删除确认',
        content: '删除后不可恢复，确定删除这条记录吗？',
        confirmColor: '#e74c3c',
        success: async (res) => {
          if (!res.confirm) return
          try {
            if (this.type === 'lost') {
              await api.deleteLost(row.id)
            } else {
              await api.deleteFound(row.id)
            }
            uni.showToast({ title: '删除成功', icon: 'success' })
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

.search {
  width: 220px;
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
  width: 60px;
}

.w-img {
  width: 66px;
}

.w-cat {
  width: 86px;
}

.w-time {
  width: 160px;
}

.w-state {
  width: 86px;
}

.w-create {
  width: 160px;
}

.w-ops {
  width: 150px;
}

.flex-title {
  flex: 1.2;
  min-width: 0;
}

.flex-loc {
  flex: 1;
  min-width: 0;
}

.ellipsis {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.thumb {
  width: 40px;
  height: 40px;
  border-radius: 6px;
}

.no-img {
  font-size: 12px;
  color: #c0c6d4;
}

.tag {
  display: inline-block;
  padding: 2px 8px;
  font-size: 12px;
  border-radius: 4px;
  white-space: nowrap;
}

.tag-s0 {
  color: #b45309;
  background: #fffbeb;
  border: 1px solid #fde68a;
}

.tag-s1 {
  color: #1d4ed8;
  background: #eff6ff;
  border: 1px solid #bfdbfe;
}

.tag-s2 {
  color: #15803d;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
}

.tag-s3 {
  color: #6b7280;
  background: #f3f4f6;
  border: 1px solid #e5e7eb;
}

.link {
  margin-right: 12px;
  font-size: 13px;
  color: #2f6fed;
  cursor: pointer;
}

.link-danger {
  color: #e74c3c;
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

/* 弹层 */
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
  width: 640px;
  max-height: 80vh;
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
}

.dialog-close {
  font-size: 16px;
  color: #8b93a7;
  cursor: pointer;
}

.dialog-body {
  padding: 16px 20px 22px;
}

.desc-row {
  display: flex;
  border-bottom: 1px solid #f0f2f7;
}

.desc-row.full {
  display: block;
}

.desc-item {
  flex: 1;
  padding: 10px 4px;
  font-size: 13px;
  color: #3a4152;
}

.desc-label {
  display: inline-block;
  width: 80px;
  color: #8b93a7;
}

.detail-img {
  width: 100%;
  height: 220px;
  margin-top: 14px;
  border-radius: 8px;
  background: #f7f9fc;
}
</style>
