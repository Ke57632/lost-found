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
        <view class="td flex1">失物</view>
        <view class="td flex1">拾物</view>
        <view class="td w-user">认领人</view>
        <view class="td w-user">拾主</view>
        <view class="td w-time">申请时间</view>
        <view class="td w-state">状态</view>
        <view class="td w-code">核销码</view>
        <view class="td w-ops">操作</view>
      </view>

      <view v-for="row in rows" :key="row.id" class="tr">
        <view class="td w-id" data-label="ID">{{ row.id }}</view>
        <view class="td flex1 ellipsis" data-label="失物">
          <text class="title">{{ row.lostTitle }}</text>
          <text class="meta">{{ row.category }} · {{ row.location }}</text>
        </view>
        <view class="td flex1 ellipsis" data-label="拾物">{{ row.foundTitle }}</view>
        <view class="td w-user" data-label="认领人">{{ row.claimantName }}</view>
        <view class="td w-user" data-label="拾主">{{ row.keeperName }}</view>
        <view class="td w-time" data-label="申请时间">{{ row.createTime }}</view>
        <view class="td w-state" data-label="状态">
          <text :class="['tag', 'tag-s' + row.status]">{{ statusText(row.status) }}</text>
        </view>
        <view class="td w-code" data-label="核销码">
          <text v-if="row.verifyCode" class="code">{{ row.verifyCode }}</text>
          <text v-else class="muted">-</text>
        </view>
        <view class="td w-ops">
          <template v-if="row.status === 0">
            <text class="link" @click="openAudit(row, true)">通过</text>
            <text class="link link-danger" @click="openAudit(row, false)">驳回</text>
          </template>
          <text v-else-if="row.status === 1" class="link" @click="openVerify(row)">核销</text>
          <text v-else class="muted">已办结</text>
        </view>
      </view>

      <view v-if="!loading && !rows.length" class="empty">暂无认领记录</view>
    </view>

    <view class="pager">
      <text class="pager-info">共 {{ total }} 条，第 {{ currentPage }} 页</text>
      <view class="btn btn-plain" :class="{ disabled: query.page === 0 }" @click="prevPage">上一页</view>
      <view class="btn btn-plain" :class="{ disabled: !hasNext }" @click="nextPage">下一页</view>
    </view>

    <!-- 审核 / 核销弹层 -->
    <view v-if="dialogVisible" class="mask" @click="dialogVisible = false">
      <view class="dialog" @click.stop>
        <view class="dialog-head">
          <text class="dialog-title">{{ dialogMode === 'audit' ? (auditApproved ? '通过认领申请' : '驳回认领申请') : '线下核销' }}</text>
          <text class="dialog-close" @click="dialogVisible = false">✕</text>
        </view>

        <view class="dialog-body">
          <view class="detail">
            <view class="detail-row"><text class="label">失物</text><text>{{ current.lostTitle }}</text></view>
            <view class="detail-row"><text class="label">拾物</text><text>{{ current.foundTitle }}</text></view>
            <view class="detail-row"><text class="label">认领人</text><text>{{ current.claimantName }}</text></view>
            <view class="detail-row"><text class="label">拾主</text><text>{{ current.keeperName }}</text></view>
            <view v-if="current.claimDesc" class="detail-row full">
              <text class="label">认领说明</text><text>{{ current.claimDesc }}</text>
            </view>
          </view>

          <template v-if="dialogMode === 'audit'">
            <view class="field">
              <text class="field-label">审核意见（选填）</text>
              <textarea v-model="remark" class="textarea" maxlength="255" placeholder="例如：请携带学生证到失物招领处领取" />
            </view>
            <view v-if="auditApproved" class="tip">通过后系统会生成 6 位核销码并通知认领人；线下核销时由拾主录入。</view>
          </template>

          <template v-else>
            <view class="tip">认领人出示的核销码：<text class="code">{{ current.verifyCode || '—' }}</text></view>
            <view class="field">
              <text class="field-label">录入核销码</text>
              <input v-model="code" class="input" maxlength="10" placeholder="管理员可留空直接核销" />
            </view>
          </template>
        </view>

        <view class="dialog-foot">
          <view class="btn" @click="dialogVisible = false">取消</view>
          <view class="btn btn-primary" :class="{ disabled: submitting }" @click="submitDialog">
            {{ submitting ? '提交中…' : '确认' }}
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { api } from '@/utils/request.js'

