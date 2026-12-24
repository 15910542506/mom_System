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
