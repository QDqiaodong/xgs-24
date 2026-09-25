<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  handoverApi,
  boothApi,
  storeApi,
  boothStatusText,
  type Booth,
  type Store
} from '@/api'
import { ArrowLeft, Shop, Delete, Box, User, Document } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const booths = ref<Booth[]>([])
const stores = ref<Store[]>([])
const toStoreId = ref<number | undefined>(undefined)
const remark = ref('')
const operator = ref('admin')
const submitting = ref(false)

onMounted(async () => {
  stores.value = await storeApi.getAll()
  const nos = route.query.boothNos
  if (nos) {
    const list = (nos as string).split(',').filter(Boolean)
    const loaded: Booth[] = []
    for (const no of [...new Set(list)]) {
      try {
        loaded.push(await boothApi.getByNo(no))
      } catch {
        // ignore 已删除/不存在
      }
    }
    booths.value = loaded
  }
})

const filteredStores = computed(() => stores.value.filter(s => s.isDeleted === 0))
const getStoreName = (id?: number | null) =>
  filteredStores.value.find(s => s.id === id)?.storeName || '-'

const sourceStoreId = computed(() => booths.value[0]?.currentStoreId)
const sourceStoreName = computed(() => getStoreName(sourceStoreId.value))

// 前端预选阶段的即时提示，最终以后端事务校验为准
const boothWarning = (b: Booth): string => {
  if (b.activeBatchId) return `已属于未结束批次${b.activeBatchNo ? '：' + b.activeBatchNo : ''}`
  if (b.status === 'UNDER_REPAIR') return '维修中，不能加入'
  if (b.status === 'DEACTIVATED') return '已停用，不能加入'
  if (sourceStoreId.value && b.currentStoreId !== sourceStoreId.value) return '与其他卡座不在同一来源门店'
  return ''
}

const removeBooth = (no: string) => {
  booths.value = booths.value.filter(b => b.boothNo !== no)
}

const submit = async () => {
  if (booths.value.length === 0) {
    ElMessage.warning('请至少选择一件卡座')
    return
  }
  const invalid = booths.value.map(boothWarning).find(Boolean)
  if (invalid) {
    ElMessage.warning(invalid)
    return
  }
  if (!toStoreId.value) {
    ElMessage.warning('请选择目标门店')
    return
  }
  if (toStoreId.value === sourceStoreId.value) {
    ElMessage.warning('目标门店不能与来源门店相同')
    return
  }

  submitting.value = true
  try {
    const batch = await handoverApi.create({
      boothNos: booths.value.map(b => b.boothNo),
      toStoreId: toStoreId.value,
      remark: remark.value,
      operator: operator.value
    })
    ElMessage.success('批次已创建，可在批次详情中发出')
    router.replace(`/handover/${batch.id}`)
  } catch (e: any) {
    ElMessage.error(e.message || '批次创建失败，请刷新卡座列表后重试')
  } finally {
    submitting.value = false
  }
}

const statusTagClass = (s?: string) => {
  switch (s) {
    case 'UNDER_REPAIR': return 'bg-orange-100 text-orange-700'
    case 'DEACTIVATED': return 'bg-gray-200 text-gray-600'
    default: return 'bg-green-100 text-green-700'
  }
}
</script>

