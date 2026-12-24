<script setup lang="ts">
import MomMasterPage from '@/views/mom/shared/MomMasterPage.vue';
const config = {
  title: '供应商档案', codeKey: 'supplierCode', addPermission: 'mom:supplier:add', editPermission: 'mom:supplier:edit',
  columns: [{ key: 'supplierCode', label: '供应商编码' }, { key: 'supplierName', label: '供应商名称' }, { key: 'supplierStatus', label: '状态' }, { key: 'contactName', label: '联系人' }, { key: 'contactPhone', label: '联系电话' }, { key: 'currencyCode', label: '币种' }],
  fields: [{ key: 'supplierCode', label: '供应商编码', required: true }, { key: 'supplierName', label: '供应商名称', required: true }, { key: 'contactName', label: '联系人' }, { key: 'contactPhone', label: '联系电话' }, { key: 'email', label: '邮箱' }, { key: 'address', label: '地址' }, { key: 'paymentTermsDays', label: '账期天数', kind: 'number', required: true }, { key: 'currencyCode', label: '币种', required: true }, { key: 'remark', label: '备注' }]
};
</script>
<template><MomMasterPage :config="config" /></template>
