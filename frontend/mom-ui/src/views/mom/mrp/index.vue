<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3">
      <template #header><span class="font-bold">MRP物料需求计算</span></template>
      <el-alert title="根据指定成品、生产数量和日期，使用该日期有效的已发布BOM，并结合当前可用库存计算缺料与采购建议。计算结果为计划建议，不会自动创建采购订单或扣减库存。" type="info" :closable="false" show-icon class="mb-3" />
      <el-form :model="form" label-width="130px">
        <el-row :gutter="16">
          <el-col :span="8"><el-form-item label="成品物料编码" required><el-input v-model="form.parentMaterialCode" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="计划生产数量" required><el-input-number v-model="form.productionQuantity" :min="0.000001" :precision="6" class="w-full" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="计划生产日期" required><el-date-picker v-model="form.productionDate" type="date" value-format="YYYY-MM-DD" class="w-full" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="计算精度"><el-input-number v-model="form.scale" :min="0" :max="6" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <div class="text-right"><el-button v-hasPermi="['mom:mrp:calculate']" type="primary" :loading="loading" @click="calculate">计算物料需求</el-button></div>
    </el-card>
    <template v-if="result">
      <el-row :gutter="12" class="mb-3">
        <el-col :span="6"><el-card shadow="never"><div class="text-gray-500">BOM组件种类</div><div class="text-2xl font-bold">{{result.requirements?.length??0}}</div></el-card></el-col>
        <el-col :span="6"><el-card shadow="never"><div class="text-gray-500">缺料项数</div><div class="text-2xl font-bold text-danger">{{result.shortages?.length??0}}</div></el-card></el-col>
        <el-col :span="6"><el-card shadow="never"><div class="text-gray-500">替代料匹配</div><div class="text-2xl font-bold">{{result.substitutions?.length??0}}</div></el-card></el-col>
        <el-col :span="6"><el-card shadow="never"><div class="text-gray-500">采购建议行数</div><div class="text-2xl font-bold">{{result.purchaseSuggestions?.length??0}}</div></el-card></el-col>
      </el-row>
      <el-card shadow="never" class="mb-3"><template #header><span class="font-bold">物料毛需求</span></template>
        <el-table :data="result.requirements??[]" border><el-table-column prop="materialCode" label="物料编码" /><el-table-column prop="unit" label="单位" width="90" /><el-table-column prop="perUnit" label="单位用量" width="130" /><el-table-column prop="requiredQuantity" label="需求数量" width="140" /></el-table>
      </el-card>
      <el-card shadow="never" class="mb-3"><template #header><span class="font-bold">库存缺料分析</span></template>
        <el-table :data="result.shortages??[]" border><el-table-column prop="materialCode" label="物料编码" /><el-table-column prop="unit" label="单位" width="90" /><el-table-column prop="requiredQuantity" label="需求数量" width="130" /><el-table-column prop="availableQuantity" label="可用库存" width="130" /><el-table-column prop="shortageQuantity" label="缺口数量" width="130" /></el-table>
      </el-card>
      <el-card shadow="never" class="mb-3"><template #header><span class="font-bold">替代料建议</span></template>
        <el-table :data="result.substitutions??[]" border><el-table-column prop="sourceMaterialCode" label="原物料编码" /><el-table-column prop="plannedMaterialCode" label="计划替代物料" /><el-table-column prop="plannedQuantityPerParent" label="单位成品替代量" /></el-table>
      </el-card>
      <el-card shadow="never"><template #header><span class="font-bold">采购建议</span></template>
        <el-table :data="result.purchaseSuggestions??[]" border><el-table-column prop="materialCode" label="物料编码" /><el-table-column prop="unit" label="单位" width="90" /><el-table-column prop="suggestedQuantity" label="建议采购数量" width="150" /><el-table-column prop="requiredDate" label="需求日期" width="130" /></el-table>
      </el-card>
    </template>
  </div>
</template>
<script setup lang="ts">
import { reactive, ref } from 'vue';
import { calculateMomMrp } from '@/api/mom/master';
const loading=ref(false),result=ref<Record<string,any>|null>(null);
const form=reactive({parentMaterialCode:'',productionQuantity:1,productionDate:new Date().toISOString().slice(0,10),scale:3});
async function calculate(){if(!form.parentMaterialCode.trim()||form.productionQuantity<=0||!form.productionDate){ElMessage.warning('请填写成品物料、正数生产数量和计划日期');return;}loading.value=true;try{const r=await calculateMomMrp({...form,parentMaterialCode:form.parentMaterialCode.trim()});result.value=r.data??null;ElMessage.success('MRP计算完成');}finally{loading.value=false;}}
</script>