<template>
  <div class="p-2 app-container">
    <el-card shadow="never" class="mb-3">
      <el-form :inline="true" :model="query" @submit.prevent="load">
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" clearable placeholder="编码或名称" @keyup.enter="load" />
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
          <span class="font-bold">{{ config.title }}</span>
          <el-button v-hasPermi="[config.addPermission]" type="primary" plain icon="Plus" @click="openCreate">新增</el-button>
        </div>
      </template>
      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column v-for="column in config.columns" :key="column.key" :label="column.label" :prop="column.key" min-width="120" show-overflow-tooltip />
        <el-table-column label="操作" fixed="right" width="110">
          <template #default="{ row }">
            <el-button v-hasPermi="[config.editPermission]" link type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无数据" /></template>
      </el-table>
      <pagination v-show="total > 0" v-model:page="query.pageNum" v-model:limit="query.pageSize" :total="total" @pagination="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑' + config.title : '新增' + config.title" width="620px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="112px">
        <el-form-item v-for="field in config.fields" :key="field.key" :label="field.label" :prop="field.key">
          <el-input v-if="field.kind !== 'number'" v-model="form[field.key]" :disabled="editing && field.key === config.codeKey" :maxlength="field.maxlength || 200" />
          <el-input-number v-else v-model="form[field.key]" :min="0" :precision="0" class="w-full" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import type { FormInstance, FormRules } from 'element-plus';
import {
  createMomCustomer, createMomMaterial, createMomSupplier, createMomWarehouse,
  listMomCustomers, listMomMaterials, listMomSuppliers, listMomWarehouses,
  updateMomCustomer, updateMomMaterial, updateMomSupplier, updateMomWarehouse
} from '@/api/mom/master';

type Field = { key: string; label: string; required?: boolean; kind?: 'text' | 'number'; maxlength?: number };
type Config = {
  title: string; codeKey: string; addPermission: string; editPermission: string;
  fields: Field[]; columns: { key: string; label: string }[];
  list?: (params: any) => Promise<any>; create?: (data: any) => Promise<any>; update?: (code: string, data: any) => Promise<any>;
};
type ResolvedConfig = Config & { list: NonNullable<Config['list']>; create: NonNullable<Config['create']>; update: NonNullable<Config['update']> };
const props = defineProps<{ config: Config }>();
const loading = ref(false);
const saving = ref(false);
const rows = ref<Record<string, any>[]>([]);
const total = ref(0);
const query = reactive({ keyword: '', pageNum: 1, pageSize: 10 });
const dialogVisible = ref(false);
const editing = ref(false);
const formRef = ref<FormInstance>();
const form = reactive<Record<string, any>>({});
const rules = reactive<FormRules>({});

const apiByKey: Record<string, Config['list']> = {
  materials: listMomMaterials, warehouses: listMomWarehouses, suppliers: listMomSuppliers, customers: listMomCustomers
};
const createByKey: Record<string, Config['create']> = {
  materials: createMomMaterial, warehouses: createMomWarehouse, suppliers: createMomSupplier, customers: createMomCustomer
};
const updateByKey: Record<string, Config['update']> = {
  materials: updateMomMaterial, warehouses: updateMomWarehouse, suppliers: updateMomSupplier, customers: updateMomCustomer
};
const key = props.config.codeKey.replace('Code', '').toLowerCase() + 's';
const list = apiByKey[key];
const create = createByKey[key];
const update = updateByKey[key];
if (!list || !create || !update) throw new Error(`Unsupported MOM master resource: ${key}`);
const config: ResolvedConfig = { ...props.config, list, create, update };
config.fields.forEach(field => {
  if (field.required) rules[field.key] = [{ required: true, message: `请输入${field.label}`, trigger: 'blur' }];
});

async function load() {
  loading.value = true;
  try {
    const response = await config.list(query);
    rows.value = response.data?.rows ?? [];
    total.value = response.data?.total ?? 0;
  } finally {
    loading.value = false;
  }
}
function search() { query.pageNum = 1; void load(); }
function reset() { query.keyword = ''; query.pageNum = 1; query.pageSize = 10; void load(); }
function openCreate() {
  editing.value = false;
  Object.keys(form).forEach(key => delete form[key]);
  config.fields.forEach(field => { form[field.key] = field.kind === 'number' ? undefined : ''; });
  dialogVisible.value = true;
}
function openEdit(row: Record<string, any>) {
  editing.value = true;
  Object.keys(form).forEach(key => delete form[key]);
  config.fields.forEach(field => { form[field.key] = row[field.key] ?? (field.kind === 'number' ? undefined : ''); });
  dialogVisible.value = true;
}
async function save() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  saving.value = true;
  try {
    const payload = { ...form };
    const code = String(payload[config.codeKey] ?? '');
    delete payload[config.codeKey];
    if (editing.value) await config.update(code, payload);
    else await config.create(form);
    ElMessage.success('保存成功');
    dialogVisible.value = false;
    await load();
  } finally {
    saving.value = false;
  }
}
void load();
</script>
