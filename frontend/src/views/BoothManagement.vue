<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { boothApi, storeApi, handoverApi, type Booth, type Store, type Area } from '@/api'
import { boothStatusText, boothStatusClass } from '@/utils/labels'
import {
  Plus,
  Edit,
  Delete,
  Search,
  Monitor as Armchair,
  Monitor as View,
  Connection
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
const statusFilter = ref('')
const selectedBoothIds = ref<number[]>([])
const dimensions = ref<string[]>([])

// 发起交接批次弹窗
const showHandoverModal = ref(false)
const handoverTargetStoreId = ref<number | undefined>(undefined)
const handoverTargetAreas = ref<Area[]>([])
const handoverOperator = ref('admin')
const handoverRemark = ref('')
const handoverSubmitting = ref(false)

onMounted(() => {
  loadData()
})

const loadData = async () => {
  booths.value = await boothApi.getList(selectedStoreId.value, searchKeyword.value, statusFilter.value || undefined)
  stores.value = await storeApi.getAll()
  dimensions.value = await boothApi.getDimensions()
  // 剔除已经不可选的选中项（状态变化/进入批次等）
  selectedBoothIds.value = selectedBoothIds.value.filter(id => {
    const b = booths.value.find(x => x.id === id)
    return b && eligibleForHandover(b)
  })
}

const eligibleForHandover = (b: Booth) =>
  !b.inHandover && b.status === 'IN_USE'

const handleStoreChange = () => loadData()
const handleSearch = () => loadData()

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
  } catch (e) {
    ElMessage.error((e as Error).message || '操作失败')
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
  } catch (e) {
    if (e !== 'cancel' && e !== undefined && (e as Error).message) {
      ElMessage.error((e as Error).message)
    }
  }
}

const viewDetail = (boothId: number) => {
  router.push(`/booths/${boothId}`)
}

const toggleSelect = (booth: Booth) => {
  if (!eligibleForHandover(booth)) {
    ElMessage.warning(booth.inHandover ? '该卡座已在未结束交接批次中' : '仅在用且不在交接中的卡座可以发起批次')
    return
  }
  const index = selectedBoothIds.value.indexOf(booth.id)
  if (index > -1) {
    selectedBoothIds.value.splice(index, 1)
  } else {
    selectedBoothIds.value.push(booth.id)
  }
}

const selectableBooths = computed(() => booths.value.filter(eligibleForHandover))

const selectAll = () => {
  if (selectedBoothIds.value.length === selectableBooths.value.length && selectableBooths.value.length > 0) {
    selectedBoothIds.value = []
  } else {
    selectedBoothIds.value = selectableBooths.value.map(b => b.id)
  }
}

const selectedBoothObjs = computed(() =>
  selectedBoothIds.value.map(id => booths.value.find(b => b.id === id)!).filter(Boolean)
)

const selectedFromStoreId = computed(() =>
  selectedBoothObjs.value[0]?.currentStoreId
)

const sameSource = computed(() =>
  selectedBoothObjs.value.every(b => b.currentStoreId === selectedFromStoreId.value)
)

const openHandoverModal = async () => {
  if (selectedBoothIds.value.length === 0) {
    ElMessage.warning('请先选择卡座')
    return
  }
  if (!sameSource.value) {
    ElMessage.warning('同一批次只能选择同一来源门店的卡座')
    return
  }
  handoverTargetStoreId.value = undefined
  handoverTargetAreas.value = []
  handoverRemark.value = ''
  showHandoverModal.value = true
}

const onHandoverTargetChange = async (storeId: number) => {
  handoverTargetStoreId.value = storeId
  handoverTargetAreas.value = await storeApi.getAreas(storeId)
}

const submitHandover = async () => {
  if (!handoverTargetStoreId.value) {
    ElMessage.warning('请选择目标门店')
    return
  }
  if (handoverTargetStoreId.value === selectedFromStoreId.value) {
    ElMessage.warning('目标门店不能与来源门店相同')
    return
  }
  handoverSubmitting.value = true
  try {
    const batch = await handoverApi.create({
      boothIds: selectedBoothIds.value,
      toStoreId: handoverTargetStoreId.value,
      operator: handoverOperator.value,
      remark: handoverRemark.value
    })
    ElMessage.success(`批次 ${batch.batchNo} 已发出`)
    showHandoverModal.value = false
    selectedBoothIds.value = []
    router.push(`/handover/${batch.id}`)
  } catch (e) {
    ElMessage.error((e as Error).message || '发起批次失败，请刷新后重试')
    loadData()
  } finally {
    handoverSubmitting.value = false
  }
}

const filteredStores = computed(() => stores.value.filter(s => s.isDeleted === 0))
</script>

