<template>
  <view class="viewport">
    <view class="screen" :style="screenStyle">
      <view class="bg-glow"></view>

      <!-- 顶部标题栏 -->
      <view class="header">
        <view class="header-left">
          <view class="logo">🔍</view>
          <view class="titles">
            <view class="title">校园失物招领智能匹配系统</view>
            <view class="subtitle">CAMPUS LOST &amp; FOUND · AI MATCHING DASHBOARD</view>
          </view>
        </view>

        <view class="header-right">
          <view class="today">
            <text class="today-label">今日新增</text>
            <text class="today-value">+{{ overview.todayNew }}</text>
          </view>
          <view class="clock">
            <view class="clock-time">{{ clockTime }}</view>
            <view class="clock-date">{{ clockDate }}</view>
          </view>
        </view>
      </view>

      <!-- 四个翻牌器 -->
      <view class="stats">
        <view class="stat-card" style="--accent: #00d4ff">
          <view class="stat-icon">🎒</view>
          <view class="stat-body">
            <view class="stat-value"><text class="num">{{ display.totalLost }}</text></view>
            <view class="stat-label">失物登记总数</view>
          </view>
        </view>
        <view class="stat-card" style="--accent: #22e0a1">
          <view class="stat-icon">🙌</view>
          <view class="stat-body">
            <view class="stat-value"><text class="num">{{ display.totalFound }}</text></view>
            <view class="stat-label">拾物登记总数</view>
          </view>
        </view>
        <view class="stat-card" style="--accent: #8b7bff">
          <view class="stat-icon">🤖</view>
          <view class="stat-body">
            <view class="stat-value"><text class="num">{{ display.matchCount }}</text></view>
            <view class="stat-label">AI 匹配次数</view>
          </view>
        </view>
        <view class="stat-card" style="--accent: #ffb547">
          <view class="stat-icon">📈</view>
          <view class="stat-body">
            <view class="stat-value">
              <text class="num">{{ display.successRate }}</text>
              <text class="suffix">%</text>
            </view>
            <view class="stat-label">匹配成功率</view>
          </view>
        </view>
      </view>

      <!-- 三张图表 -->
      <view class="charts">
        <view class="panel">
          <view class="panel-title">
            <text>近 7 天发布趋势</text>
            <text class="en">TREND</text>
          </view>
          <view class="chart-wrap"><lf-chart :option="trendOption" /></view>
        </view>

        <view class="panel">
          <view class="panel-title">
            <text>区域分布 TOP5</text>
            <text class="en">LOCATION</text>
          </view>
          <view class="chart-wrap"><lf-chart :option="locationOption" /></view>
        </view>

        <view class="panel">
          <view class="panel-title">
            <text>物品类别占比</text>
            <text class="en">CATEGORY</text>
          </view>
          <view class="chart-wrap"><lf-chart :option="categoryOption" /></view>
        </view>
      </view>

      <!-- 最近匹配记录 -->
      <view class="bottom">
        <view class="panel">
          <view class="panel-title">
            <text>最近匹配记录</text>
            <text class="en">LIVE MATCHES</text>
            <view class="live">
              <view class="dot"></view>
              <text>{{ statusText }}</text>
            </view>
          </view>

          <view class="table">
            <view class="tr th">
              <view class="td time">匹配时间</view>
              <view class="td lost">失物信息</view>
              <view class="td arrow"></view>
              <view class="td found">匹配到的拾物</view>
              <view class="td score">置信度</view>
              <view class="td type">来源</view>
              <view class="td state">状态</view>
            </view>

            <view class="tbody">
              <view v-for="row in visibleRecent" :key="row.id" class="tr">
                <view class="td time">{{ row.createTime }}</view>
                <view class="td lost ellipsis">{{ row.lostTitle }}</view>
                <view class="td arrow">→</view>
                <view class="td found ellipsis">{{ row.foundTitle }}</view>
                <view class="td score">
                  <view class="bar">
                    <view class="bar-inner" :style="{ width: scoreWidth(row.score) }"></view>
                  </view>
                  <text class="score-text">{{ (Number(row.score) * 100).toFixed(0) }}%</text>
                </view>
                <view class="td type">
                  <text :class="['tag', row.matchType === 1 ? 'ai' : 'rule']">
                    {{ row.matchType === 1 ? 'AI 匹配' : '规则兜底' }}
                  </text>
                </view>
                <view class="td state">
                  <text :class="['state-tag', 's' + row.status]">{{ stateText(row.status) }}</text>
                </view>
              </view>

              <view v-if="!recent.length" class="empty">暂无匹配记录</view>
            </view>
          </view>
        </view>
      </view>

      <view v-if="error" class="error-tip">{{ error }}</view>
    </view>
  </view>
