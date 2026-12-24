<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3">
      <el-form :inline="true" :model="query" @submit.prevent="load">
        <el-form-item label="采购订单号">
          <el-input v-model="query.purchaseOrderNo" clearable placeholder="输入采购订单号" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="收货状态">
          <el-select v-model="query.status" clearable placeholder="全部状态" style="width: 150px">
            <el-option label="已过账" value="POSTED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="search">查询</el-button>
          <el-button icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="flex items-center justify-between">
          <span class="font-bold">采购收货与入库过账</span>
          <el-button v-hasPermi="['mom:purchase-receipt:post']" type="primary" icon="Plus" @click="openCreate">采购收货</el-button>
        </div>
      </template>
      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="receiptNo" label="收货单号" min-width="160" />
        <el-table-column prop="purchaseOrderNo" label="采购订单" min-width="160" />
        <el-table-column prop="receiptStatus" label="状态" width="110" />
        <el-table-column prop="receivedAt" label="收货时间" min-width="180" />
        <el-table-column prop="receivedBy" label="收货人ID" width="110" />
        <el-table-column prop="postedAt" label="过账时间" min-width="180" />
        <el-table-column label="明细数" width="90">
          <template #default="{ row }">{{ row.lines?.length ?? 0 }}</template>
        </el-table-column>
        <template #empty><el-empty description="暂无收货记录" /></template>
      </el-table>
      <pagination v-show="total > 0" v-model:page="query.pageNum" v-model:limit="query.pageSize" :total="total" @pagination="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" title="采购收货并过账" width="1120px" top="5vh" append-to-body>
      <el-alert
        title="提交后将按合格数量增加对应仓库库存，并生成库存事务；不合格数量单独登记。过账不可通过本页面撤销。"
        type="warning" :closable="false" show-icon class="mb-3"
      />
      <el-form :model="form" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="采购订单" required>
              <el-select v-model="form.purchaseOrderNo" filterable placeholder="选择已发布采购订单" class="w-full" :loading="ordersLoading" @change="loadOrder">
                <el-option v-for="item in orderOptions" :key="item.purchaseOrderNo" :label="`${item.purchaseOrderNo}（${item.orderStatus}）`" :value="item.purchaseOrderNo" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="收货单号" required>
              <el-input v-model="form.receiptNo" maxlength="64" placeholder="请输入唯一收货单号" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" maxlength="500" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <el-table v-loading="orderLoading" :data="lines" border stripe>
        <el-table-column prop="lineNo" label="行号" width="65" />
        <el-table-column prop="materialCode" label="物料编码" min-width="130" />
        <el-table-column prop="warehouseCode" label="入库仓库" min-width="120" />
        <el-table-column prop="orderedQuantity" label="订购数量" width="110" />
        <el-table-column prop="receivedQuantity" label="已收合格" width="110" />
        <el-table-column prop="rejectedQuantity" label="已拒收" width="100" />
        <el-table-column label="本次收货" width="145">
          <template #default="{ row }">
            <el-input-number v-model="row.receiveNow" :min="0" :max="remaining(row)" :precision="6" :step="1" controls-position="right" />
          </template>
        </el-table-column>
        <el-table-column label="本次合格" width="145">
          <template #default="{ row }">
            <el-input-number v-model="row.acceptedNow" :min="0" :max="row.receiveNow" :precision="6" :step="1" controls-position="right" />
          </template>
        </el-table-column>
        <el-table-column label="本次不合格" width="145">
          <template #default="{ row }">
            <el-input-number v-model="row.rejectedNow" :min="0" :max="row.receiveNow" :precision="6" :step="1" controls-position="right" />
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="140">
          <template #default="{ row }"><el-input v-model="row.remark" maxlength="500" /></template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-hasPermi="['mom:purchase-receipt:post']" type="primary" :loading="saving" :disabled="!lines.length" @click="submitReceipt">确认收货并过账</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { findMomPurchaseOrder, listMomPurchaseOrders, listMomPurchaseReceipts, postMomPurchaseReceipt } from '@/api/mom/master';

