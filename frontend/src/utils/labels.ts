import type { HandoverBatchStatus, HandoverItemStatus, HandoverResult } from '@/api'

export const boothStatusText = (status?: string): string => {
  switch (status) {
    case 'IN_USE': return '在用'
    case 'MAINTENANCE': return '维修中'
    case 'DISABLED': return '停用'
    default: return '在用'
  }
}

export const boothStatusClass = (status?: string): string => {
  switch (status) {
    case 'IN_USE': return 'bg-green-100 text-green-700'
    case 'MAINTENANCE': return 'bg-orange-100 text-orange-700'
    case 'DISABLED': return 'bg-gray-200 text-gray-600'
    default: return 'bg-green-100 text-green-700'
  }
}

export const batchStatusText = (status: HandoverBatchStatus): string => {
  switch (status) {
    case 'PENDING': return '待接收'
    case 'FINISHED': return '已完成'
    case 'REVOKED': return '已撤回'
  }
}

export const batchStatusClass = (status: HandoverBatchStatus): string => {
  switch (status) {
    case 'PENDING': return 'bg-orange-100 text-orange-700'
    case 'FINISHED': return 'bg-green-100 text-green-700'
    case 'REVOKED': return 'bg-gray-200 text-gray-600'
  }
}

export const itemStatusText = (status: HandoverItemStatus): string => {
  switch (status) {
    case 'PENDING': return '待核验'
    case 'ACCEPTED': return '已接收'
    case 'REJECTED': return '已拒收'
  }
}

export const itemStatusClass = (status: HandoverItemStatus): string => {
  switch (status) {
    case 'PENDING': return 'bg-gray-100 text-gray-600'
    case 'ACCEPTED': return 'bg-green-100 text-green-700'
    case 'REJECTED': return 'bg-red-100 text-red-700'
  }
}

export const resultText = (result?: HandoverResult | null): string => {
  switch (result) {
    case 'ALL_ACCEPTED': return '全部接收'
    case 'ALL_REJECTED': return '全部拒收'
    case 'PARTIAL': return '部分完成'
    default: return ''
  }
}
