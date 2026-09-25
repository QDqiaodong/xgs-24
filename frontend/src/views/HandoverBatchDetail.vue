<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  handoverApi, storeApi,
  type HandoverBatch, type HandoverBatchItem, type Area, type Store
} from '@/api'
import {
  ArrowLeft, RefreshLeft, RefreshRight, Shop, CircleCheck, CircleClose, Warning
} from '@element-plus/icons-vue'
import { batchStatusClass, batchStatusText, itemStatusClass, itemStatusText, resultText } from '@/utils/labels'

const route = useRoute()
const router = useRouter()
const batchId = Number(route.params.id)

const batch = ref<HandoverBatch | null>(null)
const stores = ref<Store[]>([])
const targetAreas = ref<Area[]>([])
const operator = ref('admin')
const failedItemIds = ref<Set<number>>(new Set())

// 每件当前填写中的核验表单
const forms = ref<Record<number, {
  action: '' | 'ACCEPT' | 'REJECT'
  targetAreaId?: number
  rejectReason: string
  submitting: boolean
}>>({})

const pendingItems = computed(() => batch.value?.items?.filter(i => i.itemStatus === 'PENDING') ?? [])

const load = async (silent = false) => {
  try {
    batch.value = await handoverApi.detail(batchId)
    if (!silent && batch.value) {
      targetAreas.value = await storeApi.getAreas(batch.value.toStoreId)
    }
    for (const it of pendingItems.value) {
      if (!forms.value[it.id]) {
        forms.value[it.id] = { action: '', rejectReason: '', submitting: false }
      }
    }
  } catch (e) {
    ElMessage.error((e as Error).message || '加载批次失败')
  }
}

const storeName = (id?: number) =>
  stores.value.find(s => s.id === id)?.storeName || '-'

onMounted(async () => {
  stores.value = await storeApi.getAll()
  await load()
})

const startAction = (item: HandoverBatchItem, action: 'ACCEPT' | 'REJECT') => {
  forms.value[item.id] = {
    action,
    targetAreaId: action === 'ACCEPT' ? targetAreas.value[0]?.id : undefined,
    rejectReason: '',
    submitting: false
  }
}

const submitVerify = async (item: HandoverBatchItem) => {
  const f = forms.value[item.id]
  if (!f || f.submitting) return
  if (f.action === 'ACCEPT' && !f.targetAreaId) {
    ElMessage.warning('确认接收时必须选择目标区域')
    return
  }
  if (f.action === 'REJECT' && !f.rejectReason.trim()) {
    ElMessage.warning('拒收时必须填写原因')
    return
  }

  f.submitting = true
  failedItemIds.value.delete(item.id)
  try {
    const res = await handoverApi.verify(batchId, {
      itemId: item.id,
      result: f.action === 'ACCEPT' ? 'ACCEPTED' : 'REJECTED',
      targetAreaId: f.action === 'ACCEPT' ? f.targetAreaId : undefined,
      rejectReason: f.action === 'REJECT' ? f.rejectReason.trim() : undefined,
      operator: operator.value
    })
    ElMessage.success(res.closed ? `核验成功，批次已收口：${resultText(res.batch.result)}` : '核验成功')
    batch.value = res.batch
    delete forms.value[item.id]
    // 静默补全名称等展示字段
    await load(true)
  } catch (e) {
    const err = e as Error & { conflict?: boolean }
    if (err.conflict) {
      // 并发冲突：明确提示并刷新到最新结果
      ElMessage.error(`核验冲突：${err.message}`)
      await load()
    } else {
      // 仅本件失败：标红该单件，其他已处理结果保持不变
      failedItemIds.value.add(item.id)
      ElMessage.error(`单件核验失败：${err.message}。其他单件结果不受影响`)
      await load(true)
    }
  } finally {
    if (forms.value[item.id]) forms.value[item.id].submitting = false
  }
}

