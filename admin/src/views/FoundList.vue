<template>
  <div>
    <h3 class="page-title">拾物管理</h3>
    <p class="page-desc">管理所有用户发布的拾物信息，可修改状态或删除违规内容</p>
    <ItemTable type="found" />
  </div>
</template>

<script setup>
import ItemTable from '../components/ItemTable.vue'
</script>
