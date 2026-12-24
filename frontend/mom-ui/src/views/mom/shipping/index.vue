<template>
  <div class="p-2 app-container">
    <el-tabs v-model="tab">
      <el-tab-pane label="完工入库" name="receipt">
        <el-card shadow="never">
          <template #header><span class="font-bold">生产完工入库</span></template>
          <el-alert title="仅允许对已完成工序报工的车间工单办理完工入库；后端会校验工单可入库数量、租户、仓库和批次，并以幂等键防止重复入库。" type="info" :closable="false" class="mb-3" />
          <el-form :model="receiptForm" label-width="130px" class="max-w-3xl">
            <el-form-item label="入库单号" required><el-input v-model="receiptForm.receiptNo" maxlength="64" /></el-form-item>
            <el-form-item label="车间工单号" required><el-input v-model="receiptForm.workOrderNo" maxlength="64" /></el-form-item>
            <el-form-item label="入库仓库" required><el-input v-model="receiptForm.warehouseCode" maxlength="64" /></el-form-item>
            <el-form-item label="成品批次" required><el-input v-model="receiptForm.lotNo" maxlength="64" /></el-form-item>
            <el-form-item label="入库数量" required><el-input-number v-model="receiptForm.quantity" :min="0.000001" :precision="6" class="w-full" /></el-form-item>
            <el-form-item label="入库时间" required><el-date-picker v-model="receiptForm.receivedAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" class="w-full" /></el-form-item>
            <el-form-item label="备注"><el-input v-model="receiptForm.remark" maxlength="500" /></el-form-item>
            <el-form-item><el-button v-hasPermi="['mom:finished-goods:receipt:add']" type="primary" :loading="saving" @click="submitReceipt">确认完工入库</el-button></el-form-item>
          </el-form>
        </el-card>
      </el-tab-pane>
      <el-tab-pane label="销售发货" name="shipment">
        <el-card shadow="never" class="mb-3">
          <template #header><div class="flex items-center gap-2"><span class="font-bold">选择已发布销售订单</span><el-input v-model="salesKeyword" placeholder="销售订单号" clearable class="max-w-xs" /><el-button type="primary" :loading="salesLoading" @click="loadSalesOrders">查询</el-button></div></template>
          <el-table :data="salesOrders" border stripe highlight-current-row @current-change="selectSalesOrder">
            <el-table-column prop="salesOrderNo" label="销售订单号" min-width="160" /><el-table-column prop="customerCode" label="客户" width="130" />
            <el-table-column prop="orderStatus" label="状态" width="110" /><el-table-column prop="requestedDeliveryDate" label="要求交期" width="130" /><el-table-column prop="totalAmount" label="订单金额" width="120" />
          </el-table>
        </el-card>
        <el-card shadow="never" v-if="activeSalesOrder">
          <template #header><div class="flex items-center justify-between"><span class="font-bold">{{activeSalesOrder.salesOrderNo}} - 发货明细</span><el-button v-hasPermi="['mom:sales-shipment:add']" type="primary" :loading="saving" @click="submitShipment">确认发货</el-button></div></template>
          <el-form :model="shipmentForm" inline>
            <el-form-item label="发货单号" required><el-input v-model="shipmentForm.shipmentNo" maxlength="64" /></el-form-item>
            <el-form-item label="发货时间" required><el-date-picker v-model="shipmentForm.shippedAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" /></el-form-item>
            <el-form-item label="备注"><el-input v-model="shipmentForm.remark" maxlength="500" /></el-form-item>
          </el-form>
          <el-table :data="shipmentLines" border stripe>
            <el-table-column prop="lineNo" label="行号" width="70" /><el-table-column prop="materialCode" label="成品物料" min-width="130" />
            <el-table-column prop="orderedQuantity" label="订单数量" width="110" /><el-table-column prop="shippedQuantity" label="已发数量" width="110" />
            <el-table-column label="本次发货数量" width="170"><template #default="{row}"><el-input-number v-model="row.shipQuantity" :min="0" :max="Math.max(0,row.orderedQuantity-row.shippedQuantity)" :precision="6" /></template></el-table-column>
            <el-table-column label="发货仓库" width="150"><template #default="{row}"><el-input v-model="row.warehouseCode" maxlength="64" /></template></el-table-column>
            <el-table-column label="成品批次" width="170"><template #default="{row}"><el-input v-model="row.lotNo" maxlength="64" /></template></el-table-column>
          </el-table>
          <el-alert title="发货数量不得超过订单未发数量；后端还会校验指定仓库和批次的可用库存。每次发货提交使用独立幂等键，网络失败后请勿修改单号/数量后直接复用原单号。" type="info" :closable="false" class="mt-3" />
        </el-card>
        <el-empty v-else description="请先查询并选择销售订单" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { listMomSalesOrders, postMomFinishedGoodsReceipt, postMomSalesShipment } from '@/api/mom/master';
