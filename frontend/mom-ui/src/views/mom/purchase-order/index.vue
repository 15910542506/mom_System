<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3">
      <el-form :inline="true" :model="query" @submit.prevent="search">
        <el-form-item label="采购单号/供应商">
          <el-input v-model="query.keyword" clearable placeholder="请输入关键字" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部状态" style="width: 150px">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已发布" value="RELEASED" />
            <el-option label="部分收货" value="PARTIAL_RECEIVED" />
            <el-option label="已收货" value="RECEIVED" />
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
          <span class="font-bold">采购订单</span>
          <el-button v-hasPermi="['mom:purchase-order:add']" type="primary" plain icon="Plus" @click="openCreate">新建采购订单</el-button>
        </div>
      </template>
      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="purchaseOrderNo" label="采购单号" min-width="160" />
        <el-table-column prop="supplierCode" label="供应商编码" min-width="130" />
        <el-table-column prop="orderDate" label="订单日期" width="120" />
        <el-table-column prop="expectedDate" label="预计到货" width="120" />
        <el-table-column prop="currencyCode" label="币种" width="90" />
        <el-table-column prop="totalAmount" label="订单金额" width="130" align="right" />
        <el-table-column prop="orderStatus" label="状态" width="130">
          <template #default="{ row }"><el-tag :type="statusType(row.orderStatus)">{{ statusLabel(row.orderStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="明细数" width="90" align="center">
          <template #default="{ row }">{{ row.lines?.length ?? 0 }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="100">
          <template #default="{ row }">
            <el-button v-if="row.orderStatus === 'DRAFT'" v-hasPermi="['mom:purchase-order:release']" link type="primary" @click="handleRelease(row)">发布</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无采购订单" /></template>
      </el-table>
      <pagination v-show="total > 0" v-model:page="query.pageNum" v-model:limit="query.pageSize" :total="total" @pagination="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" title="新建采购订单草稿" width="760px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="112px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="采购单号" prop="purchaseOrderNo"><el-input v-model="form.purchaseOrderNo" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="供应商编码" prop="supplierCode"><el-input v-model="form.supplierCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="订单日期" prop="orderDate"><el-date-picker v-model="form.orderDate" value-format="YYYY-MM-DD" type="date" class="w-full" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="预计到货" prop="expectedDate"><el-date-picker v-model="form.expectedDate" value-format="YYYY-MM-DD" type="date" class="w-full" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="币种" prop="currencyCode"><el-input v-model="form.currencyCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="汇率" prop="exchangeRate"><el-input-number v-model="form.exchangeRate" :min="0.000001" :precision="6" class="w-full" /></el-form-item></el-col>
        </el-row>
        <el-divider content-position="left">采购明细（首版录入一条明细）</el-divider>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="物料编码" prop="line.materialCode"><el-input v-model="form.line.materialCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="收货仓库" prop="line.warehouseCode"><el-input v-model="form.line.warehouseCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="采购数量" prop="line.quantity"><el-input-number v-model="form.line.quantity" :min="0.000001" :precision="3" class="w-full" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="计量单位" prop="line.unitCode"><el-input v-model="form.line.unitCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="含税单价" prop="line.unitPrice"><el-input-number v-model="form.line.unitPrice" :min="0" :precision="4" class="w-full" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="明细到货日"><el-date-picker v-model="form.line.expectedDate" value-format="YYYY-MM-DD" type="date" class="w-full" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存草稿</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import type { FormInstance, FormRules } from 'element-plus';
import { createMomPurchaseOrderDraft, listMomPurchaseOrders, releaseMomPurchaseOrder } from '@/api/mom/master';
import modal from '@/plugins/modal';

const loading = ref(false);
const saving = ref(false);
const rows = ref<Record<string, any>[]>([]);
const total = ref(0);
const query = reactive({ keyword: '', status: '', from: '', to: '', pageNum: 1, pageSize: 10 });
const dialogVisible = ref(false);
const formRef = ref<FormInstance>();
const form = reactive({
  purchaseOrderNo: '', supplierCode: '', orderDate: '', expectedDate: '', currencyCode: 'CNY', exchangeRate: 1,
  remark: '',
  line: { materialCode: '', warehouseCode: '', quantity: undefined as number | undefined, unitCode: '', unitPrice: undefined as number | undefined, expectedDate: '', remark: '' }
});
const rules: FormRules = {
  purchaseOrderNo: [{ required: true, message: '请输入采购单号', trigger: 'blur' }],
  supplierCode: [{ required: true, message: '请输入供应商编码', trigger: 'blur' }],
  orderDate: [{ required: true, message: '请选择订单日期', trigger: 'change' }],
  currencyCode: [{ required: true, message: '请输入币种', trigger: 'blur' }],
  'line.materialCode': [{ required: true, message: '请输入物料编码', trigger: 'blur' }],
  'line.warehouseCode': [{ required: true, message: '请输入收货仓库', trigger: 'blur' }],
  'line.quantity': [{ required: true, message: '请输入采购数量', trigger: 'change' }],
  'line.unitCode': [{ required: true, message: '请输入计量单位', trigger: 'blur' }],
  'line.unitPrice': [{ required: true, message: '请输入单价', trigger: 'change' }]
};
async function load() {
  loading.value = true;
  try {
    const response = await listMomPurchaseOrders(query);
    rows.value = response.data?.rows ?? [];
    total.value = response.data?.total ?? 0;
  } finally {
    loading.value = false;
  }
}
function search() { query.pageNum = 1; void load(); }
function reset() { query.keyword = ''; query.status = ''; query.from = ''; query.to = ''; query.pageNum = 1; void load(); }
function openCreate() {
  Object.assign(form, {
    purchaseOrderNo: '', supplierCode: '', orderDate: new Date().toISOString().slice(0, 10),
    expectedDate: '', currencyCode: 'CNY', exchangeRate: 1, remark: '',
    line: { materialCode: '', warehouseCode: '', quantity: undefined, unitCode: '', unitPrice: undefined, expectedDate: '', remark: '' }
  });
  dialogVisible.value = true;
}
async function save() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  saving.value = true;
  try {
    const { line, ...header } = form;
    await createMomPurchaseOrderDraft({ ...header, lines: [{ ...line }] });
    ElMessage.success('采购订单草稿已保存');
    dialogVisible.value = false;
    await load();
  } finally {
    saving.value = false;
  }
}
async function handleRelease(row: Record<string, any>) {
  await modal.confirm(`确认发布采购订单 ${row.purchaseOrderNo}？发布后将锁定订单内容。`);
  await releaseMomPurchaseOrder(row.purchaseOrderNo);
  ElMessage.success('采购订单已发布');
  await load();
}
function statusLabel(status: string) {
  return ({ DRAFT: '草稿', RELEASED: '已发布', PARTIAL_RECEIVED: '部分收货', RECEIVED: '已收货', CANCELLED: '已取消' } as Record<string, string>)[status] ?? status;
}
function statusType(status: string) {
  return status === 'RECEIVED' ? 'success' : status === 'DRAFT' ? 'info' : status === 'CANCELLED' ? 'danger' : 'warning';
}
void load();
</script>
