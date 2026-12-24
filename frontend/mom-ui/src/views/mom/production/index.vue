<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3">
      <el-form :inline="true" :model="query" @submit.prevent="loadOrders">
        <el-form-item label="生产订单"><el-input v-model="query.keyword" clearable placeholder="订单号/物料编码" /></el-form-item>
        <el-form-item label="状态"><el-input v-model="query.status" clearable placeholder="状态筛选" /></el-form-item>
        <el-form-item><el-button type="primary" @click="loadOrders">查询</el-button><el-button @click="reset">重置</el-button></el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="never">
      <template #header><div class="flex items-center justify-between"><span class="font-bold">生产订单与车间工单</span><el-button v-hasPermi="['mom:production-order:add']" type="primary" @click="openProductionCreate">创建生产订单</el-button></div></template>
      <el-table v-loading="loading" :data="orders" border stripe>
        <el-table-column prop="productionOrderNo" label="生产订单号" min-width="160" />
        <el-table-column prop="productMaterialCode" label="成品物料" min-width="130" />
        <el-table-column prop="plannedQuantity" label="计划数量" width="110" />
        <el-table-column prop="completedQuantity" label="完工数量" width="110" />
        <el-table-column prop="scrappedQuantity" label="报废数量" width="100" />
        <el-table-column prop="productionStatus" label="状态" width="110" />
        <el-table-column prop="plannedStartDate" label="计划开始" width="120" />
        <el-table-column prop="dueDate" label="交期" width="120" />
        <el-table-column label="操作" fixed="right" width="220">
          <template #default="{row}">
            <el-button v-if="row.productionStatus==='DRAFT'" v-hasPermi="['mom:production-order:release']" link type="primary" @click="releaseProduction(row)">发布</el-button>
            <el-button v-if="['RELEASED','IN_PROGRESS'].includes(row.productionStatus)" v-hasPermi="['mom:work-order:add']" link type="primary" @click="openWorkOrderCreate(row)">创建工单</el-button>
            <el-button link @click="openWorkOrders(row)">工单/进度</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无生产订单" /></template>
      </el-table>
      <pagination v-show="total>0" v-model:page="query.pageNum" v-model:limit="query.pageSize" :total="total" @pagination="loadOrders" />
    </el-card>

    <el-dialog v-model="productionVisible" title="创建生产订单" width="900px" append-to-body>
      <el-alert title="生产订单必须来源于已确认/已发布销售订单行；生产数量不能超过该销售行尚未分配的需求。BOM与工艺路线必须在计划开始日期有效且已发布。" type="info" :closable="false" class="mb-3" />
      <el-form :model="productionForm" label-width="125px">
        <el-form-item label="来源销售订单" required>
          <el-select v-model="productionForm.salesOrderNo" filterable class="w-full" :loading="salesLoading" placeholder="选择已确认或已发布销售订单" @change="loadSalesOrder">
            <el-option v-for="x in salesOrders" :key="x.salesOrderNo" :label="`${x.salesOrderNo}（${x.orderStatus}）`" :value="x.salesOrderNo" />
          </el-select>
        </el-form-item>
        <el-form-item label="销售订单行" required>
          <el-select v-model="productionForm.salesOrderLineId" class="w-full" placeholder="选择待生产产品行" @change="loadRevisions">
            <el-option v-for="x in salesLines" :key="x.id" :label="`${x.lineNo} / ${x.materialCode} / 未发 ${remainingSales(x)}`" :value="x.id" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="生产订单号" required><el-input v-model="productionForm.productionOrderNo" maxlength="64" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="产品物料"><el-input :model-value="selectedSalesLine?.materialCode??''" disabled /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="计划数量" required><el-input-number v-model="productionForm.plannedQuantity" :min="0.000001" :max="selectedSalesLine?remainingSales(selectedSalesLine):undefined" :precision="6" class="w-full" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="优先级"><el-input-number v-model="productionForm.priorityNo" :min="1" :max="9" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="计划开始" required><el-date-picker v-model="productionForm.plannedStartDate" type="date" value-format="YYYY-MM-DD" class="w-full" @change="loadRevisions" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="计划交期" required><el-date-picker v-model="productionForm.dueDate" type="date" value-format="YYYY-MM-DD" class="w-full" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="BOM版本" required><el-select v-model="productionForm.bomId" class="w-full"><el-option v-for="x in boms" :key="x.bomId" :label="`${x.bomCode} / V${x.revisionNo}`" :value="x.bomId" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="工艺路线" required><el-select v-model="productionForm.routingId" class="w-full"><el-option v-for="x in routings" :key="x.routingId" :label="`${x.routingCode} / V${x.revisionNo}`" :value="x.routingId" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="生产批次"><el-input v-model="productionForm.lotNo" maxlength="64" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="productionForm.remark" maxlength="500" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer><el-button @click="productionVisible=false">取消</el-button><el-button v-hasPermi="['mom:production-order:add']" type="primary" :loading="saving" @click="submitProduction">保存生产订单</el-button></template>
    </el-dialog>

    <el-dialog v-model="workVisible" title="创建车间工单" width="620px" append-to-body>
      <el-form :model="workForm" label-width="120px">
        <el-form-item label="生产订单"><el-input :model-value="workForm.productionOrderNo" disabled /></el-form-item>
        <el-form-item label="工单号" required><el-input v-model="workForm.workOrderNo" maxlength="64" /></el-form-item>
        <el-form-item label="计划数量" required><el-input-number v-model="workForm.plannedQuantity" :min="0.000001" :max="workForm.remainingQuantity" :precision="6" class="w-full" /></el-form-item>
        <el-form-item label="生产批次"><el-input v-model="workForm.lotNo" maxlength="64" /></el-form-item>
        <el-form-item label="班组"><el-input v-model="workForm.assignedTeamCode" maxlength="64" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="workForm.remark" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="workVisible=false">取消</el-button><el-button v-hasPermi="['mom:work-order:add']" type="primary" :loading="saving" @click="submitWorkOrder">保存工单</el-button></template>
    </el-dialog>

    <el-drawer v-model="workDrawer" title="车间工单与执行进度" size="78%">
      <div class="mb-3 flex justify-between">
        <div><span class="font-bold">{{activeProduction?.productionOrderNo}}</span><span class="ml-3 text-gray-500">{{activeProduction?.productMaterialCode}}</span></div>
        <el-button v-hasPermi="['mom:work-order:add']" type="primary" @click="openWorkOrderCreate(activeProduction)">创建工单</el-button>
      </div>
      <el-table v-loading="workLoading" :data="workOrders" border stripe>
        <el-table-column prop="workOrderNo" label="工单号" min-width="160" /><el-table-column prop="productMaterialCode" label="产品" min-width="120" />
        <el-table-column prop="plannedQuantity" label="计划" width="100" /><el-table-column prop="completedQuantity" label="合格" width="100" /><el-table-column prop="scrappedQuantity" label="报废" width="100" />
        <el-table-column prop="workOrderStatus" label="状态" width="100" />
        <el-table-column label="操作" min-width="290" fixed="right"><template #default="{row}">
          <el-button v-if="row.workOrderStatus==='DRAFT'" v-hasPermi="['mom:work-order:release']" link type="primary" @click="releaseWork(row)">发布</el-button>
          <el-button v-if="['RELEASED','IN_PROGRESS'].includes(row.workOrderStatus)" link type="primary" @click="openProgress(row)">工序进度</el-button>
          <el-button v-if="['RELEASED','IN_PROGRESS'].includes(row.workOrderStatus)" v-hasPermi="['mom:work-report:add']" link type="success" @click="openReport(row)">报工</el-button>
          <el-button v-if="['RELEASED','IN_PROGRESS'].includes(row.workOrderStatus)" v-hasPermi="['mom:work-order-material:add']" link type="primary" @click="openMaterialRequest(row)">物料领退料</el-button>
          <el-button v-if="['RELEASED','IN_PROGRESS'].includes(row.workOrderStatus)" v-hasPermi="['mom:wip:transfer']" link type="success" @click="openWipTransfer(row)">WIP流转</el-button>
        </template></el-table-column>
      </el-table>
    </el-drawer>

    <el-dialog v-model="materialVisible" title="工单专用物料领用/退回/补料" width="760px" append-to-body>
      <el-alert title="生产工单物料必须通过专用请求过账：领用受BOM用量约束，退回不得超过净领用量，补料必须经审批；禁止使用库存手工调整代替工单领退料。" type="info" :closable="false" class="mb-3" />
      <el-form :model="materialForm" label-width="125px">
        <el-form-item label="工单号"><el-input :model-value="materialForm.workOrderNo" disabled /></el-form-item>
        <el-form-item label="请求单号" required><el-input v-model="materialForm.requestNo" maxlength="64" /></el-form-item>
        <el-form-item label="请求类型" required><el-select v-model="materialForm.requestType" class="w-full"><el-option label="领料 ISSUE" value="ISSUE" /><el-option label="退料 RETURN" value="RETURN" /><el-option label="补料 SUPPLEMENT" value="SUPPLEMENT" /></el-select></el-form-item>
        <el-form-item label="对应工序" required><el-select v-model="materialForm.operationNo" class="w-full"><el-option v-for="x in materialOperations" :key="x.operationNo" :label="`${x.operationNo} / ${x.operationName}`" :value="x.operationNo" /></el-select></el-form-item>
        <el-form-item label="物料编码" required><el-input v-model="materialForm.materialCode" maxlength="64" /></el-form-item>
        <el-form-item label="仓库编码" required><el-input v-model="materialForm.warehouseCode" maxlength="64" /></el-form-item>
        <el-form-item label="物料批次" required><el-input v-model="materialForm.lotNo" maxlength="64" /></el-form-item>
        <el-form-item label="数量" required><el-input-number v-model="materialForm.quantity" :min="0.000001" :precision="6" class="w-full" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="materialForm.remark" maxlength="500" /></el-form-item>
      </el-form>
      <el-descriptions v-if="materialRequestReceipt" :column="3" border class="mb-3">
        <el-descriptions-item label="请求单号">{{materialRequestReceipt.requestNo}}</el-descriptions-item>
        <el-descriptions-item label="状态">{{materialRequestReceipt.status}}</el-descriptions-item>
        <el-descriptions-item label="明细行数">{{materialRequestReceipt.lineCount}}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="materialVisible=false">关闭</el-button>
        <el-button v-if="!materialRequestReceipt" v-hasPermi="['mom:work-order-material:add']" type="primary" :loading="saving" @click="submitMaterialRequest">创建请求</el-button>
        <el-button v-if="materialRequestReceipt?.status==='PENDING_APPROVAL'" v-hasPermi="['mom:work-order-material:supplement:approve']" type="warning" :loading="saving" @click="approveSupplement">审批补料</el-button>
        <el-button v-if="['DRAFT','APPROVED'].includes(materialRequestReceipt?.status)" v-hasPermi="['mom:work-order-material:post']" type="success" :loading="saving" @click="postMaterialRequest">过账</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="wipVisible" title="工序在制品流转" width="650px" append-to-body>
      <el-alert title="只能从紧邻的前序工序向后序工序流转，数量不能超过前序合格未转出数量或后序剩余产能；每笔流转使用幂等键。" type="info" :closable="false" class="mb-3" />
      <el-form :model="wipForm" label-width="120px">
        <el-form-item label="工单号"><el-input :model-value="wipForm.workOrderNo" disabled /></el-form-item>
        <el-form-item label="流转单号" required><el-input v-model="wipForm.transferNo" maxlength="64" /></el-form-item>
        <el-form-item label="来源工序" required><el-select v-model="wipForm.fromOperationNo" class="w-full"><el-option v-for="x in materialOperations" :key="x.operationNo" :label="`${x.operationNo} / ${x.operationName} / ${x.operationStatus}`" :value="x.operationNo" /></el-select></el-form-item>
        <el-form-item label="目标工序" required><el-select v-model="wipForm.toOperationNo" class="w-full"><el-option v-for="x in materialOperations" :key="x.operationNo" :label="`${x.operationNo} / ${x.operationName}`" :value="x.operationNo" /></el-select></el-form-item>
        <el-form-item label="流转数量" required><el-input-number v-model="wipForm.quantity" :min="0.000001" :precision="6" class="w-full" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="wipForm.remark" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="wipVisible=false">取消</el-button><el-button v-hasPermi="['mom:wip:transfer']" type="primary" :loading="saving" @click="submitWipTransfer">确认流转</el-button></template>
    </el-dialog>

    <el-dialog v-model="progressVisible" title="工单工序进度" width="900px" append-to-body>
      <div class="mb-2 font-bold">{{activeWork?.workOrderNo}}</div>
      <el-table :data="progress?.operations??[]" border>
        <el-table-column prop="operationNo" label="工序号" width="90" /><el-table-column prop="operationCode" label="编码" width="120" /><el-table-column prop="operationName" label="工序名称" min-width="150" />
        <el-table-column prop="operationStatus" label="状态" width="110" /><el-table-column prop="plannedQuantity" label="计划" width="100" /><el-table-column prop="completedQuantity" label="合格" width="100" /><el-table-column prop="scrappedQuantity" label="报废" width="100" /><el-table-column prop="reportCount" label="报工次数" width="100" />
        <el-table-column label="操作" width="110"><template #default="{row}"><el-button v-if="row.operationStatus==='PENDING'" v-hasPermi="['mom:work-order:dispatch']" link type="primary" @click="dispatch(row)">派工</el-button></template></el-table-column>
      </el-table>
      <template #footer><el-button @click="progressVisible=false">关闭</el-button></template>
    </el-dialog>

    <el-dialog v-model="reportVisible" title="车间生产报工" width="650px" append-to-body>
      <el-alert title="必须先派工才能报工。报工支持幂等重试，合格与报废数量之和必须大于零。" type="info" :closable="false" class="mb-3" />
      <el-form :model="reportForm" label-width="120px">
        <el-form-item label="工单号"><el-input :model-value="reportForm.workOrderNo" disabled /></el-form-item>
        <el-form-item label="工序" required><el-select v-model="reportForm.operationNo" class="w-full"><el-option v-for="x in reportOperations" :key="x.operationNo" :label="`${x.operationNo} / ${x.operationName} / ${x.operationStatus}`" :value="x.operationNo" /></el-select></el-form-item>
        <el-form-item label="报工单号" required><el-input v-model="reportForm.reportNo" maxlength="64" /></el-form-item>
        <el-form-item label="合格数量"><el-input-number v-model="reportForm.goodQuantity" :min="0" :precision="6" class="w-full" /></el-form-item>
        <el-form-item label="报废数量"><el-input-number v-model="reportForm.scrapQuantity" :min="0" :precision="6" class="w-full" /></el-form-item>
        <el-form-item label="班次" required><el-input v-model="reportForm.shiftCode" maxlength="24" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="reportForm.remark" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="reportVisible=false">取消</el-button><el-button v-hasPermi="['mom:work-report:add']" type="primary" :loading="saving" @click="submitReport">提交报工</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { approveMomWorkOrderSupplement, createMomProductionOrder, createMomWorkOrder, createMomWorkOrderMaterialRequest, dispatchMomOperation, findMomSalesOrder, getMomWorkOrderProgress, listMomEffectiveBoms, listMomEffectiveRoutings, listMomProductionOrders, listMomSalesOrders, listMomWorkOrders, releaseMomProductionOrder, releaseMomWorkOrder, reportMomWork, postMomWorkOrderMaterialRequest, postMomWipTransfer } from '@/api/mom/master';
