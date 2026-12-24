<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3">
      <template #header><div class="flex items-center justify-between"><span class="font-bold">质量计划维护</span><div class="flex gap-2"><el-button v-hasPermi="['mom:quality:plan:query']" @click="loadQualityPlans">刷新</el-button><el-button v-hasPermi="['mom:quality:plan:add']" type="primary" @click="planDialog=true">新增质量计划</el-button></div></div></template>
      <el-table :data="qualityPlans" border stripe>
        <el-table-column prop="planCode" label="计划编码" min-width="130"/><el-table-column prop="planName" label="计划名称" min-width="180"/>
        <el-table-column prop="materialCode" label="物料" width="120"/><el-table-column prop="inspectionType" label="检验类型" width="120"/>
        <el-table-column prop="revisionNo" label="版本" width="70"/><el-table-column prop="effectiveFrom" label="生效日期" width="120"/>
        <el-table-column prop="planStatus" label="状态" width="100"/>
        <el-table-column label="操作" width="120"><template #default="{row}"><el-button v-if="row.planStatus==='DRAFT'" v-hasPermi="['mom:quality:plan:release']" link type="success" @click="releasePlan(row)">发布</el-button></template></el-table-column>
      </el-table>
    </el-card>
    <el-dialog v-model="planDialog" title="新增质量计划草稿" width="1100px" append-to-body>
      <el-form :model="planForm" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="计划编码" required><el-input v-model="planForm.planCode" maxlength="64"/></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="计划名称" required><el-input v-model="planForm.planName" maxlength="160"/></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="物料编码" required><el-input v-model="planForm.materialCode" maxlength="64"/></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="检验类型" required><el-select v-model="planForm.inspectionType" class="w-full"><el-option label="来料检验" value="INCOMING"/><el-option label="过程检验" value="IN_PROCESS"/><el-option label="最终检验" value="FINAL"/></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="版本号" required><el-input-number v-model="planForm.revisionNo" :min="1" class="w-full"/></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="抽样方式"><el-select v-model="planForm.samplingMethod" class="w-full"><el-option label="固定抽样" value="FIXED_SAMPLE"/></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="生效日期" required><el-date-picker v-model="planForm.effectiveFrom" value-format="YYYY-MM-DD" class="w-full"/></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="失效日期"><el-date-picker v-model="planForm.effectiveTo" value-format="YYYY-MM-DD" clearable class="w-full"/></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="planForm.remark" maxlength="500"/></el-form-item></el-col>
        </el-row>
      </el-form>
      <div class="flex items-center justify-between mb-2"><span class="font-bold">检验特性</span><el-button @click="addPlanCharacteristic">增加特性</el-button></div>
      <el-table :data="planForm.characteristics" border>
        <el-table-column label="编码" min-width="120"><template #default="{row}"><el-input v-model="row.code" maxlength="64"/></template></el-table-column>
        <el-table-column label="名称" min-width="130"><template #default="{row}"><el-input v-model="row.name" maxlength="160"/></template></el-table-column>
        <el-table-column label="类型" width="120"><template #default="{row}"><el-select v-model="row.type"><el-option label="变量型" value="VARIABLE"/><el-option label="属性型" value="ATTRIBUTE"/></el-select></template></el-table-column>
        <el-table-column label="单位" width="90"><template #default="{row}"><el-input v-model="row.unitCode" :disabled="row.type==='ATTRIBUTE'"/></template></el-table-column>
        <el-table-column label="下限" width="110"><template #default="{row}"><el-input-number v-model="row.lowerSpec" :controls="false" :disabled="row.type==='ATTRIBUTE'" class="w-full"/></template></el-table-column>
        <el-table-column label="上限" width="110"><template #default="{row}"><el-input-number v-model="row.upperSpec" :controls="false" :disabled="row.type==='ATTRIBUTE'" class="w-full"/></template></el-table-column>
        <el-table-column label="样本数" width="100"><template #default="{row}"><el-input-number v-model="row.sampleSize" :min="1" :max="1000"/></template></el-table-column>
        <el-table-column label="允收数" width="100"><template #default="{row}"><el-input-number v-model="row.acceptanceNumber" :min="0" :max="Math.max(0,row.sampleSize-1)"/></template></el-table-column>
        <el-table-column label="必检" width="75"><template #default="{row}"><el-switch v-model="row.required"/></template></el-table-column>
        <el-table-column label="操作" width="75"><template #default="{ $index }"><el-button link type="danger" @click="removePlanCharacteristic($index)">删除</el-button></template></el-table-column>
      </el-table>
      <template #footer><el-button @click="planDialog=false">取消</el-button><el-button v-hasPermi="['mom:quality:plan:add']" type="primary" :loading="saving" @click="createPlan">保存草稿</el-button></template>
    </el-dialog>
    <el-row :gutter="12">
      <el-col :span="24">
        <el-card shadow="never" class="mb-3">
          <template #header><div class="font-bold">检验批创建与检验记录</div></template>
          <el-alert title="仅允许来源单据类型 WORK_ORDER_OPERATION；请选择已发布、在有效期内且物料与检验类型匹配的质量计划。返工复检应选择返工工单及其最后一道工序，并创建 FINAL 检验批。" type="info" :closable="false" class="mb-3" />
          <el-form :model="lotForm" label-width="120px">
            <el-row :gutter="12">
              <el-col :span="8"><el-form-item label="检验批号" required><el-input v-model="lotForm.lotNo" maxlength="64" /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="质量计划ID" required><el-select v-model="lotForm.qualityPlanId" class="w-full" placeholder="选择已发布计划"><el-option v-for="x in releasedQualityPlans" :key="x.id" :label="`${x.planCode} / ${x.planName} / ${x.revisionNo}`" :value="x.id"/></el-select></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="检验类型" required><el-select v-model="lotForm.inspectionType" class="w-full"><el-option label="过程检验" value="IN_PROCESS" /><el-option label="最终检验" value="FINAL" /><el-option label="来料检验" value="INCOMING" /></el-select></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="工单号" required><el-input v-model="lotForm.sourceDocumentNo" maxlength="64"><template #append><el-button @click="loadWorkOrderOperations">读取工单</el-button></template></el-input></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="对应工序" required><el-select v-model="lotForm.sourceDocumentLineId" class="w-full" placeholder="先读取工单"><el-option v-for="x in sourceOperations" :key="x.operationId" :label="`${x.operationNo} / ${x.operationName}`" :value="x.operationId" /></el-select></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="产品/物料编码" required><el-input v-model="lotForm.materialCode" maxlength="64" disabled /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="批次号"><el-input v-model="lotForm.batchNo" maxlength="64" /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="检验数量" required><el-input-number v-model="lotForm.inspectionQuantity" :min="0.000001" :precision="6" class="w-full" /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="检验仓库"><el-input v-model="lotForm.warehouseCode" maxlength="64" /></el-form-item></el-col>
              <el-col :span="24"><el-form-item label="备注"><el-input v-model="lotForm.remark" maxlength="500" /></el-form-item></el-col>
            </el-row>
            <el-button v-hasPermi="['mom:quality:lot:add']" type="primary" :loading="saving" @click="createLot">创建检验批</el-button>
          </el-form>
        </el-card>
      </el-col>
      <el-col :span="24">
        <el-card shadow="never" class="mb-3">
          <template #header><div class="flex items-center gap-2"><span class="font-bold">检验批查询</span><el-input v-model="lotLookup" placeholder="输入检验批号" clearable class="max-w-sm" @keyup.enter="loadLot" /><el-button v-hasPermi="['mom:quality:lot:query']" type="primary" @click="loadLot">查询</el-button></div></template>
          <template v-if="activeLot">
            <el-descriptions :column="4" border class="mb-3">
              <el-descriptions-item label="检验批号">{{activeLot.lotNo}}</el-descriptions-item><el-descriptions-item label="物料">{{activeLot.materialCode}}</el-descriptions-item>
              <el-descriptions-item label="批次">{{activeLot.batchNo||'-'}}</el-descriptions-item><el-descriptions-item label="状态"><el-tag>{{activeLot.lotStatus}}</el-tag></el-descriptions-item>
              <el-descriptions-item label="检验数量">{{activeLot.inspectionQuantity}}</el-descriptions-item><el-descriptions-item label="已检样本">{{activeLot.inspectedQuantity}}</el-descriptions-item>
              <el-descriptions-item label="合格数量">{{activeLot.passedQuantity}}</el-descriptions-item><el-descriptions-item label="不合格数量">{{activeLot.failedQuantity}}</el-descriptions-item>
            </el-descriptions>
            <el-form :model="resultForm" inline class="mb-2">
              <el-form-item label="特性编码" required><el-input v-model="resultForm.characteristicCode" maxlength="64" /></el-form-item>
              <el-form-item label="样本序号" required><el-input-number v-model="resultForm.sampleNo" :min="1" /></el-form-item>
              <el-form-item label="实测值"><el-input-number v-model="resultForm.measuredValue" :precision="6" /></el-form-item>
              <el-form-item label="属性判定"><el-select v-model="resultForm.attributeResult" clearable placeholder="属性型特性使用"><el-option label="PASS" value="PASS" /><el-option label="FAIL" value="FAIL" /></el-select></el-form-item>
              <el-form-item label="备注"><el-input v-model="resultForm.remark" maxlength="500" /></el-form-item>
              <el-form-item><el-button v-hasPermi="['mom:quality:result:add']" type="primary" :loading="saving" :disabled="!['OPEN','IN_PROGRESS'].includes(activeLot.lotStatus)" @click="submitResult">记录检验结果</el-button></el-form-item>
            </el-form>
            <el-table :data="activeLot.results??[]" border stripe>
              <el-table-column prop="characteristicCode" label="特性编码" width="130" /><el-table-column prop="characteristicName" label="检验特性" min-width="150" />
              <el-table-column prop="sampleNo" label="样本" width="80" /><el-table-column prop="measuredValue" label="实测值" width="110" />
              <el-table-column prop="attributeResult" label="属性判定" width="110" /><el-table-column prop="resultStatus" label="判定" width="100" />
              <el-table-column prop="inspectedAt" label="检验时间" min-width="170" /><el-table-column prop="remark" label="备注" min-width="140" />
            </el-table>
          </template>
          <el-empty v-else description="请查询或创建检验批" />
        </el-card>
      </el-col>
      <el-col :span="24">
        <el-card shadow="never">
          <template #header><div class="flex items-center gap-2"><span class="font-bold">不合格品 NCR</span><el-input v-model="ncrLookup" placeholder="输入NCR编号" clearable class="max-w-sm" @keyup.enter="loadNcr" /><el-button v-hasPermi="['mom:quality:ncr:query']" type="primary" @click="loadNcr">查询</el-button></div></template>
          <template v-if="activeNcr">
            <el-descriptions :column="4" border class="mb-3">
              <el-descriptions-item label="NCR编号">{{activeNcr.ncrNo}}</el-descriptions-item><el-descriptions-item label="检验批">{{activeNcr.lotNo}}</el-descriptions-item>
              <el-descriptions-item label="缺陷代码">{{activeNcr.defectCode}}</el-descriptions-item><el-descriptions-item label="严重度">{{activeNcr.severity}}</el-descriptions-item>
              <el-descriptions-item label="缺陷数量">{{activeNcr.defectQuantity}}</el-descriptions-item><el-descriptions-item label="处置">{{activeNcr.disposition}}</el-descriptions-item>
              <el-descriptions-item label="状态">{{activeNcr.status}}</el-descriptions-item><el-descriptions-item label="返工工单">{{activeNcr.reworkWorkOrderNo||'-'}}</el-descriptions-item>
            </el-descriptions>
            <el-form :model="dispositionForm" inline>
              <el-form-item label="处置方式"><el-select v-model="dispositionForm.disposition"><el-option label="返工" value="REWORK" /><el-option label="让步接收" value="USE_AS_IS" /><el-option label="报废/拒收" value="REJECT" /><el-option label="退供应商" value="RETURN_TO_SUPPLIER" /></el-select></el-form-item>
              <el-form-item label="处置原因"><el-input v-model="dispositionForm.reason" maxlength="500" /></el-form-item>
              <el-form-item><el-button v-hasPermi="['mom:quality:ncr:disposition']" type="primary" :disabled="activeNcr.status!=='OPEN'" :loading="saving" @click="setDisposition">提交处置</el-button>
                <el-button v-hasPermi="['mom:quality:ncr:close']" type="success" :disabled="activeNcr.status!=='DISPOSITIONED'" :loading="saving" @click="closeNcr">关闭NCR</el-button></el-form-item>
            </el-form>
            <el-alert v-if="activeNcr.reworkWorkOrderNo" title="已按REWORK处置创建返工工单；请在生产执行模块完成返工报工，并按质量流程复检后关闭NCR。" type="warning" :closable="false" />
          </template>
          <el-empty v-else description="输入NCR编号查询不合格记录" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { closeMomNonconformance, createMomInspectionLot, createMomQualityPlanDraft, findMomInspectionLot, findMomNonconformance, findMomWorkOrder, getMomWorkOrderProgress, listMomQualityPlans, recordMomInspectionResult, releaseMomQualityPlan, setMomNonconformanceDisposition } from '@/api/mom/master';