const tab=ref('receipt'),saving=ref(false),salesLoading=ref(false),salesKeyword=ref('');
const salesOrders=ref<Record<string,any>[]>([]),activeSalesOrder=ref<Record<string,any>|null>(null),shipmentLines=ref<Record<string,any>[]>([]);
const receiptForm=reactive({receiptNo:'',idempotencyKey:'',workOrderNo:'',warehouseCode:'',lotNo:'',quantity:1,receivedAt:utcDateTime(),remark:''});
const shipmentForm=reactive({shipmentNo:'',idempotencyKey:'',shippedAt:utcDateTime(),remark:''});
function makeKey(){return typeof crypto!=='undefined'&&'randomUUID'in crypto?crypto.randomUUID():`mom-${Date.now()}-${Math.random().toString(36).slice(2)}`;}
function utcDateTime(){const d=new Date();const z=(n:number)=>String(n).padStart(2,'0');return `${d.getFullYear()}-${z(d.getMonth()+1)}-${z(d.getDate())}T${z(d.getHours())}:${z(d.getMinutes())}:${z(d.getSeconds())}`;}
async function submitReceipt(){if(!receiptForm.receiptNo.trim()||!receiptForm.workOrderNo.trim()||!receiptForm.warehouseCode.trim()||!receiptForm.lotNo.trim()||receiptForm.quantity<=0){ElMessage.warning('请填写入库单号、工单、仓库、批次和有效数量');return;}if(!receiptForm.idempotencyKey)receiptForm.idempotencyKey=makeKey();saving.value=true;try{await postMomFinishedGoodsReceipt({...receiptForm,receivedAt:new Date(receiptForm.receivedAt).toISOString()});ElMessage.success('完工入库过账成功');Object.assign(receiptForm,{receiptNo:'',idempotencyKey:'',workOrderNo:'',warehouseCode:'',lotNo:'',quantity:1,receivedAt:utcDateTime(),remark:''});}finally{saving.value=false;}}
async function loadSalesOrders(){salesLoading.value=true;try{const [a,b]=await Promise.all([listMomSalesOrders({keyword:salesKeyword.value,status:'RELEASED',pageNum:1,pageSize:100}),listMomSalesOrders({keyword:salesKeyword.value,status:'PARTIAL_SHIPPED',pageNum:1,pageSize:100})]);salesOrders.value=[...(a.data?.rows??[]),...(b.data?.rows??[])];activeSalesOrder.value=null;shipmentLines.value=[];}finally{salesLoading.value=false;}}
function selectSalesOrder(row:Record<string,any>|null){if(!row)return;activeSalesOrder.value=row;shipmentLines.value=(row.lines??[]).filter((x:any)=>Number(x.orderedQuantity)>Number(x.shippedQuantity)).map((x:any)=>({...x,shipQuantity:0,warehouseCode:'',lotNo:''}));Object.assign(shipmentForm,{shipmentNo:'',idempotencyKey:'',shippedAt:utcDateTime(),remark:''});}
async function submitShipment(){if(!activeSalesOrder.value||!shipmentForm.shipmentNo.trim()){ElMessage.warning('请选择销售订单并填写发货单号');return;}const lines=shipmentLines.value.filter(x=>Number(x.shipQuantity)>0);if(!lines.length||lines.some(x=>!x.warehouseCode?.trim()||!x.lotNo?.trim()||x.shipQuantity>x.orderedQuantity-x.shippedQuantity)){ElMessage.warning('请为发货明细填写有效数量、仓库和批次，且不得超过未发数量');return;}if(!shipmentForm.idempotencyKey)shipmentForm.idempotencyKey=makeKey();saving.value=true;try{await postMomSalesShipment({...shipmentForm,salesOrderNo:activeSalesOrder.value.salesOrderNo,shippedAt:new Date(shipmentForm.shippedAt).toISOString(),lines:lines.map((x,i)=>({lineNo:i+1,salesOrderLineId:x.id,warehouseCode:x.warehouseCode,lotNo:x.lotNo,quantity:x.shipQuantity,remark:''}))});ElMessage.success('销售发货过账成功');await loadSalesOrders();}finally{saving.value=false;}}
onMounted(()=>{void loadSalesOrders();});
</script>