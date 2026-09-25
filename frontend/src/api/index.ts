import axios from 'axios'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code === 200) {
      return res.data
    }
    return Promise.reject(new Error(res.message || 'Error'))
  },
  (error) => {
    // 后端并发冲突以 HTTP 409 返回：错误对象上携带 conflict 标记与消息，页面据此提示并刷新
    if (error.response?.status === 409) {
      const err = new Error(error.response.data?.message || '数据已被其他操作变更，请刷新后重试') as Error & { conflict?: boolean }
      err.conflict = true
      return Promise.reject(err)
    }
    const msg = error.response?.data?.message
    if (msg) {
      return Promise.reject(new Error(msg))
    }
    return Promise.reject(error)
  }
)

export interface Store {
  id: number
  storeName: string
  storeCode: string
  address: string
  parentId: number
  isDeleted?: number
  children?: Store[]
  areas?: Area[]
}

export interface Area {
  id: number
  storeId: number
  areaName: string
  areaCode: string
}

export interface Booth {
  id: number
  boothNo: string
  material: string
  dimensions: string
  imageUrl: string
  status?: string
  currentStoreId: number
  currentAreaId: number
  initialStoreId: number
  initialAreaId: number
  currentStoreName?: string
  currentAreaName?: string
  initialStoreName?: string
  initialAreaName?: string
  activeBatchNo?: string | null
  inHandover?: boolean
}

export type HandoverItemStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED'
export type HandoverBatchStatus = 'PENDING' | 'FINISHED' | 'REVOKED'
export type HandoverResult = 'ALL_ACCEPTED' | 'ALL_REJECTED' | 'PARTIAL'

export interface HandoverBatchItem {
  id: number
  batchId: number
  boothId: number
  boothNo: string
  snapshotStoreId: number
  snapshotAreaId?: number
  snapshotStatus: string
  itemStatus: HandoverItemStatus
  targetAreaId?: number
  rejectReason?: string
  verifyOperator?: string
  verifiedAt?: string
  createdAt: string
  material?: string
  dimensions?: string
  snapshotStoreName?: string
  snapshotAreaName?: string
  targetAreaName?: string
  finalStoreName?: string
  finalAreaName?: string
}

export interface HandoverBatch {
  id: number
  batchNo: string
  fromStoreId: number
  toStoreId: number
  status: HandoverBatchStatus
  totalCount: number
  processedCount: number
  acceptedCount: number
  rejectedCount: number
  result?: HandoverResult | null
  dispatchOperator?: string
  dispatchedAt?: string
  closedAt?: string
  revokedAt?: string
  revokeOperator?: string
  remark?: string
  createdAt: string
  fromStoreName?: string
  toStoreName?: string
  items?: HandoverBatchItem[]
}

export interface HandoverVerifyResponse {
  closed: boolean
  batch: HandoverBatch
}

export interface TransferRecord {
  id: number
  boothNo: string
  fromStoreId: number
  fromAreaId: number
  toStoreId: number
  toAreaId: number
  transferDate: string
  remark: string
  operator: string
  handoverBatchId?: number | null
  handoverBatchNo?: string | null
  handoverItemResult?: HandoverItemStatus | null
  fromStoreName?: string
  fromAreaName?: string
  toStoreName?: string
  toAreaName?: string
}

export interface StatisticsOverview {
  totalBooths: number
  totalTransfers: number
  totalStores: number
  materialStats: Record<string, number>
}

export interface StoreAsset {
  storeId: number
  storeName: string
  storeCode: string
  boothCount: number
}

export const storeApi = {
  getTree: () => request.get('/stores') as Promise<Store[]>,
  getAll: () => request.get('/stores/all') as Promise<Store[]>,
  getById: (id: number) => request.get(`/stores/${id}`) as Promise<Store>,
  create: (data: Partial<Store>) => request.post('/stores', data) as Promise<Store>,
  update: (id: number, data: Partial<Store>) => request.put(`/stores/${id}`, data) as Promise<Store>,
  delete: (id: number) => request.delete(`/stores/${id}`) as Promise<void>,
  getAreas: (storeId: number) => request.get(`/stores/${storeId}/areas`) as Promise<Area[]>,
  createArea: (storeId: number, data: Partial<Area>) => request.post(`/stores/${storeId}/areas`, data) as Promise<Area>,
  updateArea: (storeId: number, areaId: number, data: Partial<Area>) => request.put(`/stores/${storeId}/areas/${areaId}`, data) as Promise<Area>,
  deleteArea: (storeId: number, areaId: number) => request.delete(`/stores/${storeId}/areas/${areaId}`) as Promise<void>
}

export const boothApi = {
  getList: (storeId?: number, keyword?: string, status?: string) =>
    request.get('/booths', { params: { storeId, keyword, status } }) as Promise<Booth[]>,
  getById: (id: number) => request.get(`/booths/${id}`) as Promise<Booth>,
  getByNo: (boothNo: string) => request.get(`/booths/by-no/${boothNo}`) as Promise<Booth>,
  getDimensions: () => request.get('/booths/dimensions') as Promise<string[]>,
  create: (data: Partial<Booth>) => request.post('/booths', data) as Promise<Booth>,
  update: (id: number, data: Partial<Booth>) => request.put(`/booths/${id}`, data) as Promise<Booth>,
  delete: (id: number) => request.delete(`/booths/${id}`) as Promise<void>
}

export const handoverApi = {
  list: (params: { fromStoreId?: number, toStoreId?: number, status?: string }) =>
    request.get('/handover-batches', { params }) as Promise<HandoverBatch[]>,
  detail: (id: number) => request.get(`/handover-batches/${id}`) as Promise<HandoverBatch>,
  create: (data: { boothIds: number[], toStoreId: number, operator?: string, remark?: string }) =>
    request.post('/handover-batches', data) as Promise<HandoverBatch>,
  verify: (id: number, data: { itemId: number, result: 'ACCEPTED' | 'REJECTED', targetAreaId?: number, rejectReason?: string, operator?: string }) =>
    request.post(`/handover-batches/${id}/items/verify`, data) as Promise<HandoverVerifyResponse>,
  revoke: (id: number, operator?: string) =>
    request.post(`/handover-batches/${id}/revoke`, { operator }) as Promise<void>
}

export const transferApi = {
  getAll: () => request.get('/transfers') as Promise<TransferRecord[]>,
  getByBoothNo: (boothNo: string) => request.get(`/transfers/booth/${boothNo}`) as Promise<TransferRecord[]>,
  getByStoreId: (storeId: number) => request.get(`/transfers/store/${storeId}`) as Promise<TransferRecord[]>,
  create: (data: Partial<TransferRecord>) => request.post('/transfers', data) as Promise<TransferRecord>,
  batchTransfer: (data: { boothNos: string[], toStoreId: number, toAreaId?: number, remark?: string, operator?: string }) => 
    request.post('/transfers/batch', data) as Promise<void>
}

export const statisticsApi = {
  getOverview: () => request.get('/statistics/overview') as Promise<StatisticsOverview>,
  getStoreAssets: () => request.get('/statistics/store-assets') as Promise<StoreAsset[]>
}