<template>
  <div class="page-container">
    <div class="bg-white rounded-lg card-shadow p-6 mb-6">
      <div class="flex items-center justify-between mb-4">
        <h2 class="text-lg font-semibold text-gray-800">卡座管理</h2>
        <div class="flex items-center gap-3">
          <button
            v-if="selectedBoothIds.length > 0"
            @click="openHandoverModal"
            class="flex items-center gap-2 px-4 py-2 bg-orange-500 text-white rounded-lg hover:bg-orange-600 transition-colors"
          >
            <Connection class="w-4 h-4" />
            发起交接批次 ({{ selectedBoothIds.length }})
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

        <select v-model="statusFilter" @change="loadData" class="px-3 py-2 border border-gray-300 rounded-lg">
          <option value="">全部状态</option>
          <option value="IN_USE">在用</option>
          <option value="MAINTENANCE">维修中</option>
          <option value="DISABLED">停用</option>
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
                :checked="selectableBooths.length > 0 && selectedBoothIds.length === selectableBooths.length"
                @change="selectAll"
                class="rounded border-gray-300 text-primary-600 focus:ring-primary-500"
              />
            </th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">卡座编号</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">材质</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">尺寸规格</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">状态</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">当前门店</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">当前区域</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">初始门店</th>
            <th class="px-6 py-3 text-left text-sm font-medium text-gray-600">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-gray-200">
          <tr
            v-for="booth in booths"
            :key="booth.id"
            class="hover:bg-gray-50"
            :class="{ 'opacity-60': !eligibleForHandover(booth) }"
          >
            <td class="px-6 py-4">
              <input
                type="checkbox"
                :checked="selectedBoothIds.includes(booth.id)"
                :disabled="!eligibleForHandover(booth)"
                @change="toggleSelect(booth)"
                class="rounded border-gray-300 text-primary-600 focus:ring-primary-500"
              />
            </td>
            <td class="px-6 py-4">
              <div class="flex items-center gap-2">
                <Armchair class="w-4 h-4 text-gray-400" />
                <button @click="viewDetail(booth.id)" class="font-medium text-gray-800 hover:text-primary-600">{{ booth.boothNo }}</button>
              </div>
              <div v-if="booth.inHandover" class="text-xs text-orange-600 mt-0.5">
                在批次 {{ booth.activeBatchNo }} 中
              </div>
            </td>
            <td class="px-6 py-4 text-gray-600">{{ booth.material || '-' }}</td>
            <td class="px-6 py-4 text-gray-600 text-sm">{{ booth.dimensions || '-' }}</td>
            <td class="px-6 py-4">
              <span :class="['px-2 py-0.5 rounded text-xs', boothStatusClass(booth.status)]">{{ boothStatusText(booth.status) }}</span>
            </td>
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

    <!-- 卡座编辑弹窗：增加状态 -->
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
            <label class="block text-sm font-medium text-gray-700 mb-1">状态</label>
            <select
              v-model="editingBooth.status"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-transparent"
            >
              <option value="IN_USE">在用</option>
              <option value="MAINTENANCE">维修中</option>
              <option value="DISABLED">停用</option>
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

    <!-- 发起交接批次弹窗 -->
    <div v-if="showHandoverModal" class="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
      <div class="bg-white rounded-lg p-6 w-full max-w-xl">
        <h3 class="text-lg font-semibold mb-4">发起交接批次</h3>
        <div class="space-y-4">
          <div class="bg-gray-50 rounded-lg p-3 text-sm text-gray-600">
            <div>来源门店：<span class="font-medium text-gray-800">{{ stores.find(s => s.id === selectedFromStoreId)?.storeName }}</span></div>
            <div class="mt-1">共 {{ selectedBoothIds.length }} 件：
              <span v-for="b in selectedBoothObjs" :key="b.id" class="inline-block mr-2">{{ b.boothNo }}</span>
            </div>
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">目标门店 <span class="text-red-500">*</span></label>
            <select
              :value="handoverTargetStoreId"
              @change="onHandoverTargetChange(Number(($event.target as HTMLSelectElement).value))"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg"
            >
              <option :value="undefined">请选择目标门店（核验接收时再逐件选择目标区域）</option>
              <option
                v-for="store in filteredStores.filter(s => s.id !== selectedFromStoreId)"
                :key="store.id"
                :value="store.id"
              >{{ store.storeName }}</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">发起人</label>
            <input v-model="handoverOperator" class="w-full px-3 py-2 border border-gray-300 rounded-lg" />
          </div>
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">备注</label>
            <textarea v-model="handoverRemark" rows="2"
              class="w-full px-3 py-2 border border-gray-300 rounded-lg resize-none"></textarea>
          </div>
          <p class="text-xs text-gray-400">
            发出后批次立即进入待接收：不能再增删卡座或修改目标门店；接收方处理任何单件之前可以整批撤回。
          </p>
        </div>
        <div class="flex justify-end gap-3 mt-6">
          <button @click="showHandoverModal = false" class="px-4 py-2 text-gray-600 hover:bg-gray-100 rounded-lg">取消</button>
          <button
            @click="submitHandover"
            :disabled="handoverSubmitting"
            class="px-4 py-2 bg-orange-500 text-white rounded-lg hover:bg-orange-600 disabled:opacity-50"
          >发出批次</button>
        </div>
      </div>
    </div>
  </div>
</template>
