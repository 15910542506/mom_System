<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3">
      <template #header><span class="font-bold">库存查询</span></template>
      <el-form :inline="true" :model="query" @submit.prevent="search">
        <el-form-item label="物料编码"><el-input v-model="query.materialCode" clearable /></el-form-item>
        <el-form-item label="仓库编码"><el-input v-model="query.warehouseCode" clearable /></el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" :loading="loading" @click="search">查询</el-button>
          <el-button icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-row :gutter="12" v-if="balance">
      <el-col v-for="item in metrics" :key="item.key" :xs="12" :sm="6">
        <el-card shadow="never" class="mb-3">
          <div class="text-secondary text-sm">{{ item.label }}</div>
          <div class="text-2xl font-bold mt-2">{{ balance[item.key] ?? '-' }}</div>
        </el-card>
      </el-col>
    </el-row>
    <el-card shadow="never">
      <template #header><span class="font-bold">库存事务流水</span></template>
      <el-table v-loading="loading" :data="transactions" border stripe>
        <el-table-column prop="occurredAt" label="发生时间" min-width="170" />
        <el-table-column prop="transactionNo" label="事务单号" min-width="160" />
        <el-table-column prop="transactionType" label="类型" width="100" />
        <el-table-column prop="materialCode" label="物料编码" min-width="120" />
        <el-table-column prop="warehouseCode" label="仓库编码" min-width="120" />
        <el-table-column prop="quantityDelta" label="数量变化" width="110" align="right" />
        <el-table-column prop="sourceDocumentNo" label="来源单据" min-width="150" />
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <template #empty><el-empty description="暂无库存流水" /></template>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { getMomInventoryBalance, listMomInventoryTransactions } from '@/api/mom/master';

type Balance = {
  onHandQuantity?: number; reservedQuantity?: number; safetyStockQuantity?: number;
  availableQuantity?: number; rowVersion?: number;
};
const query = reactive({ materialCode: '', warehouseCode: '' });
const loading = ref(false);
const balance = ref<Balance | null>(null);
const transactions = ref<Record<string, any>[]>([]);
const metrics: { key: keyof Balance; label: string }[] = [
  { key: 'onHandQuantity', label: '现存量' },
  { key: 'reservedQuantity', label: '已预留量' },
  { key: 'availableQuantity', label: '可用量' },
  { key: 'safetyStockQuantity', label: '安全库存' }
];
async function search() {
  if (!query.materialCode.trim() || !query.warehouseCode.trim()) {
    ElMessage.warning('请先输入物料编码和仓库编码');
    return;
  }
  loading.value = true;
  try {
    const [balanceResult, transactionResult] = await Promise.all([
      getMomInventoryBalance(query.materialCode.trim(), query.warehouseCode.trim()),
      listMomInventoryTransactions({ materialCode: query.materialCode.trim(), warehouseCode: query.warehouseCode.trim(), limit: 100 })
    ]);
    balance.value = balanceResult.data ?? null;
    transactions.value = transactionResult.data ?? [];
  } finally {
    loading.value = false;
  }
}
function reset() {
  query.materialCode = '';
  query.warehouseCode = '';
  balance.value = null;
  transactions.value = [];
}
</script>
