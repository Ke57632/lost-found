<template>
  <div>
    <div class="kpi-grid">
      <div class="kpi-card" style="--accent: #2f6fed">
        <div class="kpi-label">失物登记总数</div>
        <div class="kpi-value">{{ overview.totalLost }}</div>
        <div class="kpi-foot">待寻找 {{ overview.pendingLost }} 件</div>
      </div>
      <div class="kpi-card" style="--accent: #16a34a">
        <div class="kpi-label">拾物登记总数</div>
        <div class="kpi-value">{{ overview.totalFound }}</div>
        <div class="kpi-foot">待认领 {{ overview.pendingFound }} 件</div>
      </div>
      <div class="kpi-card" style="--accent: #7c3aed">
        <div class="kpi-label">AI 匹配次数</div>
        <div class="kpi-value">{{ overview.matchCount }}</div>
        <div class="kpi-foot">累计生成匹配记录</div>
      </div>
      <div class="kpi-card" style="--accent: #f59e0b">
        <div class="kpi-label">匹配成功率</div>
        <div class="kpi-value">{{ overview.successRate }}%</div>
        <div class="kpi-foot">今日新增 {{ overview.todayNew }} 条信息</div>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :span="16">
        <div class="page-card">
          <div class="toolbar">
            <div>
              <h3 class="page-title">近 7 天发布趋势</h3>
              <p class="page-desc">失物与拾物每日新增数量</p>
            </div>
            <div class="spacer"></div>
            <el-button :icon="Refresh" circle @click="loadAll" />
          </div>
          <ChartBox :option="trendOption" />
        </div>
      </el-col>

      <el-col :span="8">
        <div class="page-card">
          <h3 class="page-title">物品类别占比</h3>
          <p class="page-desc">按类别统计全部信息</p>
          <ChartBox :option="categoryOption" />
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="24">
        <div class="page-card">
          <div class="toolbar">
            <div>
              <h3 class="page-title">最近匹配记录</h3>
              <p class="page-desc">AI 自动生成的失物-拾物匹配结果</p>
            </div>
            <div class="spacer"></div>
            <el-button type="primary" link @click="$router.push('/match')">查看全部</el-button>
          </div>

          <el-table :data="recent" size="small" stripe>
            <el-table-column prop="createTime" label="匹配时间" width="170" />
            <el-table-column prop="lostTitle" label="失物信息" min-width="160" show-overflow-tooltip />
            <el-table-column prop="foundTitle" label="拾物信息" min-width="160" show-overflow-tooltip />
            <el-table-column label="置信度" width="140">
              <template #default="{ row }">
                <el-progress :percentage="Math.round(Number(row.score) * 100)" :stroke-width="8" />
              </template>
            </el-table-column>
            <el-table-column label="来源" width="100">
              <template #default="{ row }">
                <el-tag v-if="row.matchType === 1" type="success" size="small">AI 匹配</el-tag>
                <el-tag v-else type="warning" size="small">规则兜底</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
          </el-table>

          <el-empty v-if="!recent.length" description="暂无匹配记录" :image-size="70" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import ChartBox from '../components/ChartBox.vue'
import { api } from '../api.js'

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
const recent = ref([])
let timer = null

function statusText(s) {
  return { 0: '待确认', 1: '已确认', 2: '已驳回' }[s] || '待确认'
}

function statusType(s) {
  return { 0: 'info', 1: 'success', 2: 'danger' }[s] || 'info'
}

async function loadAll() {
  try {
    const [o, t, c, r] = await Promise.all([
      api.overview(),
      api.trend(7),
      api.category(),
      api.recent(10)
    ])
    Object.assign(overview, o)
    trend.value = t || []
    category.value = c || []
    recent.value = r || []
  } catch (e) {
    /* 已统一提示 */
  }
}

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { data: ['失物', '拾物'], right: 10, top: 0 },
  grid: { left: 40, right: 20, top: 40, bottom: 30 },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: trend.value.map((d) => d.date),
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
      data: trend.value.map((d) => d.lost),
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
      data: trend.value.map((d) => d.found),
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
}))

const categoryOption = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}: {c} 件 ({d}%)' },
  legend: { type: 'scroll', orient: 'vertical', right: 0, top: 'center', itemWidth: 10, itemHeight: 10 },
  color: ['#2f6fed', '#00b4d8', '#7c3aed', '#16a34a', '#f59e0b', '#ef4444', '#64748b'],
  series: [
    {
      type: 'pie',
      radius: ['48%', '72%'],
      center: ['36%', '50%'],
      itemStyle: { borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      data: category.value
    }
  ]
}))

onMounted(() => {
  loadAll()
  timer = setInterval(loadAll, 30000)
})

onBeforeUnmount(() => clearInterval(timer))
</script>
