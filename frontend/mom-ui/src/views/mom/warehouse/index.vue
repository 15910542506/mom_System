<script setup lang="ts">
import MomMasterPage from '@/views/mom/shared/MomMasterPage.vue';
const config = {
  title: '仓库档案', codeKey: 'warehouseCode', addPermission: 'mom:warehouse:add', editPermission: 'mom:warehouse:edit',
  columns: [{ key: 'warehouseCode', label: '仓库编码' }, { key: 'warehouseName', label: '仓库名称' }, { key: 'warehouseStatus', label: '状态' }, { key: 'organizationId', label: '组织ID' }],
  fields: [{ key: 'warehouseCode', label: '仓库编码', required: true }, { key: 'warehouseName', label: '仓库名称', required: true }, { key: 'organizationId', label: '组织ID', kind: 'number', required: true }]
};
</script>
<template><MomMasterPage :config="config" /></template>
