<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  handoverApi,
  storeApi,
  batchStatusText,
  closeResultText,
  type HandoverBatch,
  type Store
} from '@/api'
import { Box, Search, View } from '@element-plus/icons-vue'

const router = useRouter()
const batches = ref<HandoverBatch[]>([])
const stores = ref<Store[]>([])
const fromStoreId = ref<number | undefined>(undefined)
const toStoreId = ref<number | undefined>(undefined)
const status = ref('')
const loading = ref(false)

const statusOptions = [
  { value: 'PENDING', label: '待发出' },
  { value: 'IN_TRANSIT', label: '待接收' },
  { value: 'CLOSED', label: '已收口' },
  { value: 'WITHDRAWN', label: '已撤回' }
]

const statusTagClass = (s: string) => {
  switch (s) {
    case 'PENDING': return 'bg-gray-100 text-gray-700'
    case 'IN_TRANSIT': return 'bg-orange-100 text-orange-700'
    case 'CLOSED': return 'bg-green-100 text-green-700'
    case 'WITHDRAWN': return 'bg-gray-100 text-gray-500'
    default: return 'bg-gray-100 text-gray-700'
  }
}

const resultTagClass = (r?: string | null) => {
  switch (r) {
    case 'ALL_ACCEPTED': return 'bg-green-100 text-green-700'
    case 'ALL_REJECTED': return 'bg-red-100 text-red-700'
    case 'PARTIAL': return 'bg-blue-100 text-blue-700'
    default: return ''
  }
}

const loadData = async () => {
  loading.value = true
  try {
    batches.value = await handoverApi.list({
      fromStoreId: fromStoreId.value,
      toStoreId: toStoreId.value,
      status: status.value || undefined
    })
  } catch {
    ElMessage.error('批次列表加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  stores.value = await storeApi.getAll()
  loadData()
})

const resetFilters = () => {
  fromStoreId.value = undefined
  toStoreId.value = undefined
  status.value = ''
  loadData()
}

const formatTime = (t?: string | null) => {
  if (!t) return '-'
  return t.replace('T', ' ').slice(0, 19)
}
</script>

<template>
  <div class="page-container">
    <div class="bg-white rounded-lg card-shadow p-6 mb-6">
      <div class="flex items-center justify-between mb-4">
        <h2 class="text-lg font-semibold text-gray-800 flex items-center gap-2">
          <Box class="w-5 h-5 text-primary-600" />
          交接批次
        </h2>
        <button
          @click="router.push('/booths')"
          class="px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors text-sm"
        >
          从卡座列表发起批次
        </button>
      </div>

      <div class="flex flex-col md:flex-row gap-4">
        <select v-model="fromStoreId" class="px-3 py-2 border border-gray-300 rounded-lg text-sm">
          <option :value="undefined">全部来源门店</option>
          <option v-for="s in stores.filter(s => s.isDeleted === 0)" :key="'f' + s.id" :value="s.id">
            {{ s.storeName }}
          </option>
        </select>
        <select v-model="toStoreId" class="px-3 py-2 border border-gray-300 rounded-lg text-sm">
          <option :value="undefined">全部目标门店</option>
          <option v-for="s in stores.filter(s => s.isDeleted === 0)" :key="'t' + s.id" :value="s.id">
            {{ s.storeName }}
          </option>
        </select>
        <select v-model="status" class="px-3 py-2 border border-gray-300 rounded-lg text-sm">
          <option value="">全部状态</option>
          <option v-for="o in statusOptions" :key="o.value" :value="o.value">{{ o.label }}</option>
        </select>
        <button
          @click="loadData"
          class="px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 text-sm flex items-center gap-1"
        >
          <Search class="w-4 h-4" /> 筛选
        </button>
        <button
          @click="resetFilters"
          class="px-4 py-2 bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 text-sm"
        >
          重置
        </button>
      </div>
    </div>

    <div class="bg-white rounded-lg card-shadow overflow-hidden">
      <table class="w-full">
        <thead>
          <tr class="bg-gray-50">
            <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">批次编号</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">来源门店</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">目标门店</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">处理进度</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">批次状态</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">收口结果</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">发起人/时间</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-gray-200">
          <tr v-for="b in batches" :key="b.id" class="hover:bg-gray-50">
            <td class="px-4 py-3 font-medium text-primary-700">{{ b.batchNo }}</td>
            <td class="px-4 py-3 text-gray-700">{{ b.fromStoreName || '-' }}</td>
            <td class="px-4 py-3 text-gray-700">{{ b.toStoreName || '-' }}</td>
            <td class="px-4 py-3">
              <span class="font-medium text-gray-800">{{ b.processedCount }}</span>
              <span class="text-gray-400"> / {{ b.totalCount }}</span>
              <span v-if="b.totalCount > 0" class="ml-2 text-xs text-gray-400">
                收{{ b.acceptedCount }} / 拒{{ b.rejectedCount }}
              </span>
            </td>
            <td class="px-4 py-3">
              <span class="px-2 py-1 rounded text-xs" :class="statusTagClass(b.status)">
                {{ batchStatusText(b.status) }}
              </span>
            </td>
            <td class="px-4 py-3">
              <span v-if="b.closeResult" class="px-2 py-1 rounded text-xs" :class="resultTagClass(b.closeResult)">
                {{ closeResultText(b.closeResult) }}
              </span>
              <span v-else class="text-gray-400">-</span>
            </td>
            <td class="px-4 py-3 text-sm text-gray-600">
              <div>{{ b.initiatedBy }}</div>
              <div class="text-xs text-gray-400">{{ formatTime(b.initiatedAt) }}</div>
            </td>
            <td class="px-4 py-3">
              <button
                @click="router.push(`/handover/${b.id}`)"
                class="flex items-center gap-1 px-3 py-1 text-primary-600 hover:bg-primary-50 rounded text-sm"
              >
                <View class="w-4 h-4" /> 详情
              </button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="!loading && batches.length === 0" class="py-12 text-center text-gray-400">
        暂无交接批次
      </div>
    </div>
  </div>
</template>