type ReceiptLine = {
  id: number; lineNo: number; materialCode: string; warehouseCode: string;
  orderedQuantity: number; receivedQuantity: number; rejectedQuantity: number;
  receiveNow: number; acceptedNow: number; rejectedNow: number; remark: string;
};
const loading = ref(false);
const saving = ref(false);
const ordersLoading = ref(false);
const orderLoading = ref(false);
const rows = ref<Record<string, any>[]>([]);
const total = ref(0);
const orderOptions = ref<Record<string, any>[]>([]);
const lines = ref<ReceiptLine[]>([]);
const query = reactive({ purchaseOrderNo: '', status: '', pageNum: 1, pageSize: 10 });
const dialogVisible = ref(false);
const form = reactive({ purchaseOrderNo: '', receiptNo: '', remark: '', idempotencyKey: '', receivedAt: '' });

async function load() {
  loading.value = true;
  try {
    const response = await listMomPurchaseReceipts(query);
    rows.value = response.data?.rows ?? [];
    total.value = response.data?.total ?? 0;
  } finally { loading.value = false; }
}
function search() { query.pageNum = 1; void load(); }
function reset() {
  query.purchaseOrderNo = ''; query.status = ''; query.pageNum = 1; query.pageSize = 10; void load();
}
async function openCreate() {
  form.purchaseOrderNo = ''; form.receiptNo = ''; form.remark = '';
  form.idempotencyKey = makeIdempotencyKey(); form.receivedAt = new Date().toISOString();
  lines.value = [];
  dialogVisible.value = true;
  ordersLoading.value = true;
  try {
    const response = await listMomPurchaseOrders({ pageNum: 1, pageSize: 100, status: 'RELEASED' });
    const partial = await listMomPurchaseOrders({ pageNum: 1, pageSize: 100, status: 'PARTIAL_RECEIVED' });
    orderOptions.value = [...(response.data?.rows ?? []), ...(partial.data?.rows ?? [])];
  } finally { ordersLoading.value = false; }
}
async function loadOrder(orderNo: string) {
  lines.value = [];
  if (!orderNo) return;
  orderLoading.value = true;
  try {
    const response = await findMomPurchaseOrder(orderNo);
    const orderLines = response.data?.lines ?? [];
    lines.value = orderLines.map((line: any) => ({
      id: line.id, lineNo: line.lineNo, materialCode: line.materialCode, warehouseCode: line.warehouseCode,
      orderedQuantity: Number(line.orderedQuantity), receivedQuantity: Number(line.receivedQuantity),
      rejectedQuantity: Number(line.rejectedQuantity), receiveNow: 0, acceptedNow: 0, rejectedNow: 0, remark: ''
    })).filter((line: ReceiptLine) => remaining(line) > 0);
  } finally { orderLoading.value = false; }
}
function remaining(line: ReceiptLine) {
  return Math.max(0, Number((line.orderedQuantity - line.receivedQuantity - line.rejectedQuantity).toFixed(6)));
}
function makeIdempotencyKey() {
  return typeof crypto !== 'undefined' && 'randomUUID' in crypto ? crypto.randomUUID() : `mom-receipt-${Date.now()}-${Math.random().toString(36).slice(2)}`;
}
async function submitReceipt() {
  if (!form.purchaseOrderNo || !form.receiptNo.trim()) {
    ElMessage.warning('请选择采购订单并填写收货单号'); return;
  }
  const selected = lines.value.filter(line => line.receiveNow > 0);
  if (!selected.length) { ElMessage.warning('至少填写一条本次收货数量'); return; }
  const invalid = selected.find(line => Math.abs(line.receiveNow - line.acceptedNow - line.rejectedNow) > 0.000001);
  if (invalid) { ElMessage.warning(`第${invalid.lineNo}行：本次收货数量必须等于合格数量与不合格数量之和`); return; }
  saving.value = true;
  try {
    await postMomPurchaseReceipt({
      receiptNo: form.receiptNo.trim(), idempotencyKey: form.idempotencyKey,
      purchaseOrderNo: form.purchaseOrderNo, receivedAt: form.receivedAt, remark: form.remark,
      lines: selected.map(line => ({
        purchaseOrderLineId: line.id, receivedQuantity: line.receiveNow,
        acceptedQuantity: line.acceptedNow, rejectedQuantity: line.rejectedNow, remark: line.remark
      }))
    });
    ElMessage.success('采购收货已过账，库存事务已提交');
    dialogVisible.value = false;
    await load();
  } finally { saving.value = false; }
}
onMounted(() => { void load(); });
</script>
