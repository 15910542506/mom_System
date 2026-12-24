<template>
  <div class="p-2 app-container">
    <el-card shadow="never">
      <template #header><span class="font-bold">生产过程追溯</span></template>
      <el-alert title="追溯事件为追加式记录，展示工序派工、生产报工等关键操作；查询范围由当前登录租户隔离。" type="info" :closable="false" class="mb-3"/>
      <el-form inline @submit.prevent="loadTrace">
        <el-form-item label="车间工单号" required><el-input v-model="workOrderNo" maxlength="64" clearable placeholder="输入工单号" @keyup.enter="loadTrace"/></el-form-item>
        <el-form-item><el-button v-hasPermi="['mom:production-trace:query']" type="primary" :loading="loading" @click="loadTrace">查询追溯</el-button></el-form-item>
      </el-form>
      <el-descriptions v-if="events.length" :column="3" border class="mb-3">
        <el-descriptions-item label="工单号">{{workOrderNo}}</el-descriptions-item>
        <el-descriptions-item label="事件数量">{{events.length}}</el-descriptions-item>
        <el-descriptions-item label="最近事件">{{events[0]?.eventAt||'-'}}</el-descriptions-item>
      </el-descriptions>
      <el-timeline v-if="events.length">
        <el-timeline-item v-for="item in events" :key="item.eventNo" :timestamp="item.eventAt" placement="top" :type="item.eventType==='WORK_REPORTED'?'success':'primary'">
          <el-card shadow="hover">
            <div class="flex items-center justify-between gap-2 mb-2"><span class="font-bold">{{eventLabel(item.eventType)}}</span><el-tag>{{item.eventNo}}</el-tag></div>
            <el-descriptions :column="3" size="small">
              <el-descriptions-item label="工序">{{item.operationNo}}</el-descriptions-item>
              <el-descriptions-item label="报工单号">{{item.reportNo||'-'}}</el-descriptions-item>
              <el-descriptions-item label="操作人ID">{{item.actorUserId}}</el-descriptions-item>
              <el-descriptions-item label="事件说明" :span="3">{{item.eventSummary||'-'}}</el-descriptions-item>
            </el-descriptions>
          </el-card>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else-if="queried" description="该工单暂无追溯事件"/>
      <el-empty v-else description="输入工单号查询生产追溯"/>
    </el-card>
  </div>
</template>
<script setup lang="ts">
import { ref } from 'vue';
import { listMomProductionTrace } from '@/api/mom/master';
const workOrderNo=ref(''),events=ref<Record<string,any>[]>([]),loading=ref(false),queried=ref(false);
function eventLabel(type:string){return type==='OPERATION_DISPATCHED'?'工序派工':type==='WORK_REPORTED'?'生产报工':type;}
async function loadTrace(){if(!workOrderNo.value.trim()){ElMessage.warning('请输入车间工单号');return;}loading.value=true;try{const r=await listMomProductionTrace(workOrderNo.value.trim(),200);events.value=r.data??[];queried.value=true;}finally{loading.value=false;}}
</script>