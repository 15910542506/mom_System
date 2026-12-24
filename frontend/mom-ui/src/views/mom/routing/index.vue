<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3"><el-form :inline="true" :model="query" @submit.prevent="search">
      <el-form-item label="产品物料编码"><el-input v-model="query.parentMaterialCode" clearable /></el-form-item>
      <el-form-item label="生产日期"><el-date-picker v-model="query.productionDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
      <el-form-item><el-button type="primary" @click="search">查询有效工艺</el-button><el-button @click="reset">重置</el-button></el-form-item>
    </el-form></el-card>
    <el-card shadow="never">
      <template #header><div class="flex items-center justify-between"><span class="font-bold">工艺路线版本</span><el-button v-hasPermi="['mom:routing:add']" type="primary" @click="openCreate">新建工艺路线</el-button></div></template>
      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="routingCode" label="工艺路线编码" min-width="150" /><el-table-column prop="parentMaterialCode" label="产品物料" min-width="130" />
        <el-table-column prop="revisionNo" label="版本" width="80" /><el-table-column prop="status" label="状态" width="100" />
        <el-table-column prop="effectiveFrom" label="生效开始" width="120" /><el-table-column prop="effectiveTo" label="生效结束" width="120" />
        <el-table-column label="工序数" width="90"><template #default="{row}">{{row.operations?.length??0}}</template></el-table-column>
        <el-table-column label="操作" width="110"><template #default="{row}"><el-button v-if="row.status==='DRAFT'" v-hasPermi="['mom:routing:release']" link type="primary" @click="release(row)">发布</el-button></template></el-table-column>
        <template #empty><el-empty description="当前物料和日期没有已发布工艺路线" /></template>
      </el-table>
      <el-table v-if="selectedOperations.length" :data="selectedOperations" border class="mt-3">
        <el-table-column prop="operationNo" label="工序号" width="90" /><el-table-column prop="operationCode" label="工序编码" width="140" />
        <el-table-column prop="operationName" label="工序名称" min-width="160" /><el-table-column prop="workCenterCode" label="工作中心" min-width="140" />
        <el-table-column prop="standardSetupMinutes" label="准备分钟" width="110" /><el-table-column prop="standardRunMinutes" label="单位工时(分)" width="120" />
        <el-table-column label="外协" width="80"><template #default="{row}">{{row.outsource?'是':'否'}}</template></el-table-column>
      </el-table>
    </el-card>
    <el-dialog v-model="visible" title="新建工艺路线草稿" width="1050px" top="5vh" append-to-body>
      <el-alert title="工序号决定工艺顺序；发布前不会用于生产订单。每条路线至少包含一道工序。" type="info" :closable="false" class="mb-3" />
      <el-form :model="form" label-width="110px"><el-row :gutter="12">
        <el-col :span="8"><el-form-item label="路线编码" required><el-input v-model="form.routingCode" /></el-form-item></el-col>
        <el-col :span="8"><el-form-item label="产品物料" required><el-input v-model="form.parentMaterialCode" /></el-form-item></el-col>
        <el-col :span="8"><el-form-item label="版本号"><el-input-number v-model="form.revisionNo" :min="1" /></el-form-item></el-col>
        <el-col :span="12"><el-form-item label="生效开始" required><el-date-picker v-model="form.effectiveFrom" type="date" value-format="YYYY-MM-DD" class="w-full" /></el-form-item></el-col>
        <el-col :span="12"><el-form-item label="生效结束"><el-date-picker v-model="form.effectiveTo" type="date" value-format="YYYY-MM-DD" clearable class="w-full" /></el-form-item></el-col>
      </el-row></el-form>
      <div class="flex justify-between mb-2"><span class="font-bold">工序明细</span><el-button @click="addOperation">增加工序</el-button></div>
      <el-table :data="form.operations" border>
        <el-table-column label="顺序" width="75"><template #default="{ $index }">{{($index+1)*10}}</template></el-table-column>
        <el-table-column label="工序编码" min-width="120"><template #default="{row}"><el-input v-model="row.operationCode" /></template></el-table-column>
        <el-table-column label="工序名称" min-width="140"><template #default="{row}"><el-input v-model="row.operationName" /></template></el-table-column>
        <el-table-column label="工作中心" min-width="120"><template #default="{row}"><el-input v-model="row.workCenterCode" /></template></el-table-column>
        <el-table-column label="准备分钟" width="130"><template #default="{row}"><el-input-number v-model="row.standardSetupMinutes" :min="0" :precision="3" /></template></el-table-column>
        <el-table-column label="单位工时(分)" width="140"><template #default="{row}"><el-input-number v-model="row.standardRunMinutes" :min="0" :precision="3" /></template></el-table-column>
        <el-table-column label="外协" width="80"><template #default="{row}"><el-checkbox v-model="row.outsource" /></template></el-table-column>
        <el-table-column label="操作" width="80"><template #default="{ $index }"><el-button link type="danger" @click="form.operations.splice($index,1)">删除</el-button></template></el-table-column>
      </el-table>
      <template #footer><el-button @click="visible=false">取消</el-button><el-button v-hasPermi="['mom:routing:add']" type="primary" :loading="saving" @click="submit">保存草稿</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { reactive, ref } from 'vue';