export default {
  name: 'claim-table',
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      hasNext: false,
      currentPage: 1,
      statusLabels: ['全部状态', '待审核', '已通过', '已驳回', '已核销'],
      statusIndex: 0,
      query: { page: 0, size: 10, status: null },
      dialogVisible: false,
      dialogMode: 'audit',
      auditApproved: true,
      current: {},
      remark: '',
      code: '',
      submitting: false
    }
  },
  mounted() {
    this.fetchList()
  },
  methods: {
    statusText(s) {
      return { 0: '待审核', 1: '已通过', 2: '已驳回', 3: '已核销' }[s] || '待审核'
    },
    onStatusChange(e) {
      this.statusIndex = Number(e.detail.value)
      const map = [null, 0, 1, 2, 3]
      this.query.status = map[this.statusIndex]
      this.query.page = 0
      this.fetchList()
    },
    async fetchList() {
      this.loading = true
      try {
        const data = await api.adminClaims(this.query)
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
    openAudit(row, approved) {
      this.current = row
      this.dialogMode = 'audit'
      this.auditApproved = approved
      this.remark = row.auditRemark || ''
      this.dialogVisible = true
    },
    openVerify(row) {
      this.current = row
      this.dialogMode = 'verify'
      this.code = ''
      this.dialogVisible = true
    },
    async submitDialog() {
      if (this.submitting) return
      const user = uni.getStorageSync('lf_user')
      let operatorId = 4
      try {
        operatorId = JSON.parse(user || '{}').id || 4
      } catch (e) {
        /* 使用默认管理员 */
      }
      this.submitting = true
      try {
        if (this.dialogMode === 'audit') {
          await api.adminAuditClaim(this.current.id, {
            operatorId,
            approved: this.auditApproved,
            remark: this.remark.trim()
          })
          uni.showToast({ title: this.auditApproved ? '已通过认领' : '已驳回认领', icon: 'success' })
        } else {
          await api.adminVerifyClaim(this.current.id, {
            operatorId,
            code: this.code.trim()
          })
          uni.showToast({ title: '核销完成', icon: 'success' })
        }
        this.dialogVisible = false
        this.fetchList()
      } catch (e) {
        /* 已统一提示 */
      } finally {
        this.submitting = false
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
  overflow-x: auto;
}

.toolbar { display: flex; align-items: center; margin-bottom: 14px; }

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

.btn-primary { color: #ffffff; background: #2f6fed; border-color: #2f6fed; }
.btn-plain { background: #f7f9fc; }
.btn.disabled { opacity: 0.6; cursor: not-allowed; }
.spacer { flex: 1; }

.table { font-size: 13px; min-width: 1160px; }
.tr { display: flex; align-items: center; padding: 9px 6px; border-bottom: 1px solid #f0f2f7; }
.th { font-size: 12px; color: #8b93a7; background: #fafbfd; }
.td { padding-right: 10px; color: #3a4152; }

.w-id { width: 50px; }
.w-user { width: 90px; }
.w-time { width: 150px; font-family: Consolas, monospace; font-size: 12px; color: #6b7280; }
.w-state { width: 78px; }
.w-code { width: 84px; }
.w-ops { width: 118px; }
.flex1 { flex: 1; min-width: 0; }

.title { display: block; font-weight: 500; }
.meta { display: block; margin-top: 2px; font-size: 11px; color: #9aa4b5; }
.ellipsis { overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.muted { color: #a5adba; }
.code { font-family: Consolas, monospace; font-weight: 600; color: #2f6fed; letter-spacing: 1px; }

.tag { display: inline-block; padding: 2px 8px; font-size: 12px; border-radius: 4px; white-space: nowrap; }
.tag-s0 { color: #b45309; background: #fffbeb; border: 1px solid #fde68a; }
.tag-s1 { color: #1d4ed8; background: #eff6ff; border: 1px solid #bfdbfe; }
.tag-s2 { color: #b91c1c; background: #fef2f2; border: 1px solid #fecaca; }
.tag-s3 { color: #15803d; background: #f0fdf4; border: 1px solid #bbf7d0; }

.link { margin-right: 10px; color: #2f6fed; cursor: pointer; }
.link-danger { color: #e5484d; }

.pager { display: flex; align-items: center; justify-content: flex-end; padding-top: 14px; }
.pager-info { margin-right: 14px; font-size: 12px; color: #8b93a7; }
.empty { padding: 28px 0; text-align: center; color: #a5adba; }

.mask {
  position: fixed; inset: 0; z-index: 99;
  display: flex; align-items: center; justify-content: center;
  background: rgba(15, 27, 45, 0.45);
}
.dialog {
  width: 520px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 20px 60px rgba(15, 27, 45, 0.25);
  overflow: hidden;
}
.dialog-head {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #eef1f7;
}
.dialog-title { font-size: 16px; font-weight: 600; color: #1f2430; }
.dialog-close { color: #9aa4b5; cursor: pointer; }
.dialog-body { padding: 18px 20px; }
.dialog-foot { display: flex; justify-content: flex-end; padding: 14px 20px; background: #fafbfd; border-top: 1px solid #eef1f7; }

.detail { margin-bottom: 14px; padding: 12px 14px; background: #f8fafd; border-radius: 8px; }
.detail-row { display: flex; margin-bottom: 6px; font-size: 13px; color: #3a4152; }
.detail-row:last-child { margin-bottom: 0; }
.detail-row.full { display: block; }
.detail-row .label { flex: 0 0 62px; color: #8b93a7; }

.field { margin-top: 12px; }
.field-label { display: block; margin-bottom: 8px; font-size: 13px; color: #3c4658; }
.input, .textarea {
  width: 100%; box-sizing: border-box;
  padding: 10px 12px;
  font-size: 13px;
  color: #1f2430;
  background: #f8fafd;
  border: 1px solid #e6eaf3;
  border-radius: 8px;
}
.textarea { height: 74px; line-height: 1.6; }
.tip { margin-top: 12px; font-size: 12px; line-height: 1.6; color: #8b93a7; }
</style>
