<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { handoverApi, storeApi, type HandoverBatch, type Store } from '@/api'
import { batchStatusClass, batchStatusText, resultText } from '@/utils/labels'
import { Search, View } from '@element-plus/icons-vue'

const router = useRouter()
const batches = ref<HandoverBatch[]>([])
const stores = ref<Store[]>([])
const fromStoreId = ref<number | undefined>(undefined)
const toStoreId = ref<number | undefined>(undefined)
const status = ref<string>('')
const loading = ref(false)

onMounted(async () => {
  stores.value = await storeApi.getAll()
  load()
})

const load = async () => {
  loading.value = true
  try {
    batches.value = await handoverApi.list({
      fromStoreId: fromStoreId.value,
      toStoreId: toStoreId.value,
      status: status.value || undefined
    })
  } finally {
    loading.value = false
  }
}

const goDetail = (id: number) => router.push(`/handover/${id}`)
</script>

<template>
  <div class="page-container">
    <div class="bg-white rounded-lg card-shadow p-6 mb-6">
      <div class="flex items-center justify-between mb-4">
        <h2 class="text-lg font-semibold text-gray-800">交接批次</h2>
      </div>

      <div class="flex flex-col md:flex-row gap-4">
        <select v-model="fromStoreId" class="px-3 py-2 border border-gray-300 rounded-lg">
          <option :value="undefined">全部来源门店</option>
          <option v-for="s in stores.filter(x => x.isDeleted === 0)" :key="s.id" :value="s.id">{{ s.storeName }}</option>
        </select>
        <select v-model="toStoreId" class="px-3 py-2 border border-gray-300 rounded-lg">
          <option :value="undefined">全部目标门店</option>
          <option v-for="s in stores.filter(x => x.isDeleted === 0)" :key="s.id" :value="s.id">{{ s.storeName }}</option>
        </select>
        <select v-model="status" class="px-3 py-2 border border-gray-300 rounded-lg">
          <option value="">全部状态</option>
          <option value="PENDING">待接收</option>
          <option value="FINISHED">已完成</option>
          <option value="REVOKED">已撤回</option>
        </select>
        <button
          @click="load"
          class="flex items-center gap-2 px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700"
        >
          <Search class="w-4 h-4" /> 查询
        </button>
      </div>
    </div>

    <div class="bg-white rounded-lg card-shadow overflow-hidden">
      <table class="w-full">
        <thead>
          <tr class="bg-gray-50">
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">批次编号</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">来源门店</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">目标门店</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">处理进度</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">状态</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">结果</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">发起人/时间</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-gray-200">
          <tr v-for="b in batches" :key="b.id" class="hover:bg-gray-50">
            <td class="px-6 py-4 font-medium text-primary-700">{{ b.batchNo }}</td>
            <td class="px-6 py-4 text-gray-600">{{ b.fromStoreName || '-' }}</td>
            <td class="px-6 py-4 text-gray-600">{{ b.toStoreName || '-' }}</td>
            <td class="px-6 py-4">
              <span class="font-medium text-gray-800">{{ b.processedCount }}</span>
              <span class="text-gray-400"> / {{ b.totalCount }}</span>
              <span v-if="b.acceptedCount || b.rejectedCount" class="ml-2 text-xs text-gray-500">
                （接收 {{ b.acceptedCount }} / 拒收 {{ b.rejectedCount }}）
              </span>
            </td>
            <td class="px-6 py-4">
              <span :class="['px-2 py-1 rounded text-sm', batchStatusClass(b.status)]">{{ batchStatusText(b.status) }}</span>
            </td>
            <td class="px-6 py-4 text-gray-600">{{ resultText(b.result) || '-' }}</td>
            <td class="px-6 py-4 text-sm text-gray-600">
              <div>{{ b.dispatchOperator || '-' }}</div>
              <div class="text-gray-400">{{ b.dispatchedAt?.replace('T', ' ').slice(0, 16) }}</div>
            </td>
            <td class="px-6 py-4">
              <button
                @click="goDetail(b.id)"
                class="flex items-center gap-1 px-3 py-1 text-primary-600 hover:bg-primary-50 rounded transition-colors"
              >
                <View class="w-4 h-4" /> 详情
              </button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="!loading && batches.length === 0" class="py-12 text-center text-gray-400">暂无批次</div>
    </div>
  </div>
</template>
