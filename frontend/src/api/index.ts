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
    const err: any = new Error(res.message || 'Error')
    err.code = res.code
    return Promise.reject(err)
  },
  (error) => {
    // 后端业务异常以 HTTP 409(并发冲突)/400(规则校验) 返回，保留 code 供页面区分处理
    const res = error.response?.data
    const err: any = new Error(res?.message || error.message || '网络异常')
    err.code = res?.code ?? (error.response?.status || 500)
    return Promise.reject(err)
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
  status: 'IN_USE' | 'UNDER_REPAIR' | 'DEACTIVATED' | string
  currentStoreId: number
  currentAreaId: number
  initialStoreId: number
  initialAreaId: number
  activeBatchId?: number | null
  activeBatchNo?: string | null
  currentStoreName?: string
  currentAreaName?: string
  initialStoreName?: string
  initialAreaName?: string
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
  handoverItemId?: number | null
  handoverBatchNo?: string | null
  handoverResult?: 'ACCEPTED' | 'REJECTED' | null
  fromStoreName?: string
  fromAreaName?: string
  toStoreName?: string
  toAreaName?: string
}

export type BatchStatus = 'PENDING' | 'IN_TRANSIT' | 'CLOSED' | 'WITHDRAWN'
export type ItemResult = 'ACCEPTED' | 'REJECTED'
export type CloseResult = 'ALL_ACCEPTED' | 'ALL_REJECTED' | 'PARTIAL'

export interface HandoverItem {
  id: number
  batchId: number
  boothId: number
  boothNo: string
  fromStoreId: number
  fromAreaId?: number | null
  boothStatusSnapshot: string
  result?: ItemResult | null
  toAreaId?: number | null
  rejectReason?: string | null
  verifiedBy?: string | null
  verifiedAt?: string | null
  finalStoreId?: number | null
  finalAreaId?: number | null
  itemVersion: number
  material?: string
  dimensions?: string
  fromStoreName?: string
  fromAreaName?: string
  toStoreName?: string
  toAreaName?: string
  finalStoreName?: string
  finalAreaName?: string
  batchInitiatedAt?: string
  batchStatus?: BatchStatus
  batchNo?: string
}

export interface HandoverBatch {
  id: number
  batchNo: string
  fromStoreId: number
  toStoreId: number
  status: BatchStatus
  closeResult?: CloseResult | null
  totalCount: number
  processedCount: number
  acceptedCount: number
  rejectedCount: number
  remark?: string | null
  initiatedBy: string
  issuedBy?: string | null
  closedBy?: string | null
  withdrawnBy?: string | null
  version: number
  initiatedAt: string
  issuedAt?: string | null
  closedAt?: string | null
  withdrawnAt?: string | null
  fromStoreName?: string
  toStoreName?: string
  items?: HandoverItem[]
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
  getList: (storeId?: number, keyword?: string) => request.get('/booths', { params: { storeId, keyword } }) as Promise<Booth[]>,
  getById: (id: number) => request.get(`/booths/${id}`) as Promise<Booth>,
  getByNo: (boothNo: string) => request.get(`/booths/by-no/${boothNo}`) as Promise<Booth>,
  getDimensions: () => request.get('/booths/dimensions') as Promise<string[]>,
  create: (data: Partial<Booth>) => request.post('/booths', data) as Promise<Booth>,
  update: (id: number, data: Partial<Booth>) => request.put(`/booths/${id}`, data) as Promise<Booth>,
  delete: (id: number) => request.delete(`/booths/${id}`) as Promise<void>
}

export const transferApi = {
  getAll: () => request.get('/transfers') as Promise<TransferRecord[]>,
  getByBoothNo: (boothNo: string) => request.get(`/transfers/booth/${boothNo}`) as Promise<TransferRecord[]>,
  getByStoreId: (storeId: number) => request.get(`/transfers/store/${storeId}`) as Promise<TransferRecord[]>,
  create: (data: Partial<TransferRecord>) => request.post('/transfers', data) as Promise<TransferRecord>,
  batchTransfer: (data: { boothNos: string[], toStoreId: number, toAreaId?: number, remark?: string, operator?: string }) =>
    request.post('/transfers/batch', data) as Promise<void>
}

export const handoverApi = {
  list: (params: { fromStoreId?: number, toStoreId?: number, status?: string }) =>
    request.get('/handover-batches', { params }) as Promise<HandoverBatch[]>,
  detail: (batchId: number) => request.get(`/handover-batches/${batchId}`) as Promise<HandoverBatch>,
  create: (data: { boothNos: string[], toStoreId: number, remark?: string, operator?: string }) =>
    request.post('/handover-batches', data) as Promise<HandoverBatch>,
  issue: (batchId: number, operator?: string) =>
    request.post(`/handover-batches/${batchId}/issue`, { operator }) as Promise<HandoverBatch>,
  withdraw: (batchId: number, operator?: string) =>
    request.post(`/handover-batches/${batchId}/withdraw`, { operator }) as Promise<void>,
  verify: (batchId: number, itemId: number, data: {
    result: 'ACCEPTED' | 'REJECTED', toAreaId?: number, rejectReason?: string, operator?: string
  }) => request.post(`/handover-batches/${batchId}/items/${itemId}/verify`, data) as Promise<HandoverBatch>,
  itemsByBooth: (boothNo: string) =>
    request.get(`/handover-batches/items/by-booth/${encodeURIComponent(boothNo)}`) as Promise<HandoverItem[]>
}

export const batchStatusText = (status?: string): string => {
  switch (status) {
    case 'PENDING': return '待发出'
    case 'IN_TRANSIT': return '待接收'
    case 'CLOSED': return '已收口'
    case 'WITHDRAWN': return '已撤回'
    default: return '-'
  }
}

export const closeResultText = (result?: string | null): string => {
  switch (result) {
    case 'ALL_ACCEPTED': return '全部接收'
    case 'ALL_REJECTED': return '全部拒收'
    case 'PARTIAL': return '部分完成'
    default: return '-'
  }
}

export const boothStatusText = (status?: string | null): string => {
  switch (status) {
    case 'IN_USE': return '在用'
    case 'UNDER_REPAIR': return '维修中'
    case 'DEACTIVATED': return '已停用'
    default: return '在用'
  }
}

export const statisticsApi = {
  getOverview: () => request.get('/statistics/overview') as Promise<StatisticsOverview>,
  getStoreAssets: () => request.get('/statistics/store-assets') as Promise<StoreAsset[]>
}
