<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3">
      <el-form :inline="true" :model="query" @submit.prevent="search">
        <el-form-item label="成品物料编码"><el-input v-model="query.parentMaterialCode" clearable placeholder="输入成品物料编码" /></el-form-item>
        <el-form-item label="生产日期"><el-date-picker v-model="query.productionDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item><el-button type="primary" @click="search">查询有效BOM</el-button><el-button @click="reset">重置</el-button></el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="never">
      <template #header><div class="flex items-center justify-between"><span class="font-bold">BOM版本管理</span><el-button v-hasPermi="['mom:bom:add']" type="primary" @click="openCreate">新建BOM版本</el-button></div></template>
      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="bomCode" label="BOM编码" min-width="150" />
        <el-table-column prop="parentMaterialCode" label="成品物料" min-width="140" />
        <el-table-column prop="revisionNo" label="版本" width="80" />
        <el-table-column prop="status" label="状态" width="100" />
        <el-table-column prop="effectiveFrom" label="生效开始" width="120" />
        <el-table-column prop="effectiveTo" label="生效结束" width="120" />
        <el-table-column prop="lineCount" label="组件行数" width="90" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }"><el-button v-if="row.status === 'DRAFT'" v-hasPermi="['mom:bom:release']" link type="primary" @click="release(row)">发布</el-button></template>
        </el-table-column>
        <template #empty><el-empty description="当前物料和日期没有已发布BOM" /></template>
      </el-table>
    </el-card>
    <el-dialog v-model="visible" title="新建BOM草稿" width="1080px" top="5vh" append-to-body>
      <el-alert title="BOM草稿发布前不会参与MRP。发布后按有效期用于物料需求计算；组件必须已建立物料档案。" type="info" :closable="false" class="mb-3" />
      <el-form :model="form" label-width="112px">
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="BOM编码" required><el-input v-model="form.bomCode" maxlength="64" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="成品物料" required><el-input v-model="form.parentMaterialCode" maxlength="64" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="版本号" required><el-input-number v-model="form.revisionNo" :min="1" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="生效开始" required><el-date-picker v-model="form.effectiveFrom" type="date" value-format="YYYY-MM-DD" class="w-full" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="生效结束"><el-date-picker v-model="form.effectiveTo" type="date" value-format="YYYY-MM-DD" clearable class="w-full" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="变更原因"><el-input v-model="form.changeReason" maxlength="500" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <div class="flex items-center justify-between mb-2"><span class="font-bold">BOM组件明细</span><el-button @click="addLine">增加组件行</el-button></div>
      <el-table :data="form.lines" border>
        <el-table-column label="行号" width="70"><template #default="{ $index }">{{ $index + 1 }}</template></el-table-column>
        <el-table-column label="组件物料编码" min-width="150"><template #default="{ row }"><el-input v-model="row.componentMaterialCode" /></template></el-table-column>
        <el-table-column label="单位" width="90"><template #default="{ row }"><el-input v-model="row.unitCode" /></template></el-table-column>
        <el-table-column label="单位用量" width="140"><template #default="{ row }"><el-input-number v-model="row.requiredQuantity" :min="0.000001" :precision="6" /></template></el-table-column>
        <el-table-column label="损耗率" width="130"><template #default="{ row }"><el-input-number v-model="row.scrapRate" :min="0" :max="0.999999" :precision="6" /></template></el-table-column>
        <el-table-column label="发料方式" width="140"><template #default="{ row }"><el-select v-model="row.issuePolicy"><el-option label="工单领料" value="PICK" /><el-option label="倒冲" value="BACKFLUSH" /></el-select></template></el-table-column>
        <el-table-column label="操作" width="80"><template #default="{ $index }"><el-button link type="danger" @click="removeLine($index)">删除</el-button></template></el-table-column>
      </el-table>
      <template #footer><el-button @click="visible = false">取消</el-button><el-button v-hasPermi="['mom:bom:add']" type="primary" :loading="saving" @click="submit">保存草稿</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { createMomBomDraft, listMomEffectiveBoms, releaseMomBom } from '@/api/mom/master';
const loading=ref(false), saving=ref(false), visible=ref(false);
const rows=ref<Record<string,any>[]>([]);
const query=reactive({parentMaterialCode:'',productionDate:new Date().toISOString().slice(0,10)});
const form=reactive({bomCode:'',parentMaterialCode:'',revisionNo:1,effectiveFrom:new Date().toISOString().slice(0,10),effectiveTo:'',changeReason:'',lines:[newLine()]});
function newLine(){return {componentMaterialCode:'',requiredQuantity:1,unitCode:'件',scrapRate:0,issuePolicy:'PICK'};}
function addLine(){form.lines.push(newLine());}
function removeLine(i:number){form.lines.splice(i,1);}
async function search(){
 if(!query.parentMaterialCode.trim()){ElMessage.warning('请输入成品物料编码');return;}
 loading.value=true;try{const r=await listMomEffectiveBoms({parentMaterialCode:query.parentMaterialCode.trim(),productionDate:query.productionDate});rows.value=r.data??[];}finally{loading.value=false;}
}
function reset(){query.parentMaterialCode='';query.productionDate=new Date().toISOString().slice(0,10);rows.value=[];}
function openCreate(){Object.assign(form,{bomCode:'',parentMaterialCode:query.parentMaterialCode,revisionNo:1,effectiveFrom:query.productionDate,effectiveTo:'',changeReason:'',lines:[newLine()]});visible.value=true;}
async function submit(){
 if(!form.bomCode.trim()||!form.parentMaterialCode.trim()||!form.effectiveFrom||!form.lines.length){ElMessage.warning('请填写BOM编码、成品物料、生效日期和至少一条组件');return;}
 if(form.lines.some(x=>!x.componentMaterialCode.trim()||!x.unitCode.trim()||x.requiredQuantity<=0)){ElMessage.warning('组件物料、单位和正数用量不能为空');return;}
 if(form.effectiveTo&&form.effectiveTo<form.effectiveFrom){ElMessage.warning('生效结束日期不能早于开始日期');return;}
 saving.value=true;try{const r=await createMomBomDraft({...form,lines:form.lines.map((x,i)=>({lineNo:i+1,...x}))});ElMessage.success('BOM草稿已保存');visible.value=false;if(query.parentMaterialCode===form.parentMaterialCode)await search();else query.parentMaterialCode=form.parentMaterialCode;}finally{saving.value=false;}
}
async function release(row:Record<string,any>){await ElMessageBox.confirm('发布后该版本将在有效期内参与MRP计算，确认发布？','发布BOM',{type:'warning'});await releaseMomBom(row.bomId);ElMessage.success('BOM版本已发布');await search();}
onMounted(()=>{if(query.parentMaterialCode)void search();});
</script>