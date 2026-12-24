<script setup lang="ts">
import MomMasterPage from '@/views/mom/shared/MomMasterPage.vue';
const config = {
  title: '物料档案', codeKey: 'materialCode', addPermission: 'mom:material:add', editPermission: 'mom:material:edit',
  columns: [{ key: 'materialCode', label: '物料编码' }, { key: 'materialName', label: '物料名称' }, { key: 'materialType', label: '物料类型' }, { key: 'baseUnit', label: '基本单位' }, { key: 'materialStatus', label: '状态' }, { key: 'specification', label: '规格型号' }],
  fields: [{ key: 'materialCode', label: '物料编码', required: true }, { key: 'materialName', label: '物料名称', required: true }, { key: 'materialType', label: '物料类型', required: true }, { key: 'baseUnit', label: '基本单位', required: true }, { key: 'specification', label: '规格型号' }]
};
</script>
<template><MomMasterPage :config="config" /></template>
