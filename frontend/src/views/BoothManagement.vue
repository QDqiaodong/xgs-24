<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { boothApi, storeApi, boothStatusText, type Booth, type Store, type Area } from '@/api'
import {
  Plus,
  Edit,
  Delete,
  Search,
  Monitor as Armchair,
  Monitor as View,
  Box
} from '@element-plus/icons-vue'

const router = useRouter()
const booths = ref<Booth[]>([])
const stores = ref<Store[]>([])
const areas = ref<Area[]>([])
const showModal = ref(false)
const editingBooth = ref<Partial<Booth>>({})
const modalType = ref<'create' | 'edit'>('create')
const selectedStoreId = ref<number | undefined>(undefined)
const searchKeyword = ref('')
const selectedBoothNos = ref<string[]>([])
const dimensions = ref<string[]>([])

onMounted(() => {
  loadData()
})

const loadData = async () => {
  booths.value = await boothApi.getList(selectedStoreId.value, searchKeyword.value)
  stores.value = await storeApi.getAll()
  dimensions.value = await boothApi.getDimensions()
}

const handleStoreChange = () => {
  loadData()
}

const handleSearch = () => {
  loadData()
}

const openModal = (type: 'create' | 'edit', booth?: Booth) => {
  modalType.value = type
  if (type === 'edit' && booth) {
    editingBooth.value = { ...booth }
    loadAreas(booth.currentStoreId)
  } else {
    editingBooth.value = { status: 'IN_USE' }
    areas.value = []
  }
  showModal.value = true
}

const loadAreas = async (storeId: number) => {
  areas.value = await storeApi.getAreas(storeId)
}

const handleStoreSelect = (storeId: number) => {
  editingBooth.value.currentStoreId = storeId
  editingBooth.value.currentAreaId = undefined
  loadAreas(storeId)
}

const saveBooth = async () => {
  if (!editingBooth.value.boothNo || !editingBooth.value.currentStoreId) {
    ElMessage.warning('请填写卡座编号和选择门店')
    return
  }
  
  try {
    if (modalType.value === 'create') {
      await boothApi.create(editingBooth.value)
      ElMessage.success('创建成功')
    } else {
      await boothApi.update(editingBooth.value.id!, editingBooth.value)
      ElMessage.success('更新成功')
    }
    showModal.value = false
    loadData()
  } catch {
    ElMessage.error('操作失败')
  }
}

const deleteBooth = async (boothId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除该卡座吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await boothApi.delete(boothId)
    ElMessage.success('删除成功')
    loadData()
  } catch {
    // cancelled
  }
}

const viewDetail = (boothId: number) => {
  router.push(`/booths/${boothId}`)
}

const toggleSelect = (boothNo: string) => {
  const index = selectedBoothNos.value.indexOf(boothNo)
  if (index > -1) {
    selectedBoothNos.value.splice(index, 1)
  } else {
    selectedBoothNos.value.push(boothNo)
  }
}

const selectAll = () => {
  if (selectedBoothNos.value.length === booths.value.length) {
    selectedBoothNos.value = []
  } else {
    selectedBoothNos.value = booths.value.map(b => b.boothNo)
  }
}

const batchTransfer = () => {
  if (selectedBoothNos.value.length === 0) {
    ElMessage.warning('请先选择卡座')
    return
  }
  router.push({
    path: '/transfer',
    query: { boothNos: selectedBoothNos.value.join(',') }
  })
}

const createHandoverBatch = () => {
  if (selectedBoothNos.value.length === 0) {
    ElMessage.warning('请先勾选要组成批次的卡座')
    return
  }
  router.push({
    path: '/handover/create',
    query: { boothNos: selectedBoothNos.value.join(',') }
  })
}

const boothStatusClass = (b: Booth) => {
  switch (b.status) {
    case 'UNDER_REPAIR': return 'bg-orange-100 text-orange-700'
    case 'DEACTIVATED': return 'bg-gray-200 text-gray-600'
    default: return 'bg-green-100 text-green-700'
  }
}

const filteredStores = computed(() => {
  return stores.value.filter(s => s.isDeleted === 0)
})


</script>

