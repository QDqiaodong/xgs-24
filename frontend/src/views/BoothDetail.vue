<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { boothApi, transferApi, handoverApi, type Booth, type TransferRecord } from '@/api'
import { boothStatusText, boothStatusClass } from '@/utils/labels'
import {
  ArrowLeft,
  Monitor as Armchair,
  MapLocation,
  Calendar,
  User,
  RefreshRight,
  Document,
  Link
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const booth = ref<Booth | null>(null)
const transferHistory = ref<TransferRecord[]>([])
const searchBoothNo = ref('')
const searchResult = ref<Booth | null>(null)

onMounted(() => {
  loadBooth()
})

const loadBooth = async () => {
  const id = Number(route.params.id)
  booth.value = await boothApi.getById(id)
  if (booth.value) {
    transferHistory.value = await transferApi.getByBoothNo(booth.value.boothNo)
  }
}

const goBatch = async (batchId?: number | null) => {
  if (!batchId) return
  router.push(`/handover/${batchId}`)
}

const viewActiveBatch = async () => {
  // 卡座处于未结束批次时，从批次列表按来源门店+待接收定位到所属批次
  if (!booth.value) return
  const list = await handoverApi.list({ fromStoreId: booth.value.currentStoreId, status: 'PENDING' })
  const found = list.find(b => b.batchNo === booth.value?.activeBatchNo)
  if (found) router.push(`/handover/${found.id}`)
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
          <h2 class="text-xl font-semibold text-gray-800 mb-4 flex items-center gap-2 flex-wrap">
            <Armchair class="w-6 h-6 text-primary-600" />
            {{ booth.boothNo }}
            <span :class="['px-2 py-0.5 rounded text-xs', boothStatusClass(booth.status)]">{{ boothStatusText(booth.status) }}</span>
            <span v-if="booth.inHandover" class="px-2 py-0.5 rounded text-xs bg-orange-100 text-orange-700">交接中</span>
          </h2>

          <div v-if="booth.inHandover"
            class="mb-4 px-4 py-3 bg-orange-50 border border-orange-200 rounded-lg flex items-center justify-between">
            <span class="text-sm text-orange-700">该卡座属于未结束批次：{{ booth.activeBatchNo }}</span>
            <button @click="viewActiveBatch" class="flex items-center gap-1 text-orange-700 hover:underline text-sm">
              <Link class="w-4 h-4" /> 查看批次
            </button>
          </div>
          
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

                  <div v-if="record.handoverBatchId" class="mt-2 flex items-center gap-2">
                    <button
                      @click="goBatch(record.handoverBatchId)"
                      class="flex items-center gap-1 text-sm text-primary-600 hover:underline"
                    >
                      <Link class="w-4 h-4" />
                      所属交接批次：{{ record.handoverBatchNo }}
                      <span :class="[
                        'px-1.5 py-0.5 rounded text-xs',
                        record.handoverItemResult === 'ACCEPTED' ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-700'
                      ]">
                        {{ record.handoverItemResult === 'ACCEPTED' ? '批次内已接收' : '批次内已拒收' }}
                      </span>
                    </button>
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
            @click="router.push({ path: '/transfer', query: { boothNos: booth?.boothNo } })"
            class="w-full py-3 bg-white text-primary-700 rounded-lg font-medium hover:bg-gray-100 transition-colors"
          >
            发起调配
          </button>
        </div>
        
        <div class="bg-white rounded-lg card-shadow p-6">
          <h3 class="text-lg font-semibold text-gray-800 mb-4">资产信息</h3>
          <div class="space-y-3">
            <div class="flex justify-between py-2 border-b border-gray-100">
              <span class="text-gray-500">资产状态</span>
              <span :class="['px-2 py-1 rounded text-sm', boothStatusClass(booth.status)]">
                {{ boothStatusText(booth.status) }}
              </span>
            </div>
            <div class="flex justify-between py-2 border-b border-gray-100">
              <span class="text-gray-500">交接状态</span>
              <span :class="['px-2 py-1 rounded text-sm', booth.inHandover ? 'bg-orange-100 text-orange-700' : 'bg-gray-100 text-gray-600']">
                {{ booth.inHandover ? `批次 ${booth.activeBatchNo}` : '空闲' }}
              </span>
            </div>
            <div class="flex justify-between py-2 border-b border-gray-100">
              <span class="text-gray-500">历史调配次数</span>
              <span class="font-medium text-gray-800">{{ transferHistory.length }}</span>
            </div>
            <div class="flex justify-between py-2">
              <span class="text-gray-500">当前位置</span>
              <span class="font-medium text-gray-800">{{ booth.currentStoreName }} / {{ booth.currentAreaName }}</span>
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
