<template>
  <div class="page-card">
    <div class="toolbar">
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="reload">
        <el-option label="待处理" :value="0" />
        <el-option label="已匹配" :value="1" />
        <el-option label="已完成" :value="2" />
        <el-option label="已关闭" :value="3" />
      </el-select>

      <el-select v-model="query.category" placeholder="全部类别" clearable style="width: 130px" @change="reload">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>

      <el-input
        v-model="query.keyword"
        placeholder="搜索标题 / 描述"
        clearable
        style="width: 220px"
        :prefix-icon="Search"
        @keyup.enter="reload"
        @clear="reload"
      />

      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="reset">重置</el-button>

      <div class="spacer"></div>
      <el-button :icon="Refresh" circle @click="fetchList" />
    </div>

    <el-table v-loading="loading" :data="rows" stripe size="default">
      <el-table-column prop="id" label="ID" width="64" />
      <el-table-column label="图片" width="72">
        <template #default="{ row }">
          <el-image
            v-if="row.imageUrl"
            :src="row.imageUrl"
            :preview-src-list="[row.imageUrl]"
            preview-teleported
            fit="cover"
            style="width: 44px; height: 44px; border-radius: 6px"
          />
          <span v-else class="no-img">无</span>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="物品名称" min-width="150" show-overflow-tooltip />
      <el-table-column prop="category" label="类别" width="100" />
      <el-table-column prop="location" label="地点" min-width="140" show-overflow-tooltip />
      <el-table-column :label="type === 'lost' ? '丢失时间' : '拾取时间'" width="170">
        <template #default="{ row }">{{ row.lostTime || row.foundTime }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="发布时间" width="165" />

      <el-table-column label="操作" width="185" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="openDetail(row)">详情</el-button>
          <el-dropdown trigger="click" @command="(s) => changeStatus(row, s)">
            <el-button type="primary" link>状态</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item :command="0">待处理</el-dropdown-item>
                <el-dropdown-item :command="1">已匹配</el-dropdown-item>
                <el-dropdown-item :command="2">{{ type === 'lost' ? '已找到' : '已归还' }}</el-dropdown-item>
                <el-dropdown-item :command="3">已关闭</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-popconfirm title="删除后不可恢复，确定删除？" width="220" @confirm="remove(row)">
            <template #reference>
              <el-button type="danger" link>删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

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

    <el-dialog v-model="detailVisible" title="详细信息" width="620px">
      <el-descriptions v-if="detail" :column="2" border>
        <el-descriptions-item label="ID">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="类别">{{ detail.category }}</el-descriptions-item>
        <el-descriptions-item label="物品名称" :span="2">{{ detail.title }}</el-descriptions-item>
        <el-descriptions-item label="地点">{{ detail.location }}</el-descriptions-item>
        <el-descriptions-item :label="type === 'lost' ? '丢失时间' : '拾取时间'">
          {{ detail.lostTime || detail.foundTime }}
        </el-descriptions-item>
        <el-descriptions-item label="联系方式">{{ detail.contact || '未填写' }}</el-descriptions-item>
        <el-descriptions-item label="发布用户">{{ detail.userId }}</el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{ detail.description || '无' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusType(detail.status)" size="small">{{ statusText(detail.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="发布时间">{{ detail.createTime }}</el-descriptions-item>
      </el-descriptions>
      <el-image
        v-if="detail && detail.imageUrl"
        :src="detail.imageUrl"
        :preview-src-list="[detail.imageUrl]"
        preview-teleported
        fit="contain"
        style="width: 100%; height: 220px; margin-top: 14px"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import { api } from '../api.js'

const props = defineProps({
  type: { type: String, default: 'lost' }
})

const categories = ['证件', '电子产品', '书籍', '衣物', '钥匙', '运动器材', '其他']

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const currentPage = ref(1)

const query = reactive({
  page: 0,
  size: 10,
  status: null,
  category: '',
  keyword: ''
})

const detailVisible = ref(false)
const detail = ref(null)

const statusText = (s) => {
  if (props.type === 'lost') {
    return { 0: '待寻找', 1: '已匹配', 2: '已找到', 3: '已关闭' }[s] || '未知'
  }
  return { 0: '待认领', 1: '已匹配', 2: '已归还', 3: '已关闭' }[s] || '未知'
}

const statusType = (s) => ({ 0: 'warning', 1: 'primary', 2: 'success', 3: 'info' }[s] || 'info')

async function fetchList() {
  loading.value = true
  try {
    const params = {
      page: query.page,
      size: query.size,
      status: query.status === '' ? null : query.status,
      category: query.category || undefined,
      keyword: query.keyword || undefined
    }
    const data = props.type === 'lost' ? await api.lostList(params) : await api.foundList(params)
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

function reset() {
  query.status = null
  query.category = ''
  query.keyword = ''
  reload()
}

function openDetail(row) {
  detail.value = row
  detailVisible.value = true
}

async function changeStatus(row, status) {
  try {
    if (props.type === 'lost') {
      await api.updateLostStatus(row.id, status)
    } else {
      await api.updateFoundStatus(row.id, status)
    }
    row.status = status
    ElMessage.success('状态已更新')
  } catch (e) {
    /* 已统一提示 */
  }
}

async function remove(row) {
  try {
    if (props.type === 'lost') {
      await api.deleteLost(row.id)
    } else {
      await api.deleteFound(row.id)
    }
    ElMessage.success('删除成功')
    fetchList()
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

.no-img {
  font-size: 12px;
  color: #c0c6d4;
}
</style>