import { createMomRoutingDraft, listMomEffectiveRoutings, releaseMomRouting } from '@/api/mom/master';
const loading=ref(false),saving=ref(false),visible=ref(false);
const rows=ref<Record<string,any>[]>([]),selectedOperations=ref<Record<string,any>[]>([]);
const query=reactive({parentMaterialCode:'',productionDate:new Date().toISOString().slice(0,10)});
const form=reactive({routingCode:'',parentMaterialCode:'',revisionNo:1,effectiveFrom:new Date().toISOString().slice(0,10),effectiveTo:'',operations:[newOperation()]});
function newOperation(){return {operationCode:'',operationName:'',workCenterCode:'',standardSetupMinutes:0,standardRunMinutes:0,outsource:false};}
function addOperation(){form.operations.push(newOperation());}
async function search(){if(!query.parentMaterialCode.trim()){ElMessage.warning('请输入产品物料编码');return;}loading.value=true;try{const r=await listMomEffectiveRoutings({parentMaterialCode:query.parentMaterialCode.trim(),productionDate:query.productionDate});rows.value=r.data??[];selectedOperations.value=rows.value[0]?.operations??[];}finally{loading.value=false;}}
function reset(){query.parentMaterialCode='';rows.value=[];selectedOperations.value=[];query.productionDate=new Date().toISOString().slice(0,10);}
function openCreate(){Object.assign(form,{routingCode:'',parentMaterialCode:query.parentMaterialCode,revisionNo:1,effectiveFrom:query.productionDate,effectiveTo:'',operations:[newOperation()]});visible.value=true;}
async function submit(){if(!form.routingCode.trim()||!form.parentMaterialCode.trim()||!form.effectiveFrom||!form.operations.length){ElMessage.warning('请填写路线编码、产品物料、生效日期和至少一道工序');return;}if(form.operations.some(x=>!x.operationCode.trim()||!x.operationName.trim())){ElMessage.warning('工序编码和名称不能为空');return;}if(form.effectiveTo&&form.effectiveTo<form.effectiveFrom){ElMessage.warning('生效结束日期不能早于开始日期');return;}saving.value=true;try{const r=await createMomRoutingDraft({...form,effectiveTo:form.effectiveTo||null,operations:form.operations.map((x,i)=>({operationNo:(i+1)*10,...x}))});ElMessage.success('工艺路线草稿已保存');visible.value=false;query.parentMaterialCode=form.parentMaterialCode;if(r.data)rows.value.unshift(r.data);}finally{saving.value=false;}}
async function release(row:Record<string,any>){await ElMessageBox.confirm('发布后该工艺路线将在有效期内用于生产订单，确认发布？','发布工艺路线',{type:'warning'});await releaseMomRouting(row.routingId);ElMessage.success('工艺路线已发布');await search();}
</script>