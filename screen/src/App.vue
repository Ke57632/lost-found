<template>
  <div class="viewport">
    <div class="screen" :style="screenStyle">
    <div class="bg-glow"></div>

    <!-- 顶部标题栏 -->
    <header class="header">
      <div class="header-left">
        <div class="logo">🔍</div>
        <div class="titles">
          <div class="title">校园失物招领智能匹配系统</div>
          <div class="subtitle">CAMPUS LOST &amp; FOUND · AI MATCHING DASHBOARD</div>
        </div>
      </div>

      <div class="header-right">
        <div class="today">
          <span class="today-label">今日新增</span>
          <span class="today-value">+{{ overview.todayNew }}</span>
        </div>
        <div class="clock">
          <div class="clock-time">{{ clockTime }}</div>
          <div class="clock-date">{{ clockDate }}</div>
        </div>
      </div>
    </header>

    <!-- 四个翻牌器 -->
    <section class="stats">
      <StatCard label="失物登记总数" :value="overview.totalLost" icon="🎒" color="#00d4ff" />
      <StatCard label="拾物登记总数" :value="overview.totalFound" icon="🙌" color="#22e0a1" />
      <StatCard label="AI 匹配次数" :value="overview.matchCount" icon="🤖" color="#8b7bff" />
      <StatCard label="匹配成功率" :value="overview.successRate" suffix="%" :decimals="1" icon="📈" color="#ffb547" />
    </section>

    <!-- 三张图表 -->
    <section class="charts">
      <div class="panel">
        <div class="panel-title">
          <span>近 7 天发布趋势</span>
          <em>TREND</em>
        </div>
        <ChartBox :option="trendOption" />
      </div>

      <div class="panel">
        <div class="panel-title">
          <span>区域分布 TOP5</span>
          <em>LOCATION</em>
        </div>
        <ChartBox :option="locationOption" />
      </div>

      <div class="panel">
        <div class="panel-title">
          <span>物品类别占比</span>
          <em>CATEGORY</em>
        </div>
        <ChartBox :option="categoryOption" />
      </div>
    </section>

    <!-- 最近匹配记录 -->
    <section class="bottom">
      <div class="panel">
        <div class="panel-title">
          <span>最近匹配记录</span>
          <em>LIVE MATCHES</em>
          <span class="live">
            <i class="dot"></i>
            {{ statusText }}
          </span>
        </div>

        <div class="table">
          <div class="tr th">
            <div class="td time">匹配时间</div>
            <div class="td lost">失物信息</div>
            <div class="td arrow"></div>
            <div class="td found">匹配到的拾物</div>
            <div class="td score">置信度</div>
            <div class="td type">来源</div>
            <div class="td state">状态</div>
          </div>

          <transition-group name="row" tag="div" class="tbody">
            <div v-for="row in visibleRecent" :key="row.id" class="tr">
              <div class="td time">{{ row.createTime }}</div>
              <div class="td lost ellipsis">{{ row.lostTitle }}</div>
              <div class="td arrow">→</div>
              <div class="td found ellipsis">{{ row.foundTitle }}</div>
              <div class="td score">
                <div class="bar">
                  <div class="bar-inner" :style="{ width: scoreWidth(row.score) }"></div>
                </div>
                <span class="score-text">{{ (Number(row.score) * 100).toFixed(0) }}%</span>
              </div>
              <div class="td type">
                <span :class="['tag', row.matchType === 1 ? 'ai' : 'rule']">
                  {{ row.matchType === 1 ? 'AI 匹配' : '规则兜底' }}
                </span>
              </div>
              <div class="td state">
                <span :class="['state-tag', 's' + row.status]">{{ stateText(row.status) }}</span>
              </div>
            </div>
          </transition-group>

          <div v-if="!recent.length" class="empty">暂无匹配记录</div>
        </div>
      </div>
    </section>

    <div v-if="error" class="error-tip">{{ error }}</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import ChartBox from './components/ChartBox.vue'
import StatCard from './components/StatCard.vue'
import { api } from './api.js'

// ==================== 时钟 ====================
const now = ref(new Date())
const clockTime = computed(() =>
  now.value.toLocaleTimeString('zh-CN', { hour12: false })
)
const clockDate = computed(() =>
  now.value.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    weekday: 'long'
  })
)


// ==================== 1920 × 1080 等比缩放 ====================
const scale = ref(1)
const screenStyle = computed(() => ({
  transform: `translate(-50%, -50%) scale(${scale.value})`
}))

function updateScale() {
  scale.value = Math.min(window.innerWidth / 1920, window.innerHeight / 1080)
}

// ==================== 数据 ====================
const overview = reactive({
  totalLost: 0,
  totalFound: 0,
  matchCount: 0,
  successRate: 0,
  todayNew: 0,
  pendingLost: 0,
  pendingFound: 0
})
const trend = ref([])
const category = ref([])
const location = ref([])
const recent = ref([])
const error = ref('')
const statusText = ref('连接中')

let clockTimer = null
let pollTimer = null
let rotateTimer = null
const offset = ref(0)

