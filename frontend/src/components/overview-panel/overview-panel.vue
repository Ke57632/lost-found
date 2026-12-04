<template>
  <view class="overview">
    <view class="kpi-grid">
      <view class="kpi-card" style="--accent: #2f6fed">
        <view class="kpi-label">失物登记总数</view>
        <view class="kpi-value">{{ overview.totalLost }}</view>
        <view class="kpi-foot">待寻找 {{ overview.pendingLost }} 件</view>
      </view>
      <view class="kpi-card" style="--accent: #16a34a">
        <view class="kpi-label">拾物登记总数</view>
        <view class="kpi-value">{{ overview.totalFound }}</view>
        <view class="kpi-foot">待认领 {{ overview.pendingFound }} 件</view>
      </view>
      <view class="kpi-card" style="--accent: #7c3aed">
        <view class="kpi-label">AI 匹配次数</view>
        <view class="kpi-value">{{ overview.matchCount }}</view>
        <view class="kpi-foot">累计生成匹配记录</view>
      </view>
      <view class="kpi-card" style="--accent: #f59e0b">
        <view class="kpi-label">匹配成功率</view>
        <view class="kpi-value">{{ overview.successRate }}%</view>
        <view class="kpi-foot">今日新增 {{ overview.todayNew }} 条信息</view>
      </view>
      <view class="kpi-card" style="--accent: #ef4444">
        <view class="kpi-label">平均找回时长</view>
        <view class="kpi-value">{{ overview.avgRecoveryHours }}h</view>
        <view class="kpi-foot">按已核销认领统计</view>
      </view>
    </view>

    <view class="chart-row">
      <view class="panel trend-panel">
        <view class="panel-head">
          <view>
            <view class="panel-title">近 7 天发布趋势</view>
            <view class="panel-desc">失物与拾物每日新增数量</view>
          </view>
          <view class="refresh" @click="loadAll">刷新</view>
        </view>
        <view class="chart-box"><lf-chart :option="trendOption" /></view>
      </view>

      <view class="panel category-panel">
        <view class="panel-head">
          <view>
            <view class="panel-title">物品类别占比</view>
            <view class="panel-desc">按类别统计全部信息</view>
          </view>
        </view>
        <view class="chart-box"><lf-chart :option="categoryOption" /></view>
      </view>
    </view>

    <view class="panel">
      <view class="panel-head">
        <view>
          <view class="panel-title">最近匹配记录</view>
          <view class="panel-desc">AI 自动生成的失物-拾物匹配结果</view>
        </view>
      </view>

      <view class="table">
        <view class="tr th">
          <view class="td w-time">匹配时间</view>
          <view class="td flex1">失物信息</view>
          <view class="td flex1">拾物信息</view>
          <view class="td w-score">置信度</view>
          <view class="td w-type">来源</view>
          <view class="td w-state">状态</view>
        </view>
        <view v-for="row in recent" :key="row.id" class="tr">
          <view class="td w-time" data-label="匹配时间">{{ row.createTime }}</view>
          <view class="td flex1 ellipsis" data-label="失物信息">{{ row.lostTitle }}</view>
          <view class="td flex1 ellipsis" data-label="拾物信息">{{ row.foundTitle }}</view>
          <view class="td w-score" data-label="置信度">
            <view class="progress">
              <view class="progress-inner" :style="{ width: percent(row.score) }"></view>
            </view>
            <text class="percent-text">{{ percent(row.score) }}</text>
          </view>
          <view class="td w-type" data-label="来源">
            <text :class="['tag', row.matchType === 1 ? 'tag-ai' : 'tag-rule']">
              {{ row.matchType === 1 ? 'AI 匹配' : '规则兜底' }}
            </text>
          </view>
          <view class="td w-state" data-label="状态">
            <text :class="['tag', 'tag-s' + row.status]">{{ statusText(row.status) }}</text>
          </view>
        </view>
        <view v-if="!recent.length" class="empty">暂无匹配记录</view>
      </view>
    </view>
  </view>
</template>

<script>
import * as echarts from 'echarts'
import { api } from '@/utils/request.js'

