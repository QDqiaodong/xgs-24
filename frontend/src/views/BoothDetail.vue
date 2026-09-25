<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  boothApi,
  transferApi,
  handoverApi,
  boothStatusText,
  batchStatusText,
  type Booth,
  type TransferRecord,
  type HandoverItem
} from '@/api'
import {
  ArrowLeft,
  Monitor as Armchair,
  MapLocation,
  Calendar,
  User,
  RefreshRight,
  Box,
  CircleCheck,
  CircleClose,
  Document
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const booth = ref<Booth | null>(null)
const transferHistory = ref<TransferRecord[]>([])
const handoverItems = ref<HandoverItem[]>([])
const searchBoothNo = ref('')
const searchResult = ref<Booth | null>(null)

onMounted(() => {
  loadBooth()
})

const loadBooth = async () => {
  const id = Number(route.params.id)
  booth.value = await boothApi.getById(id)
  if (booth.value) {
    const [history, handovers] = await Promise.all([
      transferApi.getByBoothNo(booth.value.boothNo),
      handoverApi.itemsByBooth(booth.value.boothNo)
    ])
    transferHistory.value = history
    handoverItems.value = handovers
  }
}

const handleSearch = async () => {
  if (!searchBoothNo.value.trim()) return

  try {
    searchResult.value = await boothApi.getByNo(searchBoothNo.value.trim())
    if (searchResult.value) {
      router.push(`/booths/${searchResult.value.id}`)
    }
  } catch {
    searchResult.value = null
  }
}

const goBack = () => {
  router.push('/booths')
}

const formatTime = (t?: string | null) => {
  if (!t) return '-'
  return t.replace('T', ' ').slice(0, 19)
}
</script>

<template>
  <div class="page-container">
    <div class="flex items-center gap-4 mb-6">
      <button 
        @click="goBack"
        class="flex items-center gap-2 text-gray-600 hover:text-gray-800 transition-colors"
      >
        <ArrowLeft class="w-5 h-5" />
        返回
      </button>
      
      <div class="flex-1 flex items-center gap-2">
        <input 
          v-model="searchBoothNo"
          type="text"
          placeholder="输入卡座编号查询"
          class="flex-1 max-w-md px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
          @keyup.enter="handleSearch"
        />
        <button 
          @click="handleSearch"
          class="px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors"
        >
          查询
        </button>
      </div>
    </div>
    
    <div v-if="booth" class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <div class="lg:col-span-2 space-y-6">
        <div class="bg-white rounded-lg card-shadow p-6">
          <h2 class="text-xl font-semibold text-gray-800 mb-4 flex items-center gap-2">
            <Armchair class="w-6 h-6 text-primary-600" />
            {{ booth.boothNo }}
          </h2>
          
          <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div class="space-y-4">
              <div class="flex items-start gap-3">
                <div class="w-10 h-10 rounded-lg bg-blue-100 flex items-center justify-center flex-shrink-0">
                  <span class="text-blue-600">🪑</span>
                </div>
                <div>
                  <p class="text-sm text-gray-500">材质</p>
                  <p class="font-medium text-gray-800">{{ booth.material || '-' }}</p>
                </div>
              </div>
              
              <div class="flex items-start gap-3">
                <div class="w-10 h-10 rounded-lg bg-green-100 flex items-center justify-center flex-shrink-0">
                  <span class="text-green-600">📐</span>
                </div>
                <div>
                  <p class="text-sm text-gray-500">尺寸规格</p>
                  <p class="font-medium text-gray-800">{{ booth.dimensions || '-' }}</p>
                </div>
              </div>
            </div>
            
            <div class="space-y-4">
              <div class="flex items-start gap-3">
                <div class="w-10 h-10 rounded-lg bg-purple-100 flex items-center justify-center flex-shrink-0">
                  <MapLocation class="w-5 h-5 text-purple-600" />
                </div>
                <div>
                  <p class="text-sm text-gray-500">当前门店</p>
                  <p class="font-medium text-gray-800">{{ booth.currentStoreName || '-' }}</p>
                  <p class="text-sm text-gray-500">{{ booth.currentAreaName || '-' }}</p>
                </div>
              </div>
              
              <div class="flex items-start gap-3">
                <div class="w-10 h-10 rounded-lg bg-orange-100 flex items-center justify-center flex-shrink-0">
                  <Calendar class="w-5 h-5 text-orange-600" />
                </div>
                <div>
                  <p class="text-sm text-gray-500">初始门店</p>
                  <p class="font-medium text-gray-800">{{ booth.initialStoreName || '-' }}</p>
                  <p class="text-sm text-gray-500">{{ booth.initialAreaName || '-' }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
        
        <div class="bg-white rounded-lg card-shadow p-6">
          <h3 class="text-lg font-semibold text-gray-800 mb-4 flex items-center gap-2">
            <Box class="w-5 h-5 text-primary-600" />
            所属交接批次
          </h3>

          <div v-if="handoverItems.length > 0" class="space-y-3">
            <div
              v-for="item in handoverItems"
              :key="item.id"
              class="border rounded-lg p-4 hover:shadow-sm transition-shadow cursor-pointer"
              @click="router.push(`/handover/${item.batchId}`)"
            >
              <div class="flex items-center justify-between">
                <div class="flex items-center gap-2">
                  <span class="font-medium text-primary-700">{{ item.batchNo }}</span>
                  <span class="px-1.5 py-0.5 rounded text-xs bg-gray-100 text-gray-600">
                    {{ batchStatusText(item.batchStatus) }}
                  </span>
                </div>
                <span
                  v-if="item.result === 'ACCEPTED'"
                  class="inline-flex items-center gap-1 text-xs text-green-700 bg-green-100 px-2 py-0.5 rounded"
                >
                  <CircleCheck class="w-3.5 h-3.5" /> 批次内接收
                </span>
                <span
                  v-else-if="item.result === 'REJECTED'"
                  class="inline-flex items-center gap-1 text-xs text-red-700 bg-red-100 px-2 py-0.5 rounded"
                >
                  <CircleClose class="w-3.5 h-3.5" /> 批次内拒收
                </span>
                <span v-else class="text-xs text-orange-700 bg-orange-100 px-2 py-0.5 rounded">待核验</span>
              </div>

              <div class="mt-2 text-sm text-gray-600 flex items-center gap-3 flex-wrap">
                <span>{{ item.fromStoreName }} / {{ item.fromAreaName || '未分区' }}</span>
                <span>→</span>
                <span>{{ item.toStoreName }}</span>
              </div>

              <div class="mt-2 text-xs text-gray-500 space-y-0.5">
                <div>发起：{{ formatTime(item.batchInitiatedAt) }}（来源快照状态：{{ boothStatusText(item.boothStatusSnapshot) }}）</div>
                <div v-if="item.verifiedAt">
                  核验：{{ formatTime(item.verifiedAt) }} · {{ item.verifiedBy }}
                </div>
                <div v-if="item.result === 'REJECTED' && item.rejectReason" class="text-red-600">
                  拒收原因：{{ item.rejectReason }}
                </div>
                <div v-if="item.result">
                  最终去向：{{ item.finalStoreName }} / {{ item.finalAreaName || '未分区' }}
                </div>
              </div>
            </div>
          </div>

          <div v-else class="text-center py-8 text-gray-400">
            <Box class="w-10 h-10 mx-auto mb-3 opacity-50" />
            <p>该卡座未参与过交接批次（历史单件调配见下方记录）</p>
          </div>
        </div>

        <div class="bg-white rounded-lg card-shadow p-6">
          <h3 class="text-lg font-semibold text-gray-800 mb-4 flex items-center gap-2">
            <RefreshRight class="w-5 h-5 text-primary-600" />
            调配历史记录
          </h3>
          
          <div v-if="transferHistory.length > 0" class="relative">
            <div class="absolute left-4 top-0 bottom-0 w-0.5 bg-gray-200"></div>
            
            <div class="space-y-6">
              <div 
                v-for="(record, index) in transferHistory" 
                :key="record.id"
                class="relative pl-12"
              >
                <div 
                  :class="[
                    'absolute left-2 w-5 h-5 rounded-full border-4 flex items-center justify-center',
                    index === 0 ? 'bg-primary-600 border-primary-200' : 'bg-white border-gray-300'
                  ]"
                >
                  <div v-if="index === 0" class="w-2 h-2 bg-white rounded-full"></div>
                </div>
                
                <div class="bg-gray-50 rounded-lg p-4">
                  <div class="flex items-center justify-between mb-2">
                    <span class="text-sm font-medium text-gray-500">
                      第 {{ transferHistory.length - index }} 次调配
                      <span
                        v-if="record.handoverBatchNo"
                        class="ml-2 inline-flex items-center gap-1 text-xs text-primary-700 bg-primary-100 px-1.5 py-0.5 rounded cursor-pointer hover:bg-primary-200"
                        @click.stop="router.push(`/handover/${record.handoverBatchId}`)"
                      >
                        <Box class="w-3 h-3" /> 批次 {{ record.handoverBatchNo }}
                        （{{ record.handoverResult === 'ACCEPTED' ? '接收' : record.handoverResult === 'REJECTED' ? '拒收' : '' }}）
                      </span>
                    </span>
                    <span class="text-sm text-gray-400">{{ record.transferDate }}</span>
                  </div>
                  
                  <div class="flex items-center gap-4">
                    <div class="flex-1">
                      <p class="text-xs text-gray-500 mb-1">调出</p>
                      <p class="font-medium text-gray-800">{{ record.fromStoreName || '-' }}</p>
                      <p class="text-sm text-gray-600">{{ record.fromAreaName || '-' }}</p>
                    </div>
                    
                    <RefreshRight class="w-5 h-5 text-primary-500 flex-shrink-0" />
                    
                    <div class="flex-1">
                      <p class="text-xs text-gray-500 mb-1">调入</p>
                      <p class="font-medium text-gray-800">{{ record.toStoreName || '-' }}</p>
                      <p class="text-sm text-gray-600">{{ record.toAreaName || '-' }}</p>
                    </div>
                  </div>
                  
                  <div v-if="record.remark" class="mt-3 pt-3 border-t border-gray-200">
                    <div class="flex items-center gap-2 text-sm text-gray-600">
                      <Document class="w-4 h-4" />
                      <span>{{ record.remark }}</span>
                    </div>
                  </div>
                  
                  <div class="mt-2 flex items-center gap-2 text-sm text-gray-500">
                    <User class="w-4 h-4" />
                    <span>操作人：{{ record.operator || 'admin' }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
          
          <div v-else class="text-center py-12 text-gray-400">
            <RefreshRight class="w-12 h-12 mx-auto mb-4 opacity-50" />
            <p>暂无调配记录</p>
          </div>
        </div>
      </div>
      
      <div class="space-y-6">
        <div class="bg-gradient-to-br from-primary-600 to-primary-800 rounded-lg p-6 text-white">
          <h3 class="text-lg font-semibold mb-4">快速操作</h3>
          <button
            v-if="booth.activeBatchId"
            @click="router.push(`/handover/${booth.activeBatchId}`)"
            class="w-full py-3 mb-2 bg-white text-primary-700 rounded-lg font-medium hover:bg-gray-100 transition-colors flex items-center justify-center gap-2"
          >
            <Box class="w-4 h-4" /> 查看所属批次{{ booth.activeBatchNo ? '（' + booth.activeBatchNo + '）' : '' }}
          </button>
          <button
            @click="router.push({ path: '/transfer', query: { boothNos: booth?.boothNo } })"
            class="w-full py-3 bg-white text-primary-700 rounded-lg font-medium hover:bg-gray-100 transition-colors"
          >
            发起单件调配
          </button>
        </div>

        <div class="bg-white rounded-lg card-shadow p-6">
          <h3 class="text-lg font-semibold text-gray-800 mb-4">资产信息</h3>
          <div class="space-y-3">
            <div class="flex justify-between py-2 border-b border-gray-100">
              <span class="text-gray-500">卡座状态</span>
              <span :class="[
                'px-2 py-1 rounded text-sm',
                booth.status === 'UNDER_REPAIR' ? 'bg-orange-100 text-orange-700'
                  : booth.status === 'DEACTIVATED' ? 'bg-gray-200 text-gray-600'
                  : 'bg-green-100 text-green-700'
              ]">
                {{ boothStatusText(booth.status) }}
              </span>
            </div>
            <div class="flex justify-between py-2 border-b border-gray-100">
              <span class="text-gray-500">交接批次</span>
              <span v-if="booth.activeBatchId" class="text-orange-600 text-sm">批次处理中</span>
              <span v-else class="text-gray-400 text-sm">无</span>
            </div>
            <div class="flex justify-between py-2 border-b border-gray-100">
              <span class="text-gray-500">调配次数</span>
              <span class="font-medium text-gray-800">{{ transferHistory.length }}</span>
            </div>
            <div class="flex justify-between py-2">
              <span class="text-gray-500">当前位置</span>
              <span class="font-medium text-gray-800 text-right">{{ booth.currentStoreName }} / {{ booth.currentAreaName || '未分区' }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <div v-else class="flex flex-col items-center justify-center py-20">
      <Armchair class="w-16 h-16 text-gray-300 mb-4" />
      <p class="text-gray-500">卡座不存在</p>
      <button 
        @click="router.push('/booths')"
        class="mt-4 px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors"
      >
        返回卡座列表
      </button>
    </div>
  </div>
</template>