const saving=ref(false),lotLookup=ref(''),ncrLookup=ref('');
const sourceOperations=ref<Record<string,any>[]>([]);
const qualityPlans=ref<Record<string,any>[]>([]),planDialog=ref(false);
const releasedQualityPlans=computed(()=>qualityPlans.value.filter(x=>x.planStatus==='RELEASED'&&x.materialCode===lotForm.materialCode&&x.inspectionType===lotForm.inspectionType));
const planForm=reactive({planCode:'',planName:'',materialCode:'',inspectionType:'FINAL',revisionNo:1,effectiveFrom:new Date().toISOString().slice(0,10),effectiveTo:'',samplingMethod:'FIXED_SAMPLE',remark:'',characteristics:[{code:'',name:'',type:'VARIABLE',unitCode:'',lowerSpec:null as number|null,upperSpec:null as number|null,sampleSize:1,acceptanceNumber:0,sequenceNo:10,inspectionMethod:'',required:true,remark:''}]});

const activeLot=ref<Record<string,any>|null>(null),activeNcr=ref<Record<string,any>|null>(null);
const lotForm=reactive({lotNo:'',qualityPlanId:0,inspectionType:'IN_PROCESS',sourceDocumentType:'WORK_ORDER_OPERATION',sourceDocumentNo:'',sourceDocumentLineId:0,materialCode:'',warehouseCode:'',batchNo:'',inspectionQuantity:1,remark:''});
const resultForm=reactive({characteristicCode:'',sampleNo:1,measuredValue:undefined as number|undefined,attributeResult:'',remark:''});
const dispositionForm=reactive({disposition:'REWORK',reason:''});
async function loadQualityPlans(){const r=await listMomQualityPlans({limit:200});qualityPlans.value=r.data??[];}
function addPlanCharacteristic(){planForm.characteristics.push({code:'',name:'',type:'VARIABLE',unitCode:'',lowerSpec:null,upperSpec:null,sampleSize:1,acceptanceNumber:0,sequenceNo:(planForm.characteristics.length+1)*10,inspectionMethod:'',required:true,remark:''});}
function removePlanCharacteristic(index:number){planForm.characteristics.splice(index,1);}
async function createPlan(){if(!planForm.planCode.trim()||!planForm.planName.trim()||!planForm.materialCode.trim()||!planForm.effectiveFrom||!planForm.characteristics.length){ElMessage.warning('请填写计划基础信息和至少一项检验特性');return;}if(planForm.characteristics.some(x=>!x.code.trim()||!x.name.trim()||x.sampleSize<1||x.acceptanceNumber>=x.sampleSize||(x.type==='VARIABLE'&&(!x.unitCode.trim()||(x.lowerSpec===null&&x.upperSpec===null))))){ElMessage.warning('请检查特性编码、名称、抽样数、允收数和变量型规格');return;}saving.value=true;try{await createMomQualityPlanDraft({...planForm,effectiveTo:planForm.effectiveTo||null,characteristics:planForm.characteristics});ElMessage.success('质量计划草稿已保存');planDialog.value=false;await loadQualityPlans();}finally{saving.value=false;}}
async function releasePlan(row:Record<string,any>){await ElMessageBox.confirm('发布后将作为检验批创建时的受控质量标准，确认发布？','发布质量计划',{type:'warning'});saving.value=true;try{await releaseMomQualityPlan(row.id);ElMessage.success('质量计划已发布');await loadQualityPlans();}finally{saving.value=false;}}
async function loadWorkOrderOperations(){if(!lotForm.sourceDocumentNo.trim()){ElMessage.warning('请先填写工单号');return;}saving.value=true;try{const [w,p]=await Promise.all([findMomWorkOrder(lotForm.sourceDocumentNo.trim()),getMomWorkOrderProgress(lotForm.sourceDocumentNo.trim())]);lotForm.materialCode=w.data.productMaterialCode;sourceOperations.value=p.data?.operations??[];lotForm.sourceDocumentLineId=sourceOperations.value[0]?.operationId??0;if(!lotForm.sourceDocumentLineId)ElMessage.warning('工单未返回可用工序标识，请确认后端版本已更新');}finally{saving.value=false;}}
async function createLot(){if(!lotForm.lotNo.trim()||!lotForm.qualityPlanId||!lotForm.sourceDocumentNo.trim()||!lotForm.sourceDocumentLineId||!lotForm.materialCode.trim()||lotForm.inspectionQuantity<=0){ElMessage.warning('请填写检验批、质量计划、工单来源、物料和检验数量');return;}saving.value=true;try{const r=await createMomInspectionLot({...lotForm});activeLot.value=r.data;lotLookup.value=lotForm.lotNo;ElMessage.success('检验批创建成功');}finally{saving.value=false;}}
async function loadLot(){if(!lotLookup.value.trim())return;saving.value=true;try{const r=await findMomInspectionLot(lotLookup.value.trim());activeLot.value=r.data;}finally{saving.value=false;}}
async function submitResult(){if(!activeLot.value||!resultForm.characteristicCode.trim()||(!resultForm.attributeResult&&resultForm.measuredValue===undefined)||(resultForm.attributeResult&&resultForm.measuredValue!==undefined)){ElMessage.warning('变量型特性填写实测值；属性型特性只填写PASS/FAIL判定');return;}saving.value=true;try{const r=await recordMomInspectionResult(activeLot.value.lotNo,{...resultForm,measuredValue:resultForm.attributeResult?null:resultForm.measuredValue,attributeResult:resultForm.attributeResult||null,inspectedAt:localDateTime()});activeLot.value=r.data;ElMessage.success('检验结果已记录');if(r.data.nonconformanceNo){ncrLookup.value=r.data.nonconformanceNo;await loadNcr();}}finally{saving.value=false;}}
async function loadNcr(){if(!ncrLookup.value.trim())return;saving.value=true;try{const r=await findMomNonconformance(ncrLookup.value.trim());activeNcr.value=r.data;}finally{saving.value=false;}}
async function setDisposition(){if(!activeNcr.value||!dispositionForm.reason.trim()){ElMessage.warning('请填写不合格处置原因');return;}saving.value=true;try{const r=await setMomNonconformanceDisposition(activeNcr.value.ncrNo,dispositionForm);activeNcr.value=r.data;ElMessage.success('NCR处置已提交');}finally{saving.value=false;}}
async function closeNcr(){if(!activeNcr.value)return;await ElMessageBox.confirm('确认关闭已完成处置的NCR？','关闭NCR',{type:'warning'});saving.value=true;try{const r=await closeMomNonconformance(activeNcr.value.ncrNo);activeNcr.value=r.data;ElMessage.success('NCR已关闭');}finally{saving.value=false;}}
onMounted(()=>{void loadQualityPlans();});
function localDateTime(){const d=new Date();const z=(n:number)=>String(n).padStart(2,'0');return `${d.getFullYear()}-${z(d.getMonth()+1)}-${z(d.getDate())}T${z(d.getHours())}:${z(d.getMinutes())}:${z(d.getSeconds())}`;}
</script>