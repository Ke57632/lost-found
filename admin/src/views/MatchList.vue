<template>
  <div>
    <h3 class="page-title">匹配记录</h3>
    <p class="page-desc">AI 自动生成的失物-拾物匹配结果，人工确认后计入成功率</p>

    <div class="page-card">
      <div class="toolbar">
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px" @change="reload">
          <el-option label="待确认" :value="0" />
          <el-option label="已确认" :value="1" />
          <el-option label="已驳回" :value="2" />
        </el-select>
        <div class="spacer"></div>
        <el-button :icon="Refresh" circle @click="fetchList" />
      </div>

      <el-table v-loading="loading" :data="rows" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="createTime" label="匹配时间" width="170" />
        <el-table-column prop="lostTitle" label="失物信息" min-width="150" show-overflow-tooltip />
        <el-table-column prop="foundTitle" label="拾物信息" min-width="150" show-overflow-tooltip />
        <el-table-column label="置信度" width="150">
          <template #default="{ row }">
            <el-progress :percentage="Math.round(Number(row.score) * 100)" :stroke-width="8" />
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="匹配理由" min-width="220" show-overflow-tooltip />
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
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="success" link :disabled="row.status === 1" @click="setStatus(row, 1)">确认</el-button>
            <el-button type="danger" link :disabled="row.status === 2" @click="setStatus(row, 2)">驳回</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && !rows.length" description="暂无匹配记录" :image-size="80" />

      <div class="pager">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="fetchList"
          @size-change="reload"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { api } from '../api.js'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const currentPage = ref(1)
const query = reactive({ page: 0, size: 10, status: null })

const statusText = (s) => ({ 0: '待确认', 1: '已确认', 2: '已驳回' }[s] || '待确认')
const statusType = (s) => ({ 0: 'info', 1: 'success', 2: 'danger' }[s] || 'info')

async function fetchList() {
  loading.value = true
  try {
    const data = await api.matchList({
      page: query.page,
      size: query.size,
      status: query.status
    })
    rows.value = data.content || []
    total.value = data.total || 0
    currentPage.value = (data.page || 0) + 1
  } catch (e) {
    /* 已统一提示 */
  } finally {
    loading.value = false
  }
}

function reload() {
  query.page = 0
  fetchList()
}

async function setStatus(row, status) {
  try {
    await api.updateMatchStatus(row.id, status)
    row.status = status
    ElMessage.success(status === 1 ? '已确认匹配' : '已驳回匹配')
  } catch (e) {
    /* 已统一提示 */
  }
}

onMounted(fetchList)
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
