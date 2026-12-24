<script setup lang="ts">
import MomMasterPage from '@/views/mom/shared/MomMasterPage.vue';
const config = {
  title: '客户档案', codeKey: 'customerCode', addPermission: 'mom:customer:add', editPermission: 'mom:customer:edit',
  columns: [{ key: 'customerCode', label: '客户编码' }, { key: 'customerName', label: '客户名称' }, { key: 'customerStatus', label: '状态' }, { key: 'region', label: '区域' }, { key: 'contactName', label: '联系人' }, { key: 'contactPhone', label: '联系电话' }],
  fields: [{ key: 'customerCode', label: '客户编码', required: true }, { key: 'customerName', label: '客户名称', required: true }, { key: 'region', label: '区域' }, { key: 'creditDays', label: '信用天数', kind: 'number', required: true }, { key: 'contactName', label: '联系人' }, { key: 'contactPhone', label: '联系电话' }, { key: 'email', label: '邮箱' }, { key: 'address', label: '地址' }, { key: 'remark', label: '备注' }]
};
</script>
<template><MomMasterPage :config="config" /></template>
