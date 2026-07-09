<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { storeApi, type Store, type Area } from '@/api'
import {
  Plus,
  Edit,
  Delete,
  Folder,
  FolderOpened,
  MapLocation
} from '@element-plus/icons-vue'

const stores = ref<Store[]>([])
const expandedKeys = ref<number[]>([])
const showStoreModal = ref(false)
const showAreaModal = ref(false)
const editingStore = ref<Partial<Store>>({})
const editingArea = ref<Partial<Area>>({})
const currentStoreId = ref<number>(0)
const modalType = ref<'create' | 'edit'>('create')
const areaModalType = ref<'create' | 'edit'>('create')

onMounted(() => {
  loadStores()
})

const loadStores = async () => {
  stores.value = await storeApi.getTree()
}

const toggleExpand = (storeId: number) => {
  const index = expandedKeys.value.indexOf(storeId)
  if (index > -1) {
    expandedKeys.value.splice(index, 1)
  } else {
    expandedKeys.value.push(storeId)
  }
}

const openStoreModal = (type: 'create' | 'edit', store?: Store) => {
  modalType.value = type
  if (type === 'edit' && store) {
    editingStore.value = { ...store }
  } else {
    editingStore.value = { parentId: 0 }
  }
  showStoreModal.value = true
}

const openAreaModal = (type: 'create' | 'edit', storeId: number, area?: Area) => {
  areaModalType.value = type
  currentStoreId.value = storeId
  if (type === 'edit' && area) {
    editingArea.value = { ...area }
  } else {
    editingArea.value = {}
  }
  showAreaModal.value = true
}

const saveStore = async () => {
  if (!editingStore.value.storeName || !editingStore.value.storeCode) {
    ElMessage.warning('请填写门店名称和编码')
    return
  }
  
  try {
    if (modalType.value === 'create') {
      await storeApi.create(editingStore.value)
      ElMessage.success('创建成功')
    } else {
      await storeApi.update(editingStore.value.id!, editingStore.value)
      ElMessage.success('更新成功')
    }
    showStoreModal.value = false
    loadStores()
  } catch {
    ElMessage.error('操作失败')
  }
}

const saveArea = async () => {
  if (!editingArea.value.areaName) {
    ElMessage.warning('请填写区域名称')
    return
  }
  
  try {
    if (areaModalType.value === 'create') {
      await storeApi.createArea(currentStoreId.value, editingArea.value)
      ElMessage.success('创建成功')
    } else {
      await storeApi.updateArea(currentStoreId.value, editingArea.value.id!, editingArea.value)
      ElMessage.success('更新成功')
    }
    showAreaModal.value = false
    loadStores()
  } catch {
    ElMessage.error('操作失败')
  }
}

const deleteStore = async (storeId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除该门店吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await storeApi.delete(storeId)
    ElMessage.success('删除成功')
    loadStores()
  } catch {
    // cancelled
  }
}

const deleteArea = async (storeId: number, areaId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除该区域吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await storeApi.deleteArea(storeId, areaId)
    ElMessage.success('删除成功')
    loadStores()
  } catch {
    // cancelled
  }
}
</script>

