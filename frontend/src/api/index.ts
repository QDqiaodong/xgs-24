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
  currentStoreId: number
  currentAreaId: number
  initialStoreId: number
  initialAreaId: number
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

export const statisticsApi = {
  getOverview: () => request.get('/statistics/overview') as Promise<StatisticsOverview>,
  getStoreAssets: () => request.get('/statistics/store-assets') as Promise<StoreAsset[]>
}