</template>

<script>
import * as echarts from 'echarts'
import { api } from '@/utils/request.js'

export default {
  data() {
    return {
      scale: 1,
      now: new Date(),
      overview: {
        totalLost: 0,
        totalFound: 0,
        matchCount: 0,
        successRate: 0,
        todayNew: 0
      },
      display: {
        totalLost: '0',
        totalFound: '0',
        matchCount: '0',
        successRate: '0.0'
      },
      trend: [],
      category: [],
      location: [],
      recent: [],
      offset: 0,
      error: '',
      statusText: '连接中',
      clockTimer: null,
      pollTimer: null,
      rotateTimer: null
    }
  },
  computed: {
    screenStyle() {
      return 'transform: translate(-50%, -50%) scale(' + this.scale + ')'
    },
    clockTime() {
      return this.now.toLocaleTimeString('zh-CN', { hour12: false })
    },
    clockDate() {
      return this.now.toLocaleDateString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        weekday: 'long'
      })
    },
    visibleRecent() {
      const list = this.recent
      const n = 6
      if (list.length <= n) return list
      return Array.from({ length: n }, (_, i) => list[(this.offset + i) % list.length])
    },
    axisCommon() {
      return {
        axisLine: { lineStyle: { color: '#20456e' } },
        axisTick: { show: false },
        axisLabel: { color: '#8fb6da', fontSize: 11 }
      }
    },
    trendOption() {
      return {
        backgroundColor: 'transparent',
        tooltip: {
          trigger: 'axis',
          backgroundColor: 'rgba(6,19,37,.92)',
          borderColor: 'rgba(0,212,255,.3)',
          textStyle: { color: '#e6f2ff', fontSize: 12 }
        },
        legend: {
          data: ['失物', '拾物'],
          right: 8,
          top: 0,
          itemWidth: 10,
          itemHeight: 10,
          textStyle: { color: '#8fb6da', fontSize: 11 }
        },
        grid: { left: 44, right: 18, top: 38, bottom: 26 },
        xAxis: Object.assign(
          { type: 'category', boundaryGap: false, data: this.trend.map((d) => d.date) },
          this.axisCommon
        ),
        yAxis: {
          type: 'value',
          minInterval: 1,
          splitLine: { lineStyle: { color: 'rgba(32,69,110,.5)' } },
          axisLabel: { color: '#8fb6da', fontSize: 11 }
        },
        series: [
          {
            name: '失物',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            data: this.trend.map((d) => d.lost),
            itemStyle: { color: '#00d4ff' },
            lineStyle: { width: 2.5, color: '#00d4ff' },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(0,212,255,.35)' },
                { offset: 1, color: 'rgba(0,212,255,0)' }
              ])
            }
          },
          {
            name: '拾物',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            data: this.trend.map((d) => d.found),
            itemStyle: { color: '#22e0a1' },
            lineStyle: { width: 2.5, color: '#22e0a1' },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(34,224,161,.3)' },
                { offset: 1, color: 'rgba(34,224,161,0)' }
              ])
            }
          }
        ]
      }
    },
    locationOption() {
      return {
        backgroundColor: 'transparent',
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          backgroundColor: 'rgba(6,19,37,.92)',
          borderColor: 'rgba(0,212,255,.3)',
          textStyle: { color: '#e6f2ff', fontSize: 12 }
        },
        grid: { left: 78, right: 48, top: 16, bottom: 20 },
        xAxis: {
          type: 'value',
          minInterval: 1,
          splitLine: { lineStyle: { color: 'rgba(32,69,110,.45)' } },
          axisLabel: { color: '#8fb6da', fontSize: 11 }
        },
        yAxis: {
          type: 'category',
          inverse: true,
          data: this.location.map((d) => d.name),
          axisLine: { lineStyle: { color: '#20456e' } },
          axisTick: { show: false },
          axisLabel: { color: '#b9d6f2', fontSize: 11 }
        },
        series: [
          {
            type: 'bar',
            barWidth: 12,
            data: this.location.map((d) => d.value),
            itemStyle: {
              borderRadius: [0, 6, 6, 0],
              color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                { offset: 0, color: '#2b7de9' },
                { offset: 1, color: '#00d4ff' }
              ])
            },
            label: { show: true, position: 'right', color: '#9fc0e0', fontSize: 11 }
          }
        ]
      }
    },
    categoryOption() {
      return {
        backgroundColor: 'transparent',
        tooltip: {
          trigger: 'item',
          backgroundColor: 'rgba(6,19,37,.92)',
          borderColor: 'rgba(0,212,255,.3)',
          textStyle: { color: '#e6f2ff', fontSize: 12 },
          formatter: '{b}: {c} 件 ({d}%)'
        },
        color: ['#00d4ff', '#2b7de9', '#8b7bff', '#22e0a1', '#ffb547', '#ff7a6b', '#5ad8f0'],
        legend: {
          type: 'scroll',
          orient: 'vertical',
          right: 6,
          top: 'center',
          itemWidth: 10,
          itemHeight: 10,
          textStyle: { color: '#8fb6da', fontSize: 11 }
        },
        series: [
          {
            type: 'pie',
            radius: ['46%', '70%'],
            center: ['36%', '52%'],
            avoidLabelOverlap: true,
            itemStyle: { borderColor: '#081a32', borderWidth: 2 },
            label: { color: '#cfe6ff', fontSize: 11 },
            labelLine: { length: 8, length2: 8, lineStyle: { color: '#20456e' } },
            data: this.category
          }
        ]
      }
    }
  },
  onLoad() {
    this.updateScale()
  },
  mounted() {
    // #ifdef H5
    window.addEventListener('resize', this.updateScale)
    // #endif
    this.loadAll()
    this.clockTimer = setInterval(() => {
      this.now = new Date()
    }, 1000)
    this.pollTimer = setInterval(this.loadAll, 15000)
    this.rotateTimer = setInterval(() => {
      if (this.recent.length > 6) {
        this.offset = (this.offset + 1) % this.recent.length
      }
    }, 3000)
  },
  beforeUnmount() {
    // #ifdef H5
    window.removeEventListener('resize', this.updateScale)
    // #endif
    clearInterval(this.clockTimer)
    clearInterval(this.pollTimer)
    clearInterval(this.rotateTimer)
  },
  methods: {
    updateScale() {
      // #ifdef H5
      this.scale = Math.min(window.innerWidth / 1920, window.innerHeight / 1080)
      // #endif
    },
    animateNumber(key, to, decimals) {
      const finalValue = decimals > 0 ? Number(to).toFixed(decimals) : String(Math.round(Number(to) || 0))
      // 直接展示终值，保证后台标签页 / rAF 被暂停时数字依然正确
      this.display[key] = finalValue
    },
    async loadAll() {
      const results = await Promise.allSettled([
        api.overview(),
        api.trend(7),
        api.category(),
        api.location(5),
        api.recent(10)
      ])
      const [o, t, c, l, r] = results
      let failed = false

      if (o.status === 'fulfilled' && o.value) {
        this.overview = o.value
        this.animateNumber('totalLost', Number(o.value.totalLost) || 0, 0)
        this.animateNumber('totalFound', Number(o.value.totalFound) || 0, 0)
        this.animateNumber('matchCount', Number(o.value.matchCount) || 0, 0)
        this.animateNumber('successRate', Number(o.value.successRate) || 0, 1)
      } else {
        failed = true
      }
      if (t.status === 'fulfilled') this.trend = t.value || []
      else failed = true
      if (c.status === 'fulfilled') this.category = c.value || []
      if (l.status === 'fulfilled') this.location = l.value || []
      if (r.status === 'fulfilled') this.recent = r.value || []

      if (failed) {
        this.error = '部分数据加载失败：请确认后端服务（http://localhost:8080）已启动'
        this.statusText = '连接异常'
      } else {
        this.error = ''
        this.statusText = '实时同步中'
      }
    },
    scoreWidth(score) {
      const v = Math.max(0, Math.min(1, Number(score) || 0))
      return (v * 100).toFixed(0) + '%'
    },
    stateText(s) {
      return { 0: '待确认', 1: '已确认', 2: '已驳回' }[s] || '待确认'
    }
  }
}
</script>