<template>
  <div class="page-container">
    <div class="bg-white rounded-lg card-shadow p-6">
      <div class="flex items-center gap-3 mb-6">
        <button @click="router.push('/booths')" class="text-gray-500 hover:text-gray-800">
          <ArrowLeft class="w-5 h-5" />
        </button>
        <Box class="w-6 h-6 text-primary-600" />
        <h2 class="text-xl font-semibold text-gray-800">发起交接批次</h2>
      </div>

      <div class="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <!-- 卡座清单（含发起时快照） -->
        <div>
          <h3 class="text-lg font-semibold text-gray-800 mb-3">
            待交接卡座（{{ booths.length }}）
          </h3>
          <p class="text-sm text-gray-500 mb-3">
            发起时会为每件卡座保存来源门店、来源区域与状态快照。
          </p>
          <div v-if="booths.length > 0" class="space-y-2 max-h-[460px] overflow-y-auto pr-1">
            <div
              v-for="b in booths"
              :key="b.boothNo"
              class="flex items-center justify-between px-4 py-3 rounded-lg"
              :class="boothWarning(b) ? 'bg-red-50 border border-red-200' : 'bg-gray-50'"
            >
              <div class="flex-1">
                <div class="flex items-center gap-2">
                  <span class="font-medium text-gray-800">{{ b.boothNo }}</span>
                  <span class="px-1.5 py-0.5 rounded text-xs" :class="statusTagClass(b.status)">
                    {{ boothStatusText(b.status) }}
                  </span>
                </div>
                <div class="text-sm text-gray-500 mt-1">
                  来源快照：{{ b.currentStoreName }} / {{ b.currentAreaName || '未分区' }}
                </div>
                <div v-if="boothWarning(b)" class="text-xs text-red-600 mt-1">
                  ⚠ {{ boothWarning(b) }}
                </div>
              </div>
              <button
                @click="removeBooth(b.boothNo)"
                class="p-2 text-gray-400 hover:text-red-600 hover:bg-red-50 rounded"
              >
                <Delete class="w-4 h-4" />
              </button>
            </div>
          </div>
          <div v-else class="text-center py-12 text-gray-400 border border-dashed rounded-lg">
            请先在卡座列表勾选卡座
            <button @click="router.push('/booths')"
              class="block mx-auto mt-3 text-primary-600 text-sm hover:underline">
              去卡座列表选择
            </button>
          </div>
        </div>

        <!-- 批次信息 -->
        <div>
          <h3 class="text-lg font-semibold text-gray-800 mb-3 flex items-center gap-2">
            <Shop class="w-5 h-5 text-primary-600" /> 批次信息
          </h3>
          <div class="space-y-4">
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">来源门店（自动取卡座当前门店）</label>
              <div class="w-full px-3 py-2 bg-gray-100 rounded-lg text-gray-700">
                {{ sourceStoreName }}
              </div>
            </div>
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">
                目标门店 <span class="text-red-500">*</span>
              </label>
              <select v-model="toStoreId"
                class="w-full px-3 py-2 border border-gray-300 rounded-lg">
                <option :value="undefined">请选择目标门店（发出后不可修改）</option>
                <option v-for="s in filteredStores.filter(s => s.id !== sourceStoreId)"
                  :key="s.id" :value="s.id">{{ s.storeName }}</option>
              </select>
              <p class="text-xs text-gray-400 mt-1">
                每件卡座接收时由接收方在目标门店下单独选择目标区域。
              </p>
            </div>
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1 flex items-center gap-1">
                <User class="w-4 h-4" /> 操作人
              </label>
              <input v-model="operator" type="text"
                class="w-full px-3 py-2 border border-gray-300 rounded-lg" placeholder="发起人" />
            </div>
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1 flex items-center gap-1">
                <Document class="w-4 h-4" /> 备注
              </label>
              <textarea v-model="remark" rows="3" maxlength="500"
                class="w-full px-3 py-2 border border-gray-300 rounded-lg resize-none"
                placeholder="整批备注（可选）"></textarea>
            </div>
          </div>
        </div>
      </div>

      <div class="mt-8 pt-6 border-t border-gray-200 flex items-center justify-between">
        <span class="text-sm text-gray-500">
          共 <span class="font-semibold text-primary-600">{{ booths.length }}</span> 件卡座
        </span>
        <div class="flex gap-3">
          <button @click="router.push('/booths')"
            class="px-6 py-2 text-gray-600 hover:bg-gray-100 rounded-lg">取消</button>
          <button @click="submit" :disabled="submitting || booths.length === 0"
            :class="[
              'px-6 py-2 rounded-lg font-medium',
              !submitting && booths.length > 0
                ? 'bg-primary-600 text-white hover:bg-primary-700'
                : 'bg-gray-200 text-gray-400 cursor-not-allowed'
            ]">
            {{ submitting ? '创建中…' : '创建交接批次' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