<template>
  <div class="page-container">
    <div class="bg-white rounded-lg card-shadow p-6 mb-6">
      <div class="flex items-center justify-between mb-4">
        <h2 class="text-lg font-semibold text-gray-800">卡座管理</h2>
        <div class="flex items-center gap-3">
          <button
            v-if="selectedBoothNos.length > 0"
            @click="batchTransfer"
            class="flex items-center gap-2 px-4 py-2 bg-orange-500 text-white rounded-lg hover:bg-orange-600 transition-colors"
          >
            <Plus class="w-4 h-4" />
            单件调配 ({{ selectedBoothNos.length }})
          </button>
          <button
            v-if="selectedBoothNos.length > 0"
            @click="createHandoverBatch"
            class="flex items-center gap-2 px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors"
          >
            <Box class="w-4 h-4" />
            发起交接批次 ({{ selectedBoothNos.length }})
          </button>
          <button
            @click="openModal('create')"
            class="flex items-center gap-2 px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors"
          >
            <Plus class="w-4 h-4" />
            添加卡座
          </button>
        </div>
      </div>
      
      <div class="flex flex-col md:flex-row gap-4">
        <select 
          v-model="selectedStoreId"
          @change="handleStoreChange"
          class="flex-1 md:w-48 px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
        >
          <option :value="undefined">全部门店</option>
          <option 
            v-for="store in filteredStores" 
            :key="store.id" 
            :value="store.id"
          >{{ store.storeName }}</option>
        </select>
        
        <div class="flex items-center gap-2 flex-1">
          <Search class="w-5 h-5 text-gray-400" />
          <input 
            v-model="searchKeyword"
            type="text"
            placeholder="搜索卡座编号或材质"
            class="flex-1 px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            @keyup.enter="handleSearch"
          />
          <button 
            @click="handleSearch"
            class="px-4 py-2 bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 transition-colors"
          >
            搜索
          </button>
        </div>
      </div>
    </div>
    
    <div class="bg-white rounded-lg card-shadow overflow-hidden">
      <table class="w-full">
        <thead>
          <tr class="bg-gray-50">
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600 w-12">
              <input 
                type="checkbox"
                :checked="selectedBoothNos.length === booths.length && booths.length > 0"
                @change="selectAll"
                class="rounded border-gray-300 text-primary-600 focus:ring-primary-500"
              />
            </th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">卡座编号</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">状态</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">材质</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">尺寸规格</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">当前门店</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">当前区域</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">初始门店</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-gray-200">
          <tr v-for="booth in booths" :key="booth.id"
              :class="['hover:bg-gray-50', booth.activeBatchId ? 'bg-orange-50/40' : '']">
            <td class="px-6 py-4">
              <input
                type="checkbox"
                :checked="selectedBoothNos.includes(booth.boothNo)"
                :disabled="!!booth.activeBatchId || booth.status === 'UNDER_REPAIR' || booth.status === 'DEACTIVATED'"
                @change="toggleSelect(booth.boothNo)"
                class="rounded border-gray-300 text-primary-600 focus:ring-primary-500 disabled:opacity-40"
              />
            </td>
            <td class="px-6 py-4">
              <div class="flex items-center gap-2">
                <Armchair class="w-4 h-4 text-gray-400" />
                <span class="font-medium text-gray-800">{{ booth.boothNo }}</span>
              </div>
              <button
                v-if="booth.activeBatchId"
                @click="router.push(`/handover/${booth.activeBatchId}`)"
                class="mt-1 inline-flex items-center gap-1 text-xs text-orange-600 hover:underline"
                :title="'属于未结束批次：' + (booth.activeBatchNo || '')"
              >
                <Box class="w-3 h-3" />
                {{ booth.activeBatchNo || '批次中' }}
              </button>
            </td>
            <td class="px-6 py-4">
              <span class="px-2 py-0.5 rounded text-xs" :class="boothStatusClass(booth)">
                {{ boothStatusText(booth.status) }}
              </span>
            </td>
            <td class="px-6 py-4 text-gray-600">{{ booth.material || '-' }}</td>
            <td class="px-6 py-4 text-gray-600 text-sm">{{ booth.dimensions || '-' }}</td>
            <td class="px-6 py-4 text-gray-600">{{ booth.currentStoreName || '-' }}</td>
            <td class="px-6 py-4 text-gray-600">{{ booth.currentAreaName || '-' }}</td>
            <td class="px-6 py-4 text-gray-600">{{ booth.initialStoreName || '-' }}</td>
            <td class="px-6 py-4">
              <div class="flex items-center gap-2">
                <button 
                  @click="viewDetail(booth.id)"
                  class="p-2 text-gray-400 hover:text-primary-600 hover:bg-primary-50 rounded transition-colors"
                  title="查看详情"
                >
                  <View class="w-4 h-4" />
                </button>
                <button 
                  @click="openModal('edit', booth)"
                  class="p-2 text-gray-400 hover:text-primary-600 hover:bg-primary-50 rounded transition-colors"
                  title="编辑"
                >
                  <Edit class="w-4 h-4" />
                </button>
                <button 
                  @click="deleteBooth(booth.id)"
                  class="p-2 text-gray-400 hover:text-red-600 hover:bg-red-50 rounded transition-colors"
                  title="删除"
                >
                  <Delete class="w-4 h-4" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      
      <div v-if="booths.length === 0" class="py-12 text-center text-gray-400">
        暂无数据
      </div>
    </div>
    
    <div v-if="showModal" class="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
      <div class="bg-white rounded-lg p-6 w-full max-w-lg max-h-[90vh] overflow-y-auto">
        <h3 class="text-lg font-semibold mb-4">{{ modalType === 'create' ? '添加卡座' : '编辑卡座' }}</h3>
        <div class="space-y-4">
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">卡座编号</label>
            <input 
              v-model="editingBooth.boothNo"
              type="text"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              placeholder="请输入卡座编号"
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">材质</label>
            <input
              v-model="editingBooth.material"
              type="text"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              placeholder="请输入材质"
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">卡座状态</label>
            <select
              v-model="editingBooth.status"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            >
              <option value="IN_USE">在用</option>
              <option value="UNDER_REPAIR">维修中</option>
              <option value="DEACTIVATED">已停用</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">尺寸规格</label>
            <select 
              v-model="editingBooth.dimensions"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            >
              <option value="">请选择尺寸规格</option>
              <option v-for="dim in dimensions" :key="dim" :value="dim">{{ dim }}</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">当前门店</label>
            <select 
              v-model="editingBooth.currentStoreId"
              @change="handleStoreSelect(editingBooth.currentStoreId!)"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            >
              <option :value="undefined">请选择门店</option>
              <option 
                v-for="store in filteredStores" 
                :key="store.id" 
                :value="store.id"
              >{{ store.storeName }}</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">当前区域</label>
            <select 
              v-model="editingBooth.currentAreaId"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            >
              <option :value="undefined">请选择区域</option>
              <option 
                v-for="area in areas" 
                :key="area.id" 
                :value="area.id"
              >{{ area.areaName }}</option>
            </select>
          </div>
        </div>
        <div class="flex justify-end gap-3 mt-6">
          <button 
            @click="showModal = false"
            class="px-4 py-2 text-gray-600 hover:bg-gray-100 rounded-lg transition-colors"
          >
            取消
          </button>
          <button 
            @click="saveBooth"
            class="px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors"
          >
            保存
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