<style scoped>
.viewport {
  position: fixed;
  left: 0;
  top: 0;
  right: 0;
  bottom: 0;
  overflow: hidden;
  background: #050f1e;
}

.screen {
  position: absolute;
  left: 50%;
  top: 50%;
  display: flex;
  flex-direction: column;
  width: 1920px;
  height: 1080px;
  padding: 16px 22px 18px;
  background: radial-gradient(circle at 50% 0%, rgba(0, 100, 180, 0.28), transparent 55%),
    linear-gradient(180deg, #07182c 0%, #050f1e 100%);
  transform-origin: center center;
  overflow: hidden;
}

.bg-glow {
  position: absolute;
  left: 0;
  top: 0;
  right: 0;
  bottom: 0;
  background-image: linear-gradient(rgba(0, 150, 255, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 150, 255, 0.045) 1px, transparent 1px);
  background-size: 44px 44px;
  pointer-events: none;
}

/* 顶部 */
.header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex: 0 0 60px;
  padding: 0 8px;
  border-bottom: 1px solid rgba(0, 212, 255, 0.18);
}

.header-left {
  display: flex;
  align-items: center;
}

.logo {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  margin-right: 14px;
  font-size: 22px;
  border-radius: 12px;
  background: rgba(0, 212, 255, 0.1);
  border: 1px solid rgba(0, 212, 255, 0.35);
  box-shadow: 0 0 18px rgba(0, 212, 255, 0.25);
}