const loading=ref(false),saving=ref(false),salesLoading=ref(false),workLoading=ref(false);
const orders=ref<Record<string,any>[]>([]),salesOrders=ref<Record<string,any>[]>([]),salesLines=ref<Record<string,any>[]>([]),boms=ref<Record<string,any>[]>([]),routings=ref<Record<string,any>[]>([]);
const workOrders=ref<Record<string,any>[]>([]),progress=ref<Record<string,any>|null>(null);
const materialVisible=ref(false),materialRequestReceipt=ref<Record<string,any>|null>(null);
const wipVisible=ref(false);
const total=ref(0),productionVisible=ref(false),workVisible=ref(false),workDrawer=ref(false),progressVisible=ref(false),reportVisible=ref(false);
const activeProduction=ref<Record<string,any>|null>(null),activeWork=ref<Record<string,any>|null>(null);
const query=reactive({keyword:'',status:'',pageNum:1,pageSize:10});
const productionForm=reactive({salesOrderNo:'',salesOrderId:0,salesOrderLineId:0,productionOrderNo:'',productMaterialCode:'',plannedQuantity:1,plannedStartDate:new Date().toISOString().slice(0,10),dueDate:new Date().toISOString().slice(0,10),bomId:0,routingId:0,lotNo:'',priorityNo:5,remark:''});
const workForm=reactive({productionOrderNo:'',workOrderNo:'',plannedQuantity:1,remainingQuantity:1,lotNo:'',assignedTeamCode:'',remark:''});
const reportForm=reactive({workOrderNo:'',operationNo:0,reportNo:'',idempotencyKey:'',goodQuantity:1,scrapQuantity:0,shiftCode:'DAY',reportedAt:'',remark:''});
const materialForm=reactive({workOrderNo:'',requestNo:'',requestType:'ISSUE',operationNo:0,materialCode:'',warehouseCode:'',lotNo:'',quantity:1,remark:''});
const wipForm=reactive({workOrderNo:'',transferNo:'',idempotencyKey:'',fromOperationNo:0,toOperationNo:0,quantity:1,remark:''});
const selectedSalesLine=computed(()=>salesLines.value.find(x=>x.id===productionForm.salesOrderLineId));
const reportOperations=computed(()=>progress.value?.operations?.filter((x:any)=>['DISPATCHED','IN_PROGRESS'].includes(x.operationStatus))??[]);
const materialOperations=computed(()=>progress.value?.operations??[]);
function remainingSales(x:Record<string,any>){return Math.max(0,Number((Number(x.orderedQuantity)-Number(x.shippedQuantity)).toFixed(6)));}
async function loadOrders(){loading.value=true;try{const r=await listMomProductionOrders(query);orders.value=r.data?.rows??[];total.value=r.data?.total??0;}finally{loading.value=false;}}
function reset(){query.keyword='';query.status='';query.pageNum=1;void loadOrders();}
async function openProductionCreate(){
 Object.assign(productionForm,{salesOrderNo:'',salesOrderId:0,salesOrderLineId:0,productionOrderNo:'',productMaterialCode:'',plannedQuantity:1,plannedStartDate:new Date().toISOString().slice(0,10),dueDate:new Date().toISOString().slice(0,10),bomId:0,routingId:0,lotNo:'',priorityNo:5,remark:''});salesLines.value=[];boms.value=[];routings.value=[];productionVisible.value=true;salesLoading.value=true;
 try{const [a,b]=await Promise.all([listMomSalesOrders({status:'CONFIRMED',pageNum:1,pageSize:100}),listMomSalesOrders({status:'RELEASED',pageNum:1,pageSize:100})]);salesOrders.value=[...(a.data?.rows??[]),...(b.data?.rows??[])];}finally{salesLoading.value=false;}
}
async function loadSalesOrder(no:string){salesLines.value=[];productionForm.salesOrderId=0;productionForm.salesOrderLineId=0;if(!no)return;const r=await findMomSalesOrder(no);productionForm.salesOrderId=r.data.id;salesLines.value=(r.data.lines??[]).filter((x:any)=>remainingSales(x)>0);}
async function loadRevisions(){
 const line=selectedSalesLine.value;if(!line)return;productionForm.productMaterialCode=line.materialCode;productionForm.bomId=0;productionForm.routingId=0;
 const params={parentMaterialCode:line.materialCode,productionDate:productionForm.plannedStartDate};
 const [b,r]=await Promise.all([listMomEffectiveBoms(params),listMomEffectiveRoutings(params)]);boms.value=b.data??[];routings.value=r.data??[];
}
async function submitProduction(){
 const line=selectedSalesLine.value;if(!line||!productionForm.salesOrderId||!productionForm.productionOrderNo.trim()||!productionForm.bomId||!productionForm.routingId||productionForm.plannedQuantity<=0){ElMessage.warning('请完整选择销售订单行、BOM、工艺路线并填写生产订单信息');return;}
 if(productionForm.plannedQuantity>remainingSales(line)){ElMessage.warning('计划生产数量不能超过销售行未分配数量');return;}
 if(productionForm.plannedStartDate>productionForm.dueDate){ElMessage.warning('计划开始日期不能晚于交期');return;}
 saving.value=true;try{const r=await createMomProductionOrder({...productionForm,productMaterialCode:line.materialCode});ElMessage.success('生产订单已创建');productionVisible.value=false;orders.value.unshift(r.data);await loadOrders();}finally{saving.value=false;}
}
async function releaseProduction(row:Record<string,any>){await ElMessageBox.confirm('发布生产订单后可创建车间工单，确认发布？','发布生产订单',{type:'warning'});await releaseMomProductionOrder(row.productionOrderNo);ElMessage.success('生产订单已发布');await loadOrders();}
function openWorkOrderCreate(row:Record<string,any>){activeProduction.value=row;const remaining=Math.max(0,Number((row.plannedQuantity-row.completedQuantity).toFixed(6)));Object.assign(workForm,{productionOrderNo:row.productionOrderNo,workOrderNo:'',plannedQuantity:remaining||1,remainingQuantity:remaining,lotNo:row.lotNo??'',assignedTeamCode:'',remark:''});workVisible.value=true;}
async function submitWorkOrder(){if(!workForm.workOrderNo.trim()||workForm.plannedQuantity<=0||workForm.plannedQuantity>workForm.remainingQuantity){ElMessage.warning('请填写工单号和有效的工单计划数量');return;}saving.value=true;try{await createMomWorkOrder({...workForm});ElMessage.success('车间工单已创建');workVisible.value=false;if(activeProduction.value)await loadWorkOrders(activeProduction.value.productionOrderNo);}finally{saving.value=false;}}
async function openWorkOrders(row:Record<string,any>){activeProduction.value=row;workDrawer.value=true;await loadWorkOrders(row.productionOrderNo);}
async function loadWorkOrders(no:string){workLoading.value=true;try{const r=await listMomWorkOrders({productionOrderNo:no,pageNum:1,pageSize:100});workOrders.value=r.data?.rows??[];}finally{workLoading.value=false;}}
async function releaseWork(row:Record<string,any>){await ElMessageBox.confirm('发布工单后可进行工序派工和报工，确认发布？','发布工单',{type:'warning'});await releaseMomWorkOrder(row.workOrderNo);ElMessage.success('工单已发布');if(activeProduction.value)await loadWorkOrders(activeProduction.value.productionOrderNo);}
async function openProgress(row:Record<string,any>){activeWork.value=row;const r=await getMomWorkOrderProgress(row.workOrderNo);progress.value=r.data;progressVisible.value=true;}
async function dispatch(row:Record<string,any>){await ElMessageBox.confirm(`确认派工工序 ${row.operationNo} - ${row.operationName}？`,'工序派工',{type:'warning'});await dispatchMomOperation(activeWork.value!.workOrderNo,row.operationNo);ElMessage.success('工序派工成功');await openProgress(activeWork.value!);}
async function openWipTransfer(row:Record<string,any>|null){if(!row)return;activeWork.value=row;const r=await getMomWorkOrderProgress(row.workOrderNo);progress.value=r.data;const ops=materialOperations.value;Object.assign(wipForm,{workOrderNo:row.workOrderNo,transferNo:'',idempotencyKey:'',fromOperationNo:ops[0]?.operationNo??0,toOperationNo:ops[1]?.operationNo??0,quantity:1,remark:''});wipVisible.value=true;}
async function submitWipTransfer(){if(!wipForm.transferNo.trim()||!wipForm.fromOperationNo||!wipForm.toOperationNo||wipForm.fromOperationNo===wipForm.toOperationNo||wipForm.quantity<=0){ElMessage.warning('请填写流转单号、不同的前后工序及有效数量');return;}if(!wipForm.idempotencyKey)wipForm.idempotencyKey=makeKey();saving.value=true;try{await postMomWipTransfer({...wipForm});ElMessage.success('工序WIP流转过账成功');wipVisible.value=false;}finally{saving.value=false;}}
async function openMaterialRequest(row:Record<string,any>|null){if(!row)return;activeWork.value=row;const r=await getMomWorkOrderProgress(row.workOrderNo);progress.value=r.data;materialRequestReceipt.value=null;Object.assign(materialForm,{workOrderNo:row.workOrderNo,requestNo:'',requestType:'ISSUE',operationNo:materialOperations.value[0]?.operationNo??0,materialCode:'',warehouseCode:'',lotNo:row.lotNo??'',quantity:1,remark:''});materialVisible.value=true;}
async function submitMaterialRequest(){if(!materialForm.requestNo.trim()||!materialForm.operationNo||!materialForm.materialCode.trim()||!materialForm.warehouseCode.trim()||!materialForm.lotNo.trim()||materialForm.quantity<=0){ElMessage.warning('请填写请求单号、工序、物料、仓库、批次和有效数量');return;}saving.value=true;try{const r=await createMomWorkOrderMaterialRequest({...materialForm,lines:[{lineNo:1,materialCode:materialForm.materialCode,warehouseCode:materialForm.warehouseCode,lotNo:materialForm.lotNo,quantity:materialForm.quantity,remark:materialForm.remark}]});materialRequestReceipt.value=r.data;ElMessage.success('工单物料请求已创建');}finally{saving.value=false;}}
async function approveSupplement(){if(!materialRequestReceipt.value)return;const reason=await ElMessageBox.prompt('请输入补料审批原因','审批补料',{inputType:'textarea',inputValidator:(v:string)=>!!v?.trim()||'审批原因不能为空'});saving.value=true;try{const r=await approveMomWorkOrderSupplement(materialRequestReceipt.value.requestNo,reason.value);materialRequestReceipt.value=r.data;ElMessage.success('补料请求已批准');}finally{saving.value=false;}}
async function postMaterialRequest(){if(!materialRequestReceipt.value)return;await ElMessageBox.confirm('确认按工单BOM、批次和库存约束过账此物料请求？','物料请求过账',{type:'warning'});saving.value=true;try{const r=await postMomWorkOrderMaterialRequest(materialRequestReceipt.value.requestNo);materialRequestReceipt.value=r.data;ElMessage.success('工单物料请求过账成功');}finally{saving.value=false;}}
async function openReport(row:Record<string,any>){activeWork.value=row;const r=await getMomWorkOrderProgress(row.workOrderNo);progress.value=r.data;Object.assign(reportForm,{workOrderNo:row.workOrderNo,operationNo:reportOperations.value[0]?.operationNo??0,reportNo:'',idempotencyKey:makeKey(),goodQuantity:1,scrapQuantity:0,shiftCode:'DAY',reportedAt:localDateTime(),remark:''});if(!reportOperations.value.length){ElMessage.warning('当前工单没有已派工工序，请先进行工序派工');return;}reportVisible.value=true;}
function makeKey(){return typeof crypto!=='undefined'&&'randomUUID'in crypto?crypto.randomUUID():`mom-report-${Date.now()}-${Math.random().toString(36).slice(2)}`;}
function localDateTime(){const d=new Date();const z=(n:number)=>String(n).padStart(2,'0');return `${d.getFullYear()}-${z(d.getMonth()+1)}-${z(d.getDate())}T${z(d.getHours())}:${z(d.getMinutes())}:${z(d.getSeconds())}`;}
async function submitReport(){if(!reportForm.reportNo.trim()||!reportForm.operationNo||!reportForm.shiftCode.trim()||reportForm.goodQuantity+reportForm.scrapQuantity<=0){ElMessage.warning('请填写报工单号、工序、班次及有效报工数量');return;}saving.value=true;try{await reportMomWork({...reportForm});ElMessage.success('生产报工已提交');reportVisible.value=false;if(activeWork.value){const r=await getMomWorkOrderProgress(activeWork.value.workOrderNo);progress.value=r.data;await loadWorkOrders(activeProduction.value!.productionOrderNo);}}finally{saving.value=false;}}
onMounted(()=>{void loadOrders();});
</script>