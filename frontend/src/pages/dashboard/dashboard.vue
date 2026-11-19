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
          <view class="back-btn" @click="goBack">← 返回</view>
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
        <view class="stat-card" style="--accent: #ff7a6b">
          <view class="stat-icon">⏱️</view>
          <view class="stat-body">
            <view class="stat-value">
              <text class="num">{{ display.avgRecoveryHours }}</text>
              <text class="suffix">h</text>
            </view>
            <view class="stat-label">平均找回时长</view>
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
import { api, BASE_URL } from '@/utils/request.js'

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
        todayNew: 0,
        avgRecoveryHours: 0
      },
      display: {
        totalLost: '0',
        totalFound: '0',
        matchCount: '0',
        successRate: '0.0',
        avgRecoveryHours: '0.0'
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
        axisLabel: { color: '#475569', fontSize: 13 }
      }
    },
    trendOption() {
      return {
        backgroundColor: 'transparent',
        tooltip: {
          trigger: 'axis',
          backgroundColor: 'rgba(6,19,37,.92)',
          borderColor: 'rgba(0,212,255,.3)',
          textStyle: { color: '#e6f2ff', fontSize: 14 }
        },
        legend: {
          data: ['失物', '拾物'],
          right: 8,
          top: 0,
          itemWidth: 14,
          itemHeight: 10,
          textStyle: { color: '#475569', fontSize: 13 }
        },
        grid: { left: 52, right: 20, top: 44, bottom: 34 },
        xAxis: Object.assign(
          { type: 'category', boundaryGap: false, data: this.trend.map((d) => d.date) },
          this.axisCommon
        ),
        yAxis: {
          type: 'value',
          minInterval: 1,
          splitLine: { lineStyle: { color: 'rgba(32,69,110,.5)' } },
          axisLabel: { color: '#475569', fontSize: 13 }
        },
        series: [
          {
            name: '失物',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 8,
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
            symbolSize: 8,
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
          textStyle: { color: '#e6f2ff', fontSize: 14 }
        },
        grid: { left: 96, right: 58, top: 20, bottom: 32 },
        xAxis: {
          type: 'value',
          minInterval: 1,
          splitLine: { lineStyle: { color: 'rgba(32,69,110,.45)' } },
          axisLabel: { color: '#475569', fontSize: 13 }
        },
        yAxis: {
          type: 'category',
          inverse: true,
          data: this.location.map((d) => d.name),
          axisLine: { lineStyle: { color: '#20456e' } },
          axisTick: { show: false },
          axisLabel: { color: '#1f3b57', fontSize: 13, fontWeight: 500 }
        },
        series: [
          {
            type: 'bar',
            barWidth: 16,
            data: this.location.map((d) => d.value),
            itemStyle: {
              borderRadius: [0, 6, 6, 0],
              color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                { offset: 0, color: '#2b7de9' },
                { offset: 1, color: '#00d4ff' }
              ])
            },
            label: { show: true, position: 'right', color: '#334155', fontSize: 13, fontWeight: 500 }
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
          textStyle: { color: '#e6f2ff', fontSize: 14 },
          formatter: '{b}: {c} 件 ({d}%)'
        },
        color: ['#00d4ff', '#2b7de9', '#8b7bff', '#22e0a1', '#ffb547', '#ff7a6b', '#5ad8f0'],
        legend: {
          type: 'scroll',
          orient: 'vertical',
          right: 6,
          top: 'center',
          itemWidth: 14,
          itemHeight: 10,
          textStyle: { color: '#475569', fontSize: 13 }
        },
        series: [
          {
            type: 'pie',
            radius: ['46%', '70%'],
            center: ['36%', '52%'],
            avoidLabelOverlap: true,
            itemStyle: { borderColor: '#081a32', borderWidth: 2 },
            label: { color: '#334155', fontSize: 13, fontWeight: 500 },
            labelLine: { length: 8, length2: 8, lineStyle: { color: '#94a3b8' } },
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
    goBack() {
      const pages = getCurrentPages()
      if (pages.length > 1) uni.navigateBack()
      else uni.reLaunch({ url: '/pages/home/home' })
    },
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
        this.animateNumber('avgRecoveryHours', Number(o.value.avgRecoveryHours) || 0, 1)
      } else {
        failed = true
      }
      if (t.status === 'fulfilled') this.trend = t.value || []
      else failed = true
      if (c.status === 'fulfilled') this.category = c.value || []
      if (l.status === 'fulfilled') this.location = l.value || []
      if (r.status === 'fulfilled') this.recent = r.value || []

      if (failed) {
        this.error = '部分数据加载失败：请确认后端服务（' + BASE_URL + '）已启动'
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
/* ===== 变量 ===== */
.viewport {
  --bg-0: #eef2f8;
  --bg-1: #f8fafd;
  --card: #ffffff;
  --line: #e3e9f2;
  --line-hover: #cfe0f8;
  --text-1: #1f2937;
  --text-2: #6b7280;
  --text-3: #9aa4b5;
  --primary: #2f6fed;
  --cyan: #0ea5e9;
  --green: #16a34a;
  --violet: #7c3aed;
  --amber: #f59e0b;
  --shadow: 0 2px 12px rgba(31, 36, 48, 0.06);
  --gap: 14px;

  position: fixed;
  left: 0; top: 0; right: 0; bottom: 0;
  overflow: hidden;
  background: var(--bg-0);
}

.screen {
  position: absolute;
  left: 50%; top: 50%;
  display: flex;
  flex-direction: column;
  width: 1920px;
  height: 1080px;
  padding: 16px 22px 18px;
  background:
    radial-gradient(1200px 480px at 50% -10%, rgba(47, 111, 237, 0.10), transparent 60%),
    linear-gradient(180deg, var(--bg-1) 0%, var(--bg-0) 100%);
  transform-origin: center center;
  overflow: hidden;
}

/* 网格背景：浅色下用更淡的蓝灰 */
.bg-glow {
  position: absolute; inset: 0;
  background-image:
    linear-gradient(rgba(47, 111, 237, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(47, 111, 237, 0.045) 1px, transparent 1px);
  background-size: 48px 48px;
  pointer-events: none;
}

/* ===== 顶部 ===== */
.header-left { display: flex; align-items: center; }
.header-right { display: flex; align-items: center; }

.back-btn {
  display: flex; align-items: center;
  height: 40px;
  padding: 0 18px;
  margin-right: 20px;
  font-size: 15px;
  color: #4b5563;
  background: #f5f7fb;
  border: 1px solid #e6eaf3;
  border-radius: 20px;
  cursor: pointer;
}
.back-btn:hover { color: #2f6fed; border-color: #b9cdf5; }

.header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex: 0 0 68px;
  padding: 0 8px;
  border-bottom: 1px solid var(--line);
}

.logo {
  display: flex; align-items: center; justify-content: center;
  width: 52px; height: 52px;
  margin-right: 16px;
  font-size: 26px;
  border-radius: 12px;
  background: #eef4ff;
  border: 1px solid #d6e4ff;
}

.title {
  font-size: 32px; font-weight: 700; letter-spacing: 3px;
  white-space: nowrap;
  color: var(--text-1);
  background: linear-gradient(90deg, #1f2937 0%, #2f6fed 100%);
  -webkit-background-clip: text; background-clip: text;
  -webkit-text-fill-color: transparent;
}

.subtitle { margin-top: 4px; font-size: 12px; letter-spacing: 2.5px; color: var(--text-3); }

.today {
  display: flex; align-items: baseline;
  margin-right: 22px; padding: 7px 16px;
  border-radius: 8px;
  background: #eef4ff;
  border: 1px solid #d6e4ff;
}
.today-label { font-size: 14px; color: var(--text-2); }
.today-value {
  margin-left: 8px;
  font-family: 'Bahnschrift', Consolas, monospace;
  font-size: 24px; font-weight: 700;
  color: var(--green);
}

.clock-time {
  font-family: 'Bahnschrift', Consolas, monospace;
  font-size: 30px; font-weight: 600; letter-spacing: 1px;
  color: var(--text-1);
}
.clock-date { margin-top: 2px; font-size: 13px; color: var(--text-3); letter-spacing: 1px; }

/* ===== 翻牌器 ===== */
.stats { display: flex; flex: 0 0 104px; margin-top: var(--gap); }

.stat-card {
  position: relative;
  display: flex; align-items: center;
  flex: 1;
  margin-right: var(--gap);
  padding: 0 26px;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 12px;
  box-shadow: var(--shadow);
  overflow: hidden;
  transition: border-color 0.25s ease, box-shadow 0.25s ease;
}
.stat-card:last-child { margin-right: 0; }
.stat-card:hover {
  border-color: var(--line-hover);
  box-shadow: 0 6px 20px rgba(47, 111, 237, 0.10);
}

/* 左侧强调条：浅色下用实色细条即可 */
.stat-card::before {
  content: '';
  position: absolute; left: 0; top: 12px; bottom: 12px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: var(--accent);
}

.stat-icon {
  display: flex; align-items: center; justify-content: center;
  width: 58px; height: 58px;
  margin-right: 18px;
  font-size: 27px;
  border-radius: 12px;
  background: #f4f7fc;
  border: 1px solid var(--line);
}

.stat-value {
  display: flex; align-items: baseline;
  font-family: 'DIN Alternate', 'Bahnschrift', Consolas, monospace;
  color: var(--accent);
}
.num { font-size: 42px; font-weight: 700; letter-spacing: 1px; }
.suffix { margin-left: 4px; font-size: 20px; }
.stat-label { margin-top: 5px; font-size: 15px; color: var(--text-2); letter-spacing: 1px; }

/* ===== 面板 ===== */
.charts { display: flex; flex: 1; min-height: 0; margin-top: var(--gap); }

.panel {
  position: relative;
  display: flex; flex-direction: column;
  flex: 1; min-width: 0;
  margin-right: var(--gap);
  padding: 14px 16px 10px;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 12px;
  box-shadow: var(--shadow);
}
.panel:last-child { margin-right: 0; }

/* 顶部高光条：浅色版用主色渐变细条 */
.panel::before {
  content: '';
  position: absolute; left: 16px; top: 0;
  width: 54px; height: 3px;
  border-radius: 0 0 3px 3px;
  background: linear-gradient(90deg, var(--primary), transparent);
}

.panel--trend { flex: 2.2; }
.panel--location { flex: 1.2; }
.panel--category { flex: 1; }

.panel-title {
  display: flex; align-items: center;
  padding: 6px 2px 10px;
  font-size: 17px; font-weight: 600; letter-spacing: 1px;
  color: var(--text-1);
}
.en { margin-left: 10px; font-size: 11px; letter-spacing: 2px; color: #7c8798; }
.chart-wrap { flex: 1; min-height: 0; }

.live { display: flex; align-items: center; margin-left: auto; font-size: 13px; font-weight: 400; color: var(--green); }
.dot {
  width: 6px; height: 6px; margin-right: 6px;
  background: var(--green); border-radius: 50%;
  box-shadow: 0 0 0 3px rgba(22, 163, 74, 0.15);
  animation: blink 1.6s infinite;
}
@keyframes blink { 0%,100% { opacity: 1; } 50% { opacity: 0.35; } }

/* ===== 底部表格 ===== */
.bottom { display: flex; flex: 0 0 380px; min-height: 0; margin-top: var(--gap); }
.panel--live { flex: 1; }

.table { display: flex; flex-direction: column; flex: 1; min-height: 0; font-size: 15px; }

.tr {
  display: flex; align-items: center;
  padding: 9px 6px;
  border-bottom: 1px solid #f0f3f8;
}
.tr:hover { background: #f8fafd; }

.th {
  color: #64748b;
  font-size: 14px; letter-spacing: 1px;
  border-bottom: 1px solid var(--line);
}
.tbody { flex: 1; overflow: hidden; }
.td { padding-right: 12px; color: var(--text-1); }
.td.time { width: 180px; color: var(--text-2); font-family: Consolas, monospace; font-size: 14px; }
.td.lost, .td.found { flex: 1.1; min-width: 0; }
.td.arrow { width: 40px; color: var(--primary); text-align: center; }
.td.score { display: flex; align-items: center; width: 190px; }
.td.type { width: 124px; }
.td.state { width: 100px; }

.ellipsis { overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }

.bar {
  flex: 1; height: 6px;
  border-radius: 3px;
  background: #eef1f7;
  overflow: hidden;
}
.bar-inner {
  height: 100%; border-radius: 3px;
  background: linear-gradient(90deg, var(--primary), #4b8bff);
  transition: width 0.6s ease;
}
.score-text {
  width: 42px; margin-left: 8px;
  font-family: Consolas, monospace;
  font-size: 14px; color: var(--primary);
}

.tag { display: inline-block; padding: 3px 9px; font-size: 13px; border-radius: 4px; }
.tag.ai   { color: #6d28d9; background: #f5f0ff; border: 1px solid #e2d4ff; }
.tag.rule { color: #b45309; background: #fffbeb; border: 1px solid #fde68a; }

.state-tag { display: inline-block; padding: 3px 9px; font-size: 13px; border-radius: 4px; }
.state-tag.s0 { color: #b45309; background: #fffbeb; border: 1px solid #fde68a; }
.state-tag.s1 { color: #15803d; background: #f0fdf4; border: 1px solid #bbf7d0; }
.state-tag.s2 { color: #b91c1c; background: #fef2f2; border: 1px solid #fecaca; }

.empty { padding: 24px 0; text-align: center; font-size: 15px; color: var(--text-3); }

.error-tip {
  position: absolute; left: 50%; bottom: 24px;
  transform: translateX(-50%);
  padding: 10px 20px;
  font-size: 15px;
  color: #b91c1c;
  background: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 8px;
  box-shadow: var(--shadow);
}

/* ===== 说明 =====
   大屏采用固定 1920×1080 画布 + transform 等比缩放，
   因此不再使用基于窗口宽度的字号媒体查询（会与缩放叠加导致字更小）。 */
</style>