.title {
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 4px;
  white-space: nowrap;
  background: linear-gradient(90deg, #e6f2ff 0%, #00d4ff 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.subtitle {
  margin-top: 3px;
  font-size: 10px;
  letter-spacing: 2.5px;
  color: #5d84ad;
}

.header-right {
  display: flex;
  align-items: center;
}

.today {
  display: flex;
  align-items: baseline;
  margin-right: 22px;
  padding: 7px 16px;
  border-radius: 8px;
  background: rgba(0, 212, 255, 0.08);
  border: 1px solid rgba(0, 212, 255, 0.2);
}

.today-label {
  font-size: 12px;
  color: #8fb6da;
}

.today-value {
  margin-left: 8px;
  font-family: 'Bahnschrift', Consolas, monospace;
  font-size: 20px;
  font-weight: 700;
  color: #22e0a1;
  text-shadow: 0 0 12px rgba(34, 224, 161, 0.5);
}

.clock {
  text-align: right;
}

.clock-time {
  font-family: 'Bahnschrift', Consolas, monospace;
  font-size: 26px;
  font-weight: 600;
  letter-spacing: 1px;
  color: #cfe9ff;
}

.clock-date {
  margin-top: 2px;
  font-size: 11px;
  color: #6f96bd;
  letter-spacing: 1px;
}

/* 翻牌器 */
.stats {
  display: flex;
  flex: 0 0 96px;
  margin-top: 14px;
}

.stat-card {
  position: relative;
  display: flex;
  align-items: center;
  flex: 1;
  margin-right: 14px;
  padding: 0 26px;
  background: linear-gradient(135deg, rgba(10, 42, 78, 0.85), rgba(8, 26, 50, 0.85));
  border: 1px solid rgba(0, 212, 255, 0.22);
  border-radius: 10px;
  overflow: hidden;
}

.stat-card:last-child {
  margin-right: 0;
}

.stat-card::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: var(--accent);
  box-shadow: 0 0 14px var(--accent);
}

.stat-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  margin-right: 18px;
  font-size: 26px;
  border-radius: 12px;
  background: rgba(0, 212, 255, 0.1);
  border: 1px solid rgba(0, 212, 255, 0.2);
}

.stat-value {
  display: flex;
  align-items: baseline;
  font-family: 'DIN Alternate', 'Bahnschrift', 'Consolas', monospace;
  color: var(--accent);
  text-shadow: 0 0 16px rgba(0, 212, 255, 0.45);
}

.num {
  font-size: 34px;
  font-weight: 700;
  letter-spacing: 1px;
}

.suffix {
  margin-left: 4px;
  font-size: 16px;
}

.stat-label {
  margin-top: 4px;
  font-size: 13px;
  color: #8fb6da;
  letter-spacing: 1px;
}

/* 图表 */
.charts {
  display: flex;
  flex: 1;
  min-height: 0;
  margin-top: 14px;
}

.panel {
  position: relative;
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
  margin-right: 14px;
  padding: 12px 14px 8px;
  background: linear-gradient(180deg, rgba(10, 38, 68, 0.72) 0%, rgba(7, 22, 40, 0.78) 100%);
  border: 1px solid rgba(0, 212, 255, 0.18);
  border-radius: 10px;
  box-shadow: inset 0 0 30px rgba(0, 120, 200, 0.08);
}

