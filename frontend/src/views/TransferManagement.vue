<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { storeApi, boothApi, transferApi, type Store, type Area, type Booth } from '@/api'
import {
  RefreshRight,
  Shop,
  Calendar,
  User,
  Plus,
  Delete,
  Search,
  Document
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const stores = ref<Store[]>([])
const areas = ref<Area[]>([])
const selectedBoothNos = ref<string[]>([])
const selectedBooths = ref<Booth[]>([])
const targetStoreId = ref<number | undefined>(undefined)
const targetAreaId = ref<number | undefined>(undefined)
const transferDate = ref('')
const remark = ref('')
const operator = ref('admin')
const searchBoothNo = ref('')

onMounted(() => {
  loadStores()
  
  const boothNos = route.query.boothNos
  if (boothNos) {
    selectedBoothNos.value = (boothNos as string).split(',')
    loadSelectedBooths()
  }
})

const loadStores = async () => {
  stores.value = await storeApi.getAll()
}

const loadSelectedBooths = async () => {
  selectedBooths.value = []
  for (const boothNo of selectedBoothNos.value) {
    try {
      const booth = await boothApi.getByNo(boothNo)
      selectedBooths.value.push(booth)
    } catch {
      // ignore
    }
  }
}

const handleStoreSelect = async (storeId: number) => {
  targetStoreId.value = storeId
  targetAreaId.value = undefined
  areas.value = await storeApi.getAreas(storeId)
}

const searchBooth = async () => {
  if (!searchBoothNo.value.trim()) return
  
  try {
    const booth = await boothApi.getByNo(searchBoothNo.value.trim())
    if (booth && !selectedBoothNos.value.includes(booth.boothNo)) {
      selectedBoothNos.value.push(booth.boothNo)
      selectedBooths.value.push(booth)
    } else if (selectedBoothNos.value.includes(booth.boothNo)) {
      ElMessage.warning('该卡座已在列表中')
    }
    searchBoothNo.value = ''
  } catch {
    ElMessage.error('卡座不存在')
  }
}

const removeBooth = (boothNo: string) => {
  const index = selectedBoothNos.value.indexOf(boothNo)
  if (index > -1) {
    selectedBoothNos.value.splice(index, 1)
    selectedBooths.value.splice(index, 1)
  }
}

const submitTransfer = async () => {
  if (selectedBoothNos.value.length === 0) {
    ElMessage.warning('请选择要调配的卡座')
    return
  }
  
  if (!targetStoreId.value) {
    ElMessage.warning('请选择目标门店')
    return
  }
  
  try {
    await transferApi.batchTransfer({
      boothNos: selectedBoothNos.value,
      toStoreId: targetStoreId.value,
      toAreaId: targetAreaId.value,
      remark: remark.value,
      operator: operator.value
    })
    
    ElMessage.success('调配成功')
    router.push('/booths')
  } catch {
    ElMessage.error('调配失败')
  }
}

const filteredStores = computed(() => {
  return stores.value.filter(s => s.isDeleted === 0)
})

const getStoreName = (storeId: number) => {
  return filteredStores.value.find(s => s.id === storeId)?.storeName || '-'
}

const getAreaName = (storeId: number, areaId: number) => {
  const store = filteredStores.value.find(s => s.id === storeId)
  return store?.areas?.find(a => a.id === areaId)?.areaName || '-'
}
</script>

<template>
  <div class="page-container">
    <div class="bg-white rounded-lg card-shadow p-6 mb-6">
      <div class="flex items-center gap-3 mb-6">
        <RefreshRight class="w-6 h-6 text-primary-600" />
        <h2 class="text-xl font-semibold text-gray-800">跨门店调配登记</h2>
      </div>
      
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <div>
          <h3 class="text-lg font-semibold text-gray-800 mb-4 flex items-center gap-2">
            <Plus class="w-5 h-5 text-primary-600" />
            选择待调配卡座
          </h3>
          
          <div class="flex items-center gap-2 mb-4">
            <Search class="w-5 h-5 text-gray-400" />
            <input 
              v-model="searchBoothNo"
              type="text"
              placeholder="输入卡座编号搜索添加"
              class="flex-1 px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              @keyup.enter="searchBooth"
            />
            <button 
              @click="searchBooth"
              class="px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors"
            >
              添加
            </button>
          </div>
          
          <div v-if="selectedBooths.length > 0" class="space-y-2 max-h-96 overflow-y-auto">
            <div 
              v-for="booth in selectedBooths" 
              :key="booth.boothNo"
              class="flex items-center justify-between px-4 py-3 bg-gray-50 rounded-lg hover:bg-gray-100 transition-colors"
            >
              <div class="flex-1">
                <div class="flex items-center gap-2">
                  <span class="font-medium text-gray-800">{{ booth.boothNo }}</span>
                  <span class="text-sm text-gray-500">{{ booth.material }}</span>
                </div>
                <div class="text-sm text-gray-500 mt-1">
                  当前位置：{{ booth.currentStoreName }} / {{ booth.currentAreaName }}
                </div>
              </div>
              <button 
                @click="removeBooth(booth.boothNo)"
                class="p-2 text-gray-400 hover:text-red-600 hover:bg-red-50 rounded transition-colors"
              >
                <Delete class="w-4 h-4" />
              </button>
            </div>
          </div>
          
          <div v-else class="text-center py-12 text-gray-400">
            <Plus class="w-12 h-12 mx-auto mb-4 opacity-50" />
            <p>请搜索并添加待调配的卡座</p>
          </div>
        </div>
        
        <div>
          <h3 class="text-lg font-semibold text-gray-800 mb-4 flex items-center gap-2">
            <Shop class="w-5 h-5 text-primary-600" />
            目标门店信息
          </h3>
          
          <div class="space-y-4">
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">目标门店 <span class="text-red-500">*</span></label>
              <select 
                v-model="targetStoreId"
                @change="handleStoreSelect(targetStoreId!)"
                class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              >
                <option :value="undefined">请选择目标门店</option>
                <option 
                  v-for="store in filteredStores" 
                  :key="store.id" 
                  :value="store.id"
                >{{ store.storeName }}</option>
              </select>
            </div>
            
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">目标区域</label>
              <select 
                v-model="targetAreaId"
                class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              >
                <option :value="undefined">请选择目标区域</option>
                <option 
                  v-for="area in areas" 
                  :key="area.id" 
                  :value="area.id"
                >{{ area.areaName }}</option>
              </select>
            </div>
            
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">
                <Calendar class="w-4 h-4 inline mr-1" />
                调配日期
              </label>
              <input 
                v-model="transferDate"
                type="date"
                class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              />
            </div>
            
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">
                <User class="w-4 h-4 inline mr-1" />
                操作人
              </label>
              <input 
                v-model="operator"
                type="text"
                class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
                placeholder="请输入操作人"
              />
            </div>
            
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">
                <Document class="w-4 h-4 inline mr-1" />
                备注
              </label>
              <textarea 
                v-model="remark"
                rows="3"
                class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent resize-none"
                placeholder="请输入调配备注"
              ></textarea>
            </div>
          </div>
        </div>
      </div>
      
      <div class="mt-8 pt-6 border-t border-gray-200">
        <div class="flex items-center justify-between">
          <div class="flex items-center gap-4">
            <span class="text-sm text-gray-500">
              共选择 <span class="font-semibold text-primary-600">{{ selectedBoothNos.length }}</span> 个卡座
            </span>
          </div>
          <div class="flex items-center gap-3">
            <button 
              @click="router.push('/booths')"
              class="px-6 py-2 text-gray-600 hover:bg-gray-100 rounded-lg transition-colors"
            >
              取消
            </button>
            <button 
              @click="submitTransfer"
              :disabled="selectedBoothNos.length === 0 || !targetStoreId"
              :class="[
                'px-6 py-2 rounded-lg font-medium transition-colors',
                selectedBoothNos.length > 0 && targetStoreId 
                  ? 'bg-primary-600 text-white hover:bg-primary-700' 
                  : 'bg-gray-200 text-gray-400 cursor-not-allowed'
              ]"
            >
              提交调配
            </button>
          </div>
        </div>
      </div>
    </div>
    
    <div v-if="selectedBooths.length > 0" class="bg-white rounded-lg card-shadow p-6">
      <h3 class="text-lg font-semibold text-gray-800 mb-4">调配预览</h3>
      
      <div class="overflow-x-auto">
        <table class="w-full">
          <thead>
            <tr class="bg-gray-50">
              <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">卡座编号</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">材质</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">尺寸规格</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">当前门店</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">当前区域</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">目标门店</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-gray-600">目标区域</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-200">
            <tr v-for="booth in selectedBooths" :key="booth.boothNo">
              <td class="px-4 py-3 font-medium text-gray-800">{{ booth.boothNo }}</td>
              <td class="px-4 py-3 text-gray-600">{{ booth.material || '-' }}</td>
              <td class="px-4 py-3 text-gray-600">{{ booth.dimensions || '-' }}</td>
              <td class="px-4 py-3 text-gray-600">{{ booth.currentStoreName || '-' }}</td>
              <td class="px-4 py-3 text-gray-600">{{ booth.currentAreaName || '-' }}</td>
              <td class="px-4 py-3 text-primary-600 font-medium">
                {{ targetStoreId ? getStoreName(targetStoreId) : '-' }}
              </td>
              <td class="px-4 py-3 text-primary-600">
                {{ targetAreaId ? getAreaName(targetStoreId!, targetAreaId) : '-' }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
