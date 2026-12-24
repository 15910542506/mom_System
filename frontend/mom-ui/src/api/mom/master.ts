import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';

export interface MomPage<T = Record<string, any>> {
  rows: T[];
  total: number;
}

export interface MomMasterQuery {
  keyword?: string;
  type?: string;
  status?: string;
  pageNum: number;
  pageSize: number;
}

const base = '/mom/api/v1';

export const listMomMaterials = (params: MomMasterQuery): AxiosPromise<MomPage> =>
  request({ url: `${base}/materials`, method: 'get', params });
export const createMomMaterial = (data: Record<string, any>) =>
  request({ url: `${base}/materials`, method: 'post', data });
export const updateMomMaterial = (code: string, data: Record<string, any>) =>
  request({ url: `${base}/materials/${encodeURIComponent(code)}`, method: 'put', data });

export const listMomWarehouses = (params: MomMasterQuery): AxiosPromise<MomPage> =>
  request({ url: `${base}/warehouses`, method: 'get', params });
export const createMomWarehouse = (data: Record<string, any>) =>
  request({ url: `${base}/warehouses`, method: 'post', data });
export const updateMomWarehouse = (code: string, data: Record<string, any>) =>
  request({ url: `${base}/warehouses/${encodeURIComponent(code)}`, method: 'put', data });

export const listMomSuppliers = (params: MomMasterQuery): AxiosPromise<MomPage> =>
  request({ url: `${base}/suppliers`, method: 'get', params });
export const createMomSupplier = (data: Record<string, any>) =>
  request({ url: `${base}/suppliers`, method: 'post', data });
export const updateMomSupplier = (code: string, data: Record<string, any>) =>
  request({ url: `${base}/suppliers/${encodeURIComponent(code)}`, method: 'put', data });

export const listMomCustomers = (params: MomMasterQuery): AxiosPromise<MomPage> =>
  request({ url: `${base}/customers`, method: 'get', params });
export const createMomCustomer = (data: Record<string, any>) =>
  request({ url: `${base}/customers`, method: 'post', data });
export const updateMomCustomer = (code: string, data: Record<string, any>) =>
  request({ url: `${base}/customers/${encodeURIComponent(code)}`, method: 'put', data });

export const getMomInventoryBalance = (materialCode: string, warehouseCode: string) =>
  request({ url: `${base}/inventory/balances/${encodeURIComponent(materialCode)}/${encodeURIComponent(warehouseCode)}`, method: 'get' });
export const listMomInventoryTransactions = (params: { materialCode?: string; warehouseCode?: string; limit?: number }) =>
  request({ url: `${base}/inventory/transactions`, method: 'get', params });

export const listMomPurchaseOrders = (params: MomMasterQuery & { from?: string; to?: string }) =>
  request({ url: `${base}/purchase-orders`, method: 'get', params });
export const createMomPurchaseOrderDraft = (data: Record<string, any>) =>
  request({ url: `${base}/purchase-orders/drafts`, method: 'post', data });
export const releaseMomPurchaseOrder = (purchaseOrderNo: string) =>
  request({ url: `${base}/purchase-orders/${encodeURIComponent(purchaseOrderNo)}/release`, method: 'post' });

export const listMomPurchaseReceipts = (params: { purchaseOrderNo?: string; status?: string; pageNum: number; pageSize: number }) =>
  request({ url: `${base}/purchase-receipts`, method: 'get', params });
export const findMomPurchaseOrder = (purchaseOrderNo: string) =>
  request({ url: `${base}/purchase-orders/${encodeURIComponent(purchaseOrderNo)}`, method: 'get' });
export const postMomPurchaseReceipt = (data: Record<string, any>) =>
  request({ url: `${base}/purchase-receipts`, method: 'post', data });

export const postMomInventoryMovement = (data: Record<string, any>) =>
  request({ url: `${base}/inventory/movements`, method: 'post', data });

export const listMomEffectiveBoms = (params: { parentMaterialCode: string; productionDate: string }) =>
  request({ url: `${base}/boms/effective`, method: 'get', params });
export const createMomBomDraft = (data: Record<string, any>) =>
  request({ url: `${base}/boms/drafts`, method: 'post', data });
export const releaseMomBom = (bomId: number) =>
  request({ url: `${base}/boms/${bomId}/release`, method: 'post' });

export const listMomEffectiveRoutings = (params: { parentMaterialCode: string; productionDate: string }) =>
  request({ url: `${base}/routings/effective`, method: 'get', params });
export const createMomRoutingDraft = (data: Record<string, any>) =>
  request({ url: `${base}/routings/drafts`, method: 'post', data });
export const releaseMomRouting = (routingId: number) =>
  request({ url: `${base}/routings/${routingId}/release`, method: 'post' });

export const calculateMomMrp = (data: { parentMaterialCode: string; productionQuantity: number; productionDate: string; scale: number }) =>
  request({ url: `${base}/mrp/material-requirements/calculate`, method: 'post', data });

export const listMomSalesOrders = (params: { keyword?: string; status?: string; pageNum: number; pageSize: number }) =>
  request({ url: `${base}/sales-orders`, method: 'get', params });