export default {
  data() {
    return {
      overview: {
        totalLost: 0,
        totalFound: 0,
        matchCount: 0,
        successRate: 0,
        todayNew: 0,
        pendingLost: 0,
        pendingFound: 0,
        avgRecoveryHours: 0
      },
      trend: [],
      category: [],
      recent: [],
      timer: null
    }
  },
  computed: {
    trendOption() {
      return {
        tooltip: { trigger: 'axis' },
        legend: { data: ['失物', '拾物'], right: 10, top: 0 },
        grid: { left: 40, right: 20, top: 40, bottom: 30 },
        xAxis: {
          type: 'category',
          boundaryGap: false,
          data: this.trend.map((d) => d.date),
          axisLine: { lineStyle: { color: '#dfe4ee' } },
          axisLabel: { color: '#8b93a7' }
        },
        yAxis: {
          type: 'value',
          minInterval: 1,
          splitLine: { lineStyle: { color: '#f0f2f7' } },
          axisLabel: { color: '#8b93a7' }
        },
        series: [
          {
            name: '失物',
            type: 'line',
            smooth: true,
            symbolSize: 7,
            data: this.trend.map((d) => d.lost),
            itemStyle: { color: '#2f6fed' },
            lineStyle: { width: 3 },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(47,111,237,.28)' },
                { offset: 1, color: 'rgba(47,111,237,0)' }
              ])
            }
          },
          {
            name: '拾物',
            type: 'line',
            smooth: true,
            symbolSize: 7,
            data: this.trend.map((d) => d.found),
            itemStyle: { color: '#16a34a' },
            lineStyle: { width: 3 },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(22,163,74,.22)' },
                { offset: 1, color: 'rgba(22,163,74,0)' }
              ])
            }
          }
        ]
      }
    },
    categoryOption() {
      return {
        tooltip: { trigger: 'item', formatter: '{b}: {c} 件 ({d}%)' },
        legend: {
          type: 'scroll',
          orient: 'vertical',
          right: 0,
          top: 'center',
          itemWidth: 10,
          itemHeight: 10
        },
        color: ['#2f6fed', '#00b4d8', '#7c3aed', '#16a34a', '#f59e0b', '#ef4444', '#64748b'],
        series: [
          {
            type: 'pie',
            radius: ['48%', '72%'],
            center: ['36%', '50%'],
            itemStyle: { borderColor: '#fff', borderWidth: 2 },
            label: { show: false },
            data: this.category
          }
        ]
      }
    }
  },
  mounted() {
    this.loadAll()
    this.timer = setInterval(this.loadAll, 30000)
  },
  beforeUnmount() {
    clearInterval(this.timer)
  },
  methods: {
    percent(score) {
      return Math.round(Number(score) * 100) + '%'
    },
    statusText(s) {
      return { 0: '待确认', 1: '已确认', 2: '已驳回' }[s] || '待确认'
    },
    async loadAll() {
      const results = await Promise.allSettled([
        api.overview(),
        api.trend(7),
        api.category(),
        api.recent(10)
      ])
      const [o, t, c, r] = results
      if (o.status === 'fulfilled' && o.value) this.overview = o.value
      if (t.status === 'fulfilled') this.trend = t.value || []
      if (c.status === 'fulfilled') this.category = c.value || []
      if (r.status === 'fulfilled') this.recent = r.value || []
    }
  }
}
</script>

<style scoped>
.kpi-grid {
  display: flex;
  margin-bottom: 16px;
}

.kpi-card {
  position: relative;
  flex: 1;
  margin-right: 16px;
  padding: 20px 22px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(31, 36, 48, 0.05);
  overflow: hidden;
}

.kpi-card:last-child {
  margin-right: 0;
}

.kpi-card::after {
  content: '';
  position: absolute;
  right: -30px;
  top: -30px;
  width: 110px;
  height: 110px;
  border-radius: 50%;
  background: var(--accent, #2f6fed);
  opacity: 0.08;
}

.kpi-label {
  font-size: 13px;
  color: #8b93a7;
}

.kpi-value {
  margin-top: 8px;
  font-size: 30px;
  font-weight: 700;
  color: var(--accent, #2f6fed);
  font-family: 'Bahnschrift', Consolas, monospace;
}

.kpi-foot {
  margin-top: 6px;
  font-size: 12px;
  color: #aab1c0;
}

.chart-row {
  display: flex;
  margin-bottom: 16px;
}

.trend-panel {
  flex: 2;
  margin-right: 16px;
}

.category-panel {
  flex: 1;
}

.panel {
  display: flex;
  flex-direction: column;
  padding: 18px 20px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(31, 36, 48, 0.05);
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2430;
}

.panel-desc {
  margin-top: 4px;
  font-size: 12px;
  color: #8b93a7;
}

.refresh {
  padding: 6px 14px;
  font-size: 12px;
  color: #2f6fed;
  background: #eef4ff;
  border-radius: 6px;
  cursor: pointer;
}

.chart-box {
  height: 300px;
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
  padding-right: 12px;
  color: #3a4152;
}

.w-time {
  width: 170px;
}

.w-score {
  display: flex;
  align-items: center;
  width: 170px;
}

.w-type {
  width: 100px;
}

.w-state {
  width: 90px;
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
  transition: width 0.5s ease;
}

.percent-text {
  width: 44px;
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

.empty {
  padding: 28px 0;
  font-size: 13px;
  color: #aab1c0;
  text-align: center;
}
</style>