async function loadAll() {
  try {
    const [o, t, c, l, r] = await Promise.all([
      api.overview(),
      api.trend(7),
      api.category(),
      api.location(5),
      api.recent(10)
    ])
    Object.assign(overview, o)
    trend.value = t || []
    category.value = c || []
    location.value = l || []
    recent.value = r || []
    error.value = ''
    statusText.value = '实时同步中'
  } catch (e) {
    error.value = '数据加载失败：请确认后端服务（http://localhost:8080）已启动'
    statusText.value = '连接失败'
  }
}

// ==================== 最近记录轮播 ====================
const visibleRecent = computed(() => {
  const list = recent.value
  const n = 6
  if (list.length <= n) return list
  return Array.from({ length: n }, (_, i) => list[(offset.value + i) % list.length])
})

function scoreWidth(score) {
  const v = Math.max(0, Math.min(1, Number(score) || 0))
  return (v * 100).toFixed(0) + '%'
}

function stateText(s) {
  return { 0: '待确认', 1: '已确认', 2: '已驳回' }[s] || '待确认'
}

// ==================== 图表配置 ====================
const axisCommon = {
  axisLine: { lineStyle: { color: '#20456e' } },
  axisTick: { show: false },
  axisLabel: { color: '#8fb6da', fontSize: 11 }
}

const trendOption = computed(() => ({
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
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: trend.value.map((d) => d.date),
    ...axisCommon
  },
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
      data: trend.value.map((d) => d.lost),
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
      data: trend.value.map((d) => d.found),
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
}))

const locationOption = computed(() => ({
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
    data: location.value.map((d) => d.name),
    axisLine: { lineStyle: { color: '#20456e' } },
    axisTick: { show: false },
    axisLabel: { color: '#b9d6f2', fontSize: 11 }
  },
  series: [
    {
      type: 'bar',
      barWidth: 12,
      data: location.value.map((d) => d.value),
      itemStyle: {
        borderRadius: [0, 6, 6, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
          { offset: 0, color: '#2b7de9' },
          { offset: 1, color: '#00d4ff' }
        ])
      },
      label: {
        show: true,
        position: 'right',
        color: '#9fc0e0',
        fontSize: 11
      }
    }
  ]
}))

const categoryOption = computed(() => ({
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
      data: category.value
    }
  ]
}))

// ==================== 生命周期 ====================
onMounted(() => {
  updateScale()
  window.addEventListener('resize', updateScale)
  loadAll()
  clockTimer = setInterval(() => {
    now.value = new Date()
  }, 1000)
  pollTimer = setInterval(loadAll, 15000)
  rotateTimer = setInterval(() => {
    if (recent.value.length > 6) {
      offset.value = (offset.value + 1) % recent.value.length
    }
  }, 3000)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateScale)
  clearInterval(clockTimer)
  clearInterval(pollTimer)
  clearInterval(rotateTimer)
})
</script>

<style scoped>
.viewport {
  position: fixed;
  inset: 0;
  overflow: hidden;
  background: #050f1e;
}

.screen {
  position: absolute;
  left: 50%;
  top: 50%;
  display: grid;
  grid-template-rows: 76px 96px minmax(260px, 1fr) minmax(230px, 0.85fr);
  gap: 14px;
  width: 1920px;
  height: 1080px;
  padding: 16px 22px 18px;
  background:
    radial-gradient(circle at 50% 0%, rgba(0, 100, 180, 0.28), transparent 55%),
    linear-gradient(180deg, #07182c 0%, #050f1e 100%);
  transform-origin: center center;
  overflow: hidden;
}

.bg-glow {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(0, 150, 255, 0.045) 1px, transparent 1px),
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
  gap: 22px;
}

.today {
  display: flex;
  align-items: baseline;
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
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

/* 图表面板 */
.charts {
  display: grid;
  grid-template-columns: 1.25fr 1fr 1fr;
  gap: 14px;
  min-height: 0;
}

.panel {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 12px 14px 8px;
  background: linear-gradient(180deg, rgba(10, 38, 68, 0.72) 0%, rgba(7, 22, 40, 0.78) 100%);
  border: 1px solid rgba(0, 212, 255, 0.18);
  border-radius: 10px;
  box-shadow: inset 0 0 30px rgba(0, 120, 200, 0.08);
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

.panel-title em {
  margin-left: 10px;
  font-size: 9px;
  font-style: normal;
  letter-spacing: 2px;
  color: #4e7ba6;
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
  min-height: 0;
}

.table {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  font-size: 13px;
}

.tr {
  display: grid;
  grid-template-columns: 170px 1.1fr 40px 1.1fr 170px 110px 90px;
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
  color: #7fa6c9;
  font-family: Consolas, monospace;
  font-size: 12px;
}

.td.arrow {
  color: #2f6fed;
  text-align: center;
}

.ellipsis {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.score {
  display: flex;
  align-items: center;
  gap: 8px;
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

.row-enter-active,
.row-leave-active {
  transition: all 0.45s ease;
}

.row-enter-from {
  opacity: 0;
  transform: translateY(12px);
}

.row-leave-to {
  opacity: 0;
  transform: translateY(-12px);
}

.error-tip {
  position: fixed;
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

@media (max-width: 1440px) {
  .title {
    font-size: 22px;
  }

  .num {
    font-size: 28px;
  }

  .tr {
    grid-template-columns: 150px 1fr 30px 1fr 150px 100px 82px;
  }
}
</style>