.panel:last-child {
  margin-right: 0;
}

.panel::before {
  content: '';
  position: absolute;
  left: 12px;
  top: -1px;
  width: 60px;
  height: 2px;
  background: linear-gradient(90deg, #00d4ff, transparent);
}

.panel-title {
  display: flex;
  align-items: center;
  padding: 0 2px 8px;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 1px;
  color: #d6ecff;
}

.en {
  margin-left: 10px;
  font-size: 9px;
  letter-spacing: 2px;
  color: #4e7ba6;
}

.chart-wrap {
  flex: 1;
  min-height: 0;
}

.live {
  display: flex;
  align-items: center;
  margin-left: auto;
  font-size: 11px;
  font-weight: 400;
  color: #7fd7b8;
}

.dot {
  width: 6px;
  height: 6px;
  margin-right: 6px;
  background: #22e0a1;
  border-radius: 50%;
  box-shadow: 0 0 8px #22e0a1;
  animation: blink 1.6s infinite;
}

@keyframes blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.35;
  }
}

/* 底部表格 */
.bottom {
  display: flex;
  flex: 0 0 300px;
  min-height: 0;
  margin-top: 14px;
}

.table {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
  font-size: 13px;
}

.tr {
  display: flex;
  align-items: center;
  padding: 9px 6px;
  border-bottom: 1px solid rgba(32, 69, 110, 0.32);
}

.th {
  color: #6f96bd;
  font-size: 12px;
  letter-spacing: 1px;
  border-bottom: 1px solid rgba(0, 212, 255, 0.2);
}

.tbody {
  flex: 1;
  overflow: hidden;
}

.td {
  padding-right: 12px;
  color: #c2dcf3;
}

.td.time {
  width: 170px;
  color: #7fa6c9;
  font-family: Consolas, monospace;
  font-size: 12px;
}

.td.lost,
.td.found {
  flex: 1.1;
  min-width: 0;
}

.td.arrow {
  width: 40px;
  color: #2f6fed;
  text-align: center;
}

.td.score {
  display: flex;
  align-items: center;
  width: 170px;
}

.td.type {
  width: 110px;
}

.td.state {
  width: 90px;
}

.ellipsis {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.bar {
  flex: 1;
  height: 6px;
  border-radius: 3px;
  background: rgba(43, 125, 233, 0.2);
  overflow: hidden;
}

.bar-inner {
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #2b7de9, #00d4ff);
  box-shadow: 0 0 8px rgba(0, 212, 255, 0.6);
  transition: width 0.6s ease;
}

.score-text {
  width: 34px;
  margin-left: 8px;
  font-family: Consolas, monospace;
  font-size: 12px;
  color: #7fe6ff;
}

.tag {
  display: inline-block;
  padding: 2px 8px;
  font-size: 11px;
  border-radius: 4px;
}

.tag.ai {
  color: #b9a6ff;
  background: rgba(139, 123, 255, 0.16);
  border: 1px solid rgba(139, 123, 255, 0.35);
}

.tag.rule {
  color: #ffc46b;
  background: rgba(255, 181, 71, 0.14);
  border: 1px solid rgba(255, 181, 71, 0.3);
}

.state-tag {
  display: inline-block;
  padding: 2px 8px;
  font-size: 11px;
  border-radius: 4px;
}

.state-tag.s0 {
  color: #7fe6ff;
  background: rgba(0, 212, 255, 0.12);
  border: 1px solid rgba(0, 212, 255, 0.3);
}

.state-tag.s1 {
  color: #7fd7b8;
  background: rgba(34, 224, 161, 0.13);
  border: 1px solid rgba(34, 224, 161, 0.32);
}

.state-tag.s2 {
  color: #ff9b8f;
  background: rgba(255, 122, 107, 0.12);
  border: 1px solid rgba(255, 122, 107, 0.3);
}

.empty {
  padding: 24px 0;
  text-align: center;
  font-size: 13px;
  color: #4e7ba6;
}

.error-tip {
  position: absolute;
  left: 50%;
  bottom: 24px;
  transform: translateX(-50%);
  padding: 10px 20px;
  font-size: 13px;
  color: #ffb3aa;
  background: rgba(60, 20, 20, 0.85);
  border: 1px solid rgba(255, 122, 107, 0.4);
  border-radius: 8px;
}
</style>
