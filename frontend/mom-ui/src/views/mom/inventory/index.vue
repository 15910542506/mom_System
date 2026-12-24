<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3">
      <template #header>
        <div class="flex items-center justify-between">
          <span class="font-bold">库存查询</span>
          <div class="flex gap-2">
            <el-button v-hasPermi="['mom:inventory:issue:add']" type="warning" plain @click="openMovement('ISSUE')">库存领用</el-button>
            <el-button v-hasPermi="['mom:inventory:return:add']" type="success" plain @click="openMovement('RETURN')">库存退回</el-button>
            <el-button v-hasPermi="['mom:inventory:adjustment:add']" type="primary" plain @click="openMovement('ADJUSTMENT')">库存调整</el-button>
          </div>
        </div>
      </template>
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

    <el-dialog v-model="movementVisible" :title="movementTitle" width="640px" append-to-body>
      <el-alert title="本页面仅处理手工领用、退回和盘点调整。采购收货请使用采购收货页面，生产领退料请使用工单物料申请流程。" type="info" :closable="false" show-icon class="mb-3" />
      <el-form :model="movement" label-width="112px">
        <el-form-item label="事务单号" required><el-input v-model="movement.transactionNo" maxlength="96" /></el-form-item>
        <el-form-item label="物料编码" required><el-input v-model="movement.materialCode" maxlength="64" /></el-form-item>
        <el-form-item label="仓库编码" required><el-input v-model="movement.warehouseCode" maxlength="64" /></el-form-item>
        <el-form-item v-if="movement.type === 'ADJUSTMENT'" label="调整方向" required>
          <el-radio-group v-model="movement.direction">
            <el-radio-button label="IN">盘盈</el-radio-button>
            <el-radio-button label="OUT">盘亏</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量" required><el-input-number v-model="movement.quantity" :min="0.000001" :precision="6" :step="1" class="w-full" /></el-form-item>
        <el-form-item label="批次号"><el-input v-model="movement.lotNo" maxlength="64" placeholder="按批次管理时填写" /></el-form-item>
        <el-form-item label="来源单据类型"><el-input v-model="movement.sourceDocumentType" maxlength="32" /></el-form-item>
        <el-form-item label="来源单据号"><el-input v-model="movement.sourceDocumentNo" maxlength="96" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="movement.remark" type="textarea" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="movementVisible = false">取消</el-button>
        <el-button type="primary" :loading="movementSaving" @click="submitMovement">确认过账</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import { getMomInventoryBalance, listMomInventoryTransactions, postMomInventoryMovement } from '@/api/mom/master';

type Balance = {
  onHandQuantity?: number; reservedQuantity?: number; safetyStockQuantity?: number;
  availableQuantity?: number; rowVersion?: number;
};
const query = reactive({ materialCode: '', warehouseCode: '' });
const loading = ref(false);
const balance = ref<Balance | null>(null);
const transactions = ref<Record<string, any>[]>([]);
type MovementType = 'ISSUE' | 'RETURN' | 'ADJUSTMENT';
const movementVisible = ref(false);
const movementSaving = ref(false);
const movement = reactive({
  type: 'ISSUE' as MovementType, transactionNo: '', idempotencyKey: '', materialCode: '',
  warehouseCode: '', quantity: 1, direction: 'IN', lotNo: '',
  sourceDocumentType: '', sourceDocumentNo: '', remark: ''
});
const movementTitle = computed(() => ({ ISSUE: '库存领用过账', RETURN: '库存退回过账', ADJUSTMENT: '库存盘点调整' }[movement.type]));
function makeIdempotencyKey() {
  return typeof crypto !== 'undefined' && 'randomUUID' in crypto ? crypto.randomUUID() : 'mom-movement-' + Date.now() + '-' + Math.random().toString(36).slice(2);
}
function openMovement(type: MovementType) {
  movement.type = type;
  movement.transactionNo = '';
  movement.idempotencyKey = makeIdempotencyKey();
  movement.materialCode = query.materialCode;
  movement.warehouseCode = query.warehouseCode;
  movement.quantity = 1;
  movement.direction = 'IN';
  movement.lotNo = '';
  movement.sourceDocumentType = type === 'ISSUE' ? 'MANUAL_ISSUE' : type === 'RETURN' ? 'MANUAL_RETURN' : 'INVENTORY_ADJUSTMENT';
  movement.sourceDocumentNo = '';
  movement.remark = '';
  movementVisible.value = true;
}
async function submitMovement() {
  if (!movement.transactionNo.trim() || !movement.materialCode.trim() || !movement.warehouseCode.trim() || movement.quantity <= 0) {
    ElMessage.warning('请填写事务单号、物料、仓库和大于零的数量'); return;
  }
  const quantityDelta = movement.type === 'ISSUE' || (movement.type === 'ADJUSTMENT' && movement.direction === 'OUT')
    ? -movement.quantity : movement.quantity;
  movementSaving.value = true;
  try {
    await postMomInventoryMovement({
      transactionNo: movement.transactionNo.trim(), idempotencyKey: movement.idempotencyKey,
      materialCode: movement.materialCode.trim(), warehouseCode: movement.warehouseCode.trim(),
      type: movement.type, quantityDelta, sourceDocumentType: movement.sourceDocumentType || null,
      sourceDocumentNo: movement.sourceDocumentNo || null, remark: movement.remark || null,
      lotNo: movement.lotNo || null
    });
    ElMessage.success('库存事务已过账');
    movementVisible.value = false;
    query.materialCode = movement.materialCode.trim();
    query.warehouseCode = movement.warehouseCode.trim();
    await search();
  } finally { movementSaving.value = false; }
}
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