const revoke = async () => {
  try {
    await ElMessageBox.confirm(
      '撤回后该批次将作废，所有卡座恢复到发起前的门店、区域和状态。确定撤回？',
      '整批撤回',
      { confirmButtonText: '确定撤回', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await handoverApi.revoke(batchId, operator.value)
    ElMessage.success('批次已撤回，卡座已恢复到发起前状态')
    await load()
  } catch (e) {
    const err = e as Error & { conflict?: boolean }
    ElMessage.error(err.conflict ? `撤回冲突：${err.message}，请刷新查看最新结果` : (err.message || '撤回失败'))
    await load()
  }
}

const fmt = (t?: string) => t ? t.replace('T', ' ').slice(0, 19) : '-'
</script>

<template>
  <div class="page-container" v-if="batch">
    <div class="flex items-center gap-4 mb-6">
      <button @click="router.push('/handover')" class="flex items-center gap-2 text-gray-600 hover:text-gray-800">
        <ArrowLeft class="w-5 h-5" /> 返回批次列表
      </button>
    </div>

    <!-- 批次头部 -->
    <div class="bg-white rounded-lg card-shadow p-6 mb-6">
      <div class="flex flex-wrap items-start justify-between gap-4">
        <div>
          <div class="flex items-center gap-3 mb-2">
            <h2 class="text-xl font-semibold text-gray-800">{{ batch.batchNo }}</h2>
            <span :class="['px-2 py-1 rounded text-sm', batchStatusClass(batch.status)]">
              {{ batchStatusText(batch.status) }}
            </span>
            <span v-if="batch.result" class="px-2 py-1 rounded text-sm bg-primary-100 text-primary-700">
              {{ resultText(batch.result) }}
            </span>
          </div>
          <div class="flex items-center gap-3 text-gray-600">
            <span>{{ batch.fromStoreName }}</span>
            <RefreshRight class="w-4 h-4 text-primary-500" />
            <span>{{ batch.toStoreName }}</span>
          </div>
        </div>
        <div class="text-right text-sm text-gray-500 space-y-1">
          <div>发起人：{{ batch.dispatchOperator || '-' }}，发出时间：{{ fmt(batch.dispatchedAt) }}</div>
          <div v-if="batch.closedAt">收口时间：{{ fmt(batch.closedAt) }}</div>
          <div v-if="batch.revokedAt">撤回：{{ batch.revokeOperator }} / {{ fmt(batch.revokedAt) }}</div>
        </div>
      </div>

      <div class="grid grid-cols-2 md:grid-cols-5 gap-4 mt-5">
        <div class="bg-gray-50 rounded-lg p-3 text-center">
          <div class="text-2xl font-bold text-gray-800">{{ batch.totalCount }}</div>
          <div class="text-xs text-gray-500 mt-1">总件数</div>
        </div>
        <div class="bg-orange-50 rounded-lg p-3 text-center">
          <div class="text-2xl font-bold text-orange-600">{{ batch.totalCount - batch.processedCount }}</div>
          <div class="text-xs text-gray-500 mt-1">待核验</div>
        </div>
        <div class="bg-blue-50 rounded-lg p-3 text-center">
          <div class="text-2xl font-bold text-blue-600">{{ batch.processedCount }}</div>
          <div class="text-xs text-gray-500 mt-1">已处理</div>
        </div>
        <div class="bg-green-50 rounded-lg p-3 text-center">
          <div class="text-2xl font-bold text-green-600">{{ batch.acceptedCount }}</div>
          <div class="text-xs text-gray-500 mt-1">已接收</div>
        </div>
        <div class="bg-red-50 rounded-lg p-3 text-center">
          <div class="text-2xl font-bold text-red-600">{{ batch.rejectedCount }}</div>
          <div class="text-xs text-gray-500 mt-1">已拒收</div>
        </div>
      </div>

      <div class="flex items-center justify-between mt-5 pt-4 border-t border-gray-100">
        <div class="flex items-center gap-2 text-sm text-gray-600">
          <Shop class="w-4 h-4 text-gray-400" />
          操作人：
          <input v-model="operator" class="px-2 py-1 border border-gray-300 rounded w-32" placeholder="操作人" />
        </div>
        <button
          v-if="batch.status === 'PENDING' && batch.processedCount === 0"
          @click="revoke"
          class="flex items-center gap-2 px-4 py-2 border border-red-300 text-red-600 rounded-lg hover:bg-red-50"
        >
          <RefreshLeft class="w-4 h-4" /> 整批撤回
        </button>
        <span v-else-if="batch.status === 'PENDING'" class="text-sm text-gray-400">
          已有单件完成核验，不能整批撤回
        </span>
      </div>
    </div>

    <!-- 冲突/失败提示条 -->
    <div v-if="failedItemIds.size > 0" class="mb-4 px-4 py-3 bg-red-50 border border-red-200 text-red-700 rounded-lg flex items-center gap-2">
      <Warning class="w-5 h-5" />
      有 {{ failedItemIds.size }} 件核验失败（已标红），此前已确认的结果保持不变，可修正后重新提交该件。
    </div>

    <!-- 单件列表 -->
    <div class="space-y-4">
      <div
        v-for="item in batch.items"
        :key="item.id"
        :class="[
          'bg-white rounded-lg card-shadow p-5 border-2',
          failedItemIds.has(item.id) ? 'border-red-400' : 'border-transparent'
        ]"
      >
        <div class="flex flex-wrap items-start justify-between gap-4">
          <!-- 卡座与快照信息 -->
          <div class="min-w-64">
            <div class="flex items-center gap-2 mb-1">
              <span class="font-semibold text-gray-800">{{ item.boothNo }}</span>
              <span :class="['px-2 py-0.5 rounded text-xs', itemStatusClass(item.itemStatus)]">
                {{ itemStatusText(item.itemStatus) }}
              </span>
              <span v-if="failedItemIds.has(item.id)" class="px-2 py-0.5 rounded text-xs bg-red-100 text-red-700">提交失败</span>
            </div>
            <div class="text-sm text-gray-500">
              {{ item.material || '-' }} / {{ item.dimensions || '-' }}
            </div>
            <div class="text-sm text-gray-500 mt-1">
              发起快照：{{ item.snapshotStoreName || storeName(item.snapshotStoreId) }}
              / {{ item.snapshotAreaName || '未分区' }} / 状态 {{ item.snapshotStatus === 'IN_USE' ? '在用' : item.snapshotStatus }}
            </div>
          </div>

          <!-- 最终去向 + 时间/操作人 -->
          <div class="text-sm text-gray-600 min-w-56">
            <template v-if="item.itemStatus !== 'PENDING'">
              <div class="flex items-center gap-2">
                <CircleCheck v-if="item.itemStatus === 'ACCEPTED'" class="w-4 h-4 text-green-600" />
                <CircleClose v-else class="w-4 h-4 text-red-600" />
                <span>
                  最终去向：{{ item.finalStoreName }} / {{ item.finalAreaName || '未分区' }}
                </span>
              </div>
              <div v-if="item.itemStatus === 'REJECTED'" class="text-red-600 mt-1">拒收原因：{{ item.rejectReason }}</div>
              <div class="text-gray-400 mt-1">
                核验人：{{ item.verifyOperator }} / {{ fmt(item.verifiedAt) }}
              </div>
            </template>
            <div v-else class="text-gray-400">待接收门店核验</div>
          </div>
        </div>

        <!-- 核验操作区（仅待核验 + 批次待接收） -->
        <div v-if="item.itemStatus === 'PENDING' && batch.status === 'PENDING'" class="mt-4 pt-4 border-t border-gray-100">
          <template v-if="!forms[item.id]?.action">
            <div class="flex items-center gap-3">
              <button
                @click="startAction(item, 'ACCEPT')"
                class="flex items-center gap-2 px-4 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700"
              >
                <CircleCheck class="w-4 h-4" /> 确认接收
              </button>
              <button
                @click="startAction(item, 'REJECT')"
                class="flex items-center gap-2 px-4 py-2 border border-red-300 text-red-600 rounded-lg hover:bg-red-50"
              >
                <CircleClose class="w-4 h-4" /> 拒收
              </button>
            </div>
          </template>

          <template v-else>
            <div v-if="forms[item.id].action === 'ACCEPT'" class="flex flex-wrap items-end gap-3">
              <div>
                <label class="block text-sm text-gray-600 mb-1">目标区域 <span class="text-red-500">*</span></label>
                <select v-model="forms[item.id].targetAreaId" class="px-3 py-2 border border-gray-300 rounded-lg w-56">
                  <option v-for="a in targetAreas" :key="a.id" :value="a.id">{{ a.areaName }}</option>
                </select>
              </div>
              <button @click="submitVerify(item)" :disabled="forms[item.id].submitting"
                class="px-4 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50">
                提交接收
              </button>
              <button @click="forms[item.id].action = ''" class="px-4 py-2 text-gray-500 hover:bg-gray-100 rounded-lg">取消</button>
            </div>
            <div v-else class="space-y-3">
              <div>
                <label class="block text-sm text-gray-600 mb-1">拒收原因 <span class="text-red-500">*</span></label>
                <textarea v-model="forms[item.id].rejectReason" rows="2"
                  class="w-full px-3 py-2 border border-gray-300 rounded-lg resize-none"
                  placeholder="请填写拒收原因，卡座将保留在原门店"></textarea>
              </div>
              <div class="flex items-center gap-3">
                <button @click="submitVerify(item)" :disabled="forms[item.id].submitting"
                  class="px-4 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 disabled:opacity-50">
                  提交拒收
                </button>
                <button @click="forms[item.id].action = ''" class="px-4 py-2 text-gray-500 hover:bg-gray-100 rounded-lg">取消</button>
              </div>
            </div>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>