<template>
  <div class="page-container">
    <div class="bg-white rounded-lg card-shadow p-6">
      <div class="flex items-center justify-between mb-6">
        <h2 class="text-lg font-semibold text-gray-800">门店区域管理</h2>
        <button 
          @click="openStoreModal('create')"
          class="flex items-center gap-2 px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors"
        >
          <Plus class="w-4 h-4" />
          添加门店
        </button>
      </div>
      
      <div class="space-y-2">
        <template v-for="store in stores" :key="store.id">
          <div class="border rounded-lg overflow-hidden">
            <div 
              class="flex items-center justify-between px-4 py-3 bg-gray-50 hover:bg-gray-100 cursor-pointer transition-colors"
              @click="toggleExpand(store.id)"
            >
              <div class="flex items-center gap-3">
                <component :is="expandedKeys.includes(store.id) ? FolderOpened : Folder" class="w-5 h-5 text-primary-600" />
                <div>
                  <span class="font-medium text-gray-800">{{ store.storeName }}</span>
                  <span class="ml-2 text-sm text-gray-500">({{ store.storeCode }})</span>
                </div>
              </div>
              <div class="flex items-center gap-2">
                <button 
                  @click.stop="openStoreModal('edit', store)"
                  class="p-2 text-gray-500 hover:text-primary-600 hover:bg-primary-50 rounded transition-colors"
                >
                  <Edit class="w-4 h-4" />
                </button>
                <button 
                  @click.stop="deleteStore(store.id)"
                  class="p-2 text-gray-500 hover:text-red-600 hover:bg-red-50 rounded transition-colors"
                >
                  <Delete class="w-4 h-4" />
                </button>
                <button 
                  @click.stop="openAreaModal('create', store.id)"
                  class="flex items-center gap-1 px-2 py-1 text-sm bg-green-50 text-green-600 rounded hover:bg-green-100 transition-colors"
                >
                  <Plus class="w-3 h-3" />
                  添加区域
                </button>
              </div>
            </div>
            
            <div v-if="expandedKeys.includes(store.id)" class="px-4 py-3 bg-white border-t">
              <div v-if="store.address" class="text-sm text-gray-600 mb-3">
                地址：{{ store.address }}
              </div>
              
              <div v-if="store.children && store.children.length > 0" class="ml-6 space-y-2">
                <div 
                  v-for="child in store.children" 
                  :key="child.id"
                  class="border rounded-lg overflow-hidden"
                >
                  <div 
                    class="flex items-center justify-between px-4 py-2 bg-gray-50 hover:bg-gray-100 cursor-pointer"
                    @click="toggleExpand(child.id)"
                  >
                    <div class="flex items-center gap-3">
                      <component :is="expandedKeys.includes(child.id) ? FolderOpened : Folder" class="w-4 h-4 text-primary-500" />
                      <span class="text-gray-800">{{ child.storeName }}</span>
                      <span class="text-sm text-gray-500">({{ child.storeCode }})</span>
                    </div>
                    <div class="flex items-center gap-2">
                      <button 
                        @click.stop="openStoreModal('edit', child)"
                        class="p-1.5 text-gray-500 hover:text-primary-600 rounded transition-colors"
                      >
                        <Edit class="w-3.5 h-3.5" />
                      </button>
                      <button 
                        @click.stop="deleteStore(child.id)"
                        class="p-1.5 text-gray-500 hover:text-red-600 rounded transition-colors"
                      >
                        <Delete class="w-3.5 h-3.5" />
                      </button>
                      <button 
                        @click.stop="openAreaModal('create', child.id)"
                        class="flex items-center gap-1 px-2 py-0.5 text-xs bg-green-50 text-green-600 rounded"
                      >
                        <Plus class="w-3 h-3" />
                        添加区域
                      </button>
                    </div>
                  </div>
                  
                  <div v-if="expandedKeys.includes(child.id)" class="px-4 py-2 bg-white border-t">
                    <div v-if="child.address" class="text-sm text-gray-600 mb-2">
                      地址：{{ child.address }}
                    </div>
                    
                    <div v-if="child.areas && child.areas.length > 0" class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-2">
                      <div 
                        v-for="area in child.areas" 
                        :key="area.id"
                        class="flex items-center justify-between px-3 py-2 bg-gray-50 rounded-lg"
                      >
                        <div class="flex items-center gap-2">
                          <MapLocation class="w-3 h-3 text-gray-400" />
                          <span class="text-sm text-gray-700">{{ area.areaName }}</span>
                          <span v-if="area.areaCode" class="text-xs text-gray-400">({{ area.areaCode }})</span>
                        </div>
                        <div class="flex items-center gap-1">
                          <button 
                            @click="openAreaModal('edit', child.id, area)"
                            class="p-1 text-gray-400 hover:text-primary-600"
                          >
                            <Edit class="w-3 h-3" />
                          </button>
                          <button 
                            @click="deleteArea(child.id, area.id)"
                            class="p-1 text-gray-400 hover:text-red-600"
                          >
                            <Delete class="w-3 h-3" />
                          </button>
                        </div>
                      </div>
                    </div>
                    <div v-else class="text-sm text-gray-400">暂无区域</div>
                  </div>
                </div>
              </div>
              
              <div v-if="store.areas && store.areas.length > 0" class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-2">
                <div 
                  v-for="area in store.areas" 
                  :key="area.id"
                  class="flex items-center justify-between px-3 py-2 bg-gray-50 rounded-lg"
                >
                  <div class="flex items-center gap-2">
                    <MapLocation class="w-3 h-3 text-gray-400" />
                    <span class="text-sm text-gray-700">{{ area.areaName }}</span>
                    <span v-if="area.areaCode" class="text-xs text-gray-400">({{ area.areaCode }})</span>
                  </div>
                  <div class="flex items-center gap-1">
                    <button 
                      @click="openAreaModal('edit', store.id, area)"
                      class="p-1 text-gray-400 hover:text-primary-600"
                    >
                      <Edit class="w-3 h-3" />
                    </button>
                    <button 
                      @click="deleteArea(store.id, area.id)"
                      class="p-1 text-gray-400 hover:text-red-600"
                    >
                      <Delete class="w-3 h-3" />
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </template>
      </div>
    </div>
    
    <div v-if="showStoreModal" class="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
      <div class="bg-white rounded-lg p-6 w-full max-w-md">
        <h3 class="text-lg font-semibold mb-4">{{ modalType === 'create' ? '添加门店' : '编辑门店' }}</h3>
        <div class="space-y-4">
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">门店名称</label>
            <input 
              v-model="editingStore.storeName"
              type="text"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              placeholder="请输入门店名称"
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">门店编码</label>
            <input 
              v-model="editingStore.storeCode"
              type="text"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              placeholder="请输入门店编码"
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">地址</label>
            <input 
              v-model="editingStore.address"
              type="text"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              placeholder="请输入地址"
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">上级门店</label>
            <select 
              v-model="editingStore.parentId"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            >
              <option :value="0">无（顶级门店）</option>
              <option 
                v-for="store in stores" 
                :key="store.id" 
                :value="store.id"
              >{{ store.storeName }}</option>
            </select>
          </div>
        </div>
        <div class="flex justify-end gap-3 mt-6">
          <button 
            @click="showStoreModal = false"
            class="px-4 py-2 text-gray-600 hover:bg-gray-100 rounded-lg transition-colors"
          >
            取消
          </button>
          <button 
            @click="saveStore"
            class="px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors"
          >
            保存
          </button>
        </div>
      </div>
    </div>
    
    <div v-if="showAreaModal" class="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
      <div class="bg-white rounded-lg p-6 w-full max-w-md">
        <h3 class="text-lg font-semibold mb-4">{{ areaModalType === 'create' ? '添加区域' : '编辑区域' }}</h3>
        <div class="space-y-4">
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">区域名称</label>
            <input 
              v-model="editingArea.areaName"
              type="text"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              placeholder="请输入区域名称"
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">区域编码</label>
            <input 
              v-model="editingArea.areaCode"
              type="text"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
              placeholder="请输入区域编码"
            />
          </div>
        </div>
        <div class="flex justify-end gap-3 mt-6">
          <button 
            @click="showAreaModal = false"
            class="px-4 py-2 text-gray-600 hover:bg-gray-100 rounded-lg transition-colors"
          >
            取消
          </button>
          <button 
            @click="saveArea"
            class="px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 transition-colors"
          >
            保存
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