export const findMomSalesOrder = (salesOrderNo: string) =>
  request({ url: `${base}/sales-orders/${encodeURIComponent(salesOrderNo)}`, method: 'get' });

export const listMomProductionOrders = (params: { keyword?: string; status?: string; pageNum: number; pageSize: number }) =>
  request({ url: `${base}/production-orders`, method: 'get', params });
export const createMomProductionOrder = (data: Record<string, any>) =>
  request({ url: `${base}/production-orders`, method: 'post', data });
export const releaseMomProductionOrder = (productionOrderNo: string) =>
  request({ url: `${base}/production-orders/${encodeURIComponent(productionOrderNo)}/release`, method: 'post' });

export const listMomWorkOrders = (params: { keyword?: string; status?: string; productionOrderNo?: string; pageNum: number; pageSize: number }) =>
  request({ url: `${base}/work-orders`, method: 'get', params });
export const createMomWorkOrder = (data: Record<string, any>) =>
  request({ url: `${base}/work-orders`, method: 'post', data });
export const releaseMomWorkOrder = (workOrderNo: string) =>
  request({ url: `${base}/work-orders/${encodeURIComponent(workOrderNo)}/release`, method: 'post' });
export const dispatchMomOperation = (workOrderNo: string, operationNo: number) =>
  request({ url: `${base}/work-orders/${encodeURIComponent(workOrderNo)}/operations/${operationNo}/dispatch`, method: 'post' });
export const getMomWorkOrderProgress = (workOrderNo: string) =>
  request({ url: `${base}/work-orders/${encodeURIComponent(workOrderNo)}/progress`, method: 'get' });
export const listMomWorkReports = (workOrderNo: string, params: { operationNo?: number; limit?: number } = {}) =>
  request({ url: `${base}/work-orders/${encodeURIComponent(workOrderNo)}/reports`, method: 'get', params });
export const reportMomWork = (data: Record<string, any>) =>
  request({ url: `${base}/work-reports`, method: 'post', data });
export const listMomProductionTrace = (workOrderNo: string, limit = 50) =>
  request({ url: `${base}/production-trace/work-orders/${encodeURIComponent(workOrderNo)}`, method: 'get', params: { limit } });

export const createMomInspectionLot = (data: Record<string, any>) =>
  request({ url: `${base}/quality/inspection-lots`, method: 'post', data });
export const findMomInspectionLot = (lotNo: string) =>
  request({ url: `${base}/quality/inspection-lots/${encodeURIComponent(lotNo)}`, method: 'get' });
export const recordMomInspectionResult = (lotNo: string, data: Record<string, any>) =>
  request({ url: `${base}/quality/inspection-lots/${encodeURIComponent(lotNo)}/results`, method: 'post', data });
export const findMomNonconformance = (ncrNo: string) =>
  request({ url: `${base}/quality/nonconformances/${encodeURIComponent(ncrNo)}`, method: 'get' });
export const setMomNonconformanceDisposition = (ncrNo: string, data: { disposition: string; reason: string }) =>
  request({ url: `${base}/quality/nonconformances/${encodeURIComponent(ncrNo)}/disposition`, method: 'post', data });
export const closeMomNonconformance = (ncrNo: string) =>
  request({ url: `${base}/quality/nonconformances/${encodeURIComponent(ncrNo)}/close`, method: 'post' });

export const postMomFinishedGoodsReceipt = (data: Record<string, any>) =>
  request({ url: `${base}/finished-goods/receipts`, method: 'post', data });
export const postMomSalesShipment = (data: Record<string, any>) =>
  request({ url: `${base}/sales-shipments`, method: 'post', data });

export const createMomWorkOrderMaterialRequest = (data: Record<string, any>) =>
  request({ url: `${base}/work-order-material-requests`, method: 'post', data });
export const approveMomWorkOrderSupplement = (requestNo: string, reason: string) =>
  request({ url: `${base}/work-order-material-requests/${encodeURIComponent(requestNo)}/approve-supplement`, method: 'post', data: { reason } });
export const postMomWorkOrderMaterialRequest = (requestNo: string) =>
  request({ url: `${base}/work-order-material-requests/${encodeURIComponent(requestNo)}/post`, method: 'post' });
export const postMomWipTransfer = (data: Record<string, any>) =>
  request({ url: `${base}/wip-transfers`, method: 'post', data });

export const findMomWorkOrder = (workOrderNo: string) =>
  request({ url: `${base}/work-orders/${encodeURIComponent(workOrderNo)}`, method: 'get' });

export const listMomQualityPlans = (params: { keyword?: string; status?: string; limit?: number }) =>
  request({ url: `${base}/quality/plans`, method: 'get', params });
export const createMomQualityPlanDraft = (data: Record<string, any>) =>
  request({ url: `${base}/quality/plans/drafts`, method: 'post', data });
export const releaseMomQualityPlan = (planId: number) =>
  request({ url: `${base}/quality/plans/${planId}/release`, method: 'post' });
