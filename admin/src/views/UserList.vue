<template>
  <div>
    <h3 class="page-title">用户管理</h3>
    <p class="page-desc">查看通过演示账号登录的用户信息</p>

    <div class="page-card">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索昵称 / openid"
          clearable
          style="width: 240px"
          :prefix-icon="Search"
          @keyup.enter="reload"
          @clear="reload"
        />
        <el-button type="primary" @click="reload">查询</el-button>
        <div class="spacer"></div>
        <el-button :icon="Refresh" circle @click="fetchList" />
      </div>

      <el-table v-loading="loading" :data="rows" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="nickname" label="昵称" width="160" />
        <el-table-column prop="openid" label="openid" min-width="260" show-overflow-tooltip />
        <el-table-column label="角色" width="110">
          <template #default="{ row }">
            <el-tag :type="row.role === 1 ? 'danger' : 'info'" size="small">
              {{ row.role === 1 ? '管理员' : '普通用户' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="180" />
      </el-table>

      <el-empty v-if="!loading && !rows.length" description="暂无用户" :image-size="80" />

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
import { Refresh, Search } from '@element-plus/icons-vue'
import { api } from '../api.js'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const currentPage = ref(1)
const query = reactive({ page: 0, size: 10, keyword: '' })

async function fetchList() {
  loading.value = true
  try {
    const data = await api.userList({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined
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

onMounted(fetchList)
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
