<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  handoverApi,
  storeApi,
  batchStatusText,
  closeResultText,
  boothStatusText,
  type HandoverBatch,
  type HandoverItem,
  type Area
} from '@/api'
import {
  ArrowLeft,
  Promotion,
  RefreshLeft,
  CircleCheck,
  CircleClose,
  Clock
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const batchId = Number(route.params.id)

const batch = ref<HandoverBatch | null>(null)
const targetAreas = ref<Area[]>([])
const operator = ref('admin')
const loading = ref(false)
const submittingId = ref<number | null>(null)

// 每件待处理卡座的本地核验表单：ACCEPTED/REJECTED + 目标区域/拒收原因
const forms = ref<Record<number, {
  result: 'ACCEPTED' | 'REJECTED', toAreaId: number | undefined, reason: string
}>>({})
// 失败项提示（单件失败只标记本件，不影响其他件展示与已确认结果）
const rowErrors = ref<Record<number, string>>({})
const conflictTip = ref('')

const pendingItems = computed(() => batch.value?.items?.filter(i => !i.result) ?? [])

const canWithdraw = computed(() => {
  if (!batch.value) return false
  return batch.value.status === 'PENDING' ||
    (batch.value.status === 'IN_TRANSIT' && batch.value.processedCount === 0)
})

const statusBannerClass = computed(() => {
  switch (batch.value?.status) {
    case 'PENDING': return 'bg-gray-50 border-gray-200 text-gray-700'
    case 'IN_TRANSIT': return 'bg-orange-50 border-orange-200 text-orange-800'
    case 'CLOSED': return 'bg-green-50 border-green-200 text-green-700'
    case 'WITHDRAWN': return 'bg-gray-50 border-gray-200 text-gray-500'
    default: return 'bg-gray-50 border-gray-200'
  }
})

const initForm = (item: HandoverItem) => {
  if (!forms.value[item.id]) {
    forms.value[item.id] = { result: 'ACCEPTED', toAreaId: undefined, reason: '' }
  }
}

const loadDetail = async () => {
  loading.value = true
  conflictTip.value = ''
  try {
    batch.value = await handoverApi.detail(batchId)
    if (batch.value.items) {
      // 已处理结果以服务端为准，清掉对应行的本地错误标记
      batch.value.items.forEach(i => {
        initForm(i)
        if (i.result) delete rowErrors.value[i.id]
      })
    }
    if (targetAreas.value.length === 0 && batch.value) {
      targetAreas.value = await storeApi.getAreas(batch.value.toStoreId)
    }
  } catch (e: any) {
    ElMessage.error(e.message || '批次详情加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadDetail)

const issue = async () => {
  try {
    await ElMessageBox.confirm(
      '批次发出后将不能增删卡座或修改目标门店，确认发出？',
      '发出确认', { confirmButtonText: '确认发出', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    batch.value = await handoverApi.issue(batchId, operator.value)
    ElMessage.success('批次已发出，等待接收门店逐件核验')
    loadDetail()
  } catch (e: any) {
    ElMessage.error(e.message || '发出失败')
    loadDetail()
  }
}

const withdraw = async () => {
  try {
    await ElMessageBox.confirm(
      '撤回后所有卡座恢复到发起前状态（释放批次占用），确认整批撤回？',
      '撤回确认', { confirmButtonText: '确认撤回', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await handoverApi.withdraw(batchId, operator.value)
    ElMessage.success('批次已撤回，卡座已恢复到发起前状态')
    loadDetail()
  } catch (e: any) {
    // 与核验/收口并发冲突时，明确提示并刷新到最新状态
    ElMessage.error(e.message || '撤回失败')
    loadDetail()
  }
}

const submitItem = async (item: HandoverItem) => {
  const form = forms.value[item.id]
  if (!form) return
  if (form.result === 'ACCEPTED' && !form.toAreaId) {
    rowErrors.value[item.id] = '确认接收必须选择目标区域'
    return
  }
  if (form.result === 'REJECTED' && !form.reason.trim()) {
    rowErrors.value[item.id] = '拒收必须填写原因'
    return
  }

  submittingId.value = item.id
  delete rowErrors.value[item.id]
  try {
    await handoverApi.verify(batchId, item.id, {
      result: form.result,
      toAreaId: form.result === 'ACCEPTED' ? form.toAreaId : undefined,
      rejectReason: form.result === 'REJECTED' ? form.reason.trim() : undefined,
      operator: operator.value
    })
    ElMessage.success(form.result === 'ACCEPTED'
      ? `已接收：${item.boothNo} 位置已切换到目标门店区域`
      : `已拒收：${item.boothNo} 保留在原门店`)
    await loadDetail()
  } catch (e: any) {
    if (e.code === 409) {
      // 并发冲突：另一方的提交先生效，明确提示并刷新到最新结果
      conflictTip.value = `单件 ${item.boothNo} 已被其他人处理或批次状态已变化，已为你刷新到最新结果`
      ElMessage.warning(e.message || '该单件已被处理，结果以最新数据为准')
    } else {
      rowErrors.value[item.id] = e.message || '本次核验失败，请重试'
    }
    await loadDetail()
  } finally {
    submittingId.value = null
  }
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
        @click="router.push('/handover')"
        class="flex items-center gap-2 text-gray-600 hover:text-gray-800 transition-colors"
      >
        <ArrowLeft class="w-5 h-5" /> 返回批次列表
      </button>
      <button
        @click="loadDetail"
        class="ml-auto px-3 py-1.5 text-sm text-gray-600 hover:bg-gray-100 rounded-lg"
      >
        刷新最新结果
      </button>
    </div>

    <div v-if="batch" class="space-y-6">
      <!-- 批次头 -->
      <div class="bg-white rounded-lg card-shadow p-6">
        <div class="flex flex-wrap items-start justify-between gap-4">
          <div>
            <div class="flex items-center gap-3">
              <h2 class="text-xl font-semibold text-gray-800">{{ batch.batchNo }}</h2>
              <span class="px-2 py-1 rounded text-xs bg-primary-100 text-primary-700">
                {{ batchStatusText(batch.status) }}
              </span>
              <span
                v-if="batch.closeResult"
                class="px-2 py-1 rounded text-xs"
                :class="{
                  'bg-green-100 text-green-700': batch.closeResult === 'ALL_ACCEPTED',
                  'bg-red-100 text-red-700': batch.closeResult === 'ALL_REJECTED',
                  'bg-blue-100 text-blue-700': batch.closeResult === 'PARTIAL'
                }"
              >
                {{ closeResultText(batch.closeResult) }}
              </span>
            </div>
            <div class="mt-3 flex flex-wrap items-center gap-6 text-sm text-gray-600">
              <span>来源门店：<b class="text-gray-800">{{ batch.fromStoreName }}</b></span>
              <span>目标门店：<b class="text-gray-800">{{ batch.toStoreName }}</b></span>
              <span>进度：
                <b class="text-primary-600">{{ batch.processedCount }}</b> / {{ batch.totalCount }}
                （接收 {{ batch.acceptedCount }} · 拒收 {{ batch.rejectedCount }}）
              </span>
            </div>
            <div v-if="batch.remark" class="mt-2 text-sm text-gray-500">备注：{{ batch.remark }}</div>
          </div>

          <div class="flex flex-col items-end gap-2">
            <div class="flex items-center gap-2 text-sm">
              <span class="text-gray-500">操作人</span>
              <input
                v-model="operator"
                type="text"
                class="w-32 px-2 py-1 border border-gray-300 rounded text-sm"
                placeholder="操作人"
              />
            </div>
            <div class="flex items-center gap-2">
              <button
                v-if="batch.status === 'PENDING'"
                @click="issue"
                class="flex items-center gap-1 px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700 text-sm"
              >
                <Promotion class="w-4 h-4" /> 发出批次
              </button>
              <button
                v-if="canWithdraw"
                @click="withdraw"
                class="flex items-center gap-1 px-4 py-2 bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 text-sm"
              >
                <RefreshLeft class="w-4 h-4" /> 整批撤回
              </button>
            </div>
          </div>
        </div>

        <div class="mt-4 border rounded-lg p-3 text-sm" :class="statusBannerClass">
          <template v-if="batch.status === 'PENDING'">
            批次已创建（待发出）。发出后调出方不能再增删卡座或修改目标门店；接收方处理任何单件前可整批撤回。
          </template>
          <template v-else-if="batch.status === 'IN_TRANSIT'">
            批次已发出，接收门店逐件核验中：确认接收须选择目标区域，拒收须填写原因；支持部分接收部分拒收。
          </template>
          <template v-else-if="batch.status === 'CLOSED'">
            批次已收口：{{ closeResultText(batch.closeResult) }}（{{ batch.acceptedCount }} 件接收 / {{ batch.rejectedCount }} 件拒收）。
          </template>
          <template v-else-if="batch.status === 'WITHDRAWN'">
            批次已撤回，所有卡座已恢复到发起前状态。
          </template>
        </div>

        <div v-if="conflictTip" class="mt-3 px-3 py-2 rounded-lg bg-red-50 border border-red-200 text-red-700 text-sm">
          ⚠ {{ conflictTip }}
        </div>
      </div>

      <!-- 待处理单件（接收方核验区） -->
      <div v-if="pendingItems.length > 0" class="bg-white rounded-lg card-shadow p-6">
        <h3 class="text-lg font-semibold text-gray-800 mb-4">
          待核验单件（{{ pendingItems.length }}）
        </h3>
        <div class="space-y-4">
          <div
            v-for="item in pendingItems"
            :key="item.id"
            class="border rounded-lg p-4"
            :class="rowErrors[item.id] ? 'border-red-300 bg-red-50' : 'border-gray-200'"
          >
            <div class="flex flex-wrap items-center justify-between gap-3">
              <div>
                <div class="font-medium text-gray-800">{{ item.boothNo }}</div>
                <div class="text-xs text-gray-500 mt-1">
                  {{ item.material || '-' }} · {{ item.dimensions || '-' }} ·
                  发起时状态：{{ boothStatusText(item.boothStatusSnapshot) }}
                </div>
                <div class="text-xs text-gray-500 mt-1">
                  来源：{{ item.fromStoreName }} / {{ item.fromAreaName || '未分区' }}
                </div>
              </div>

              <div class="flex flex-wrap items-center gap-3">
                <label class="flex items-center gap-1 text-sm text-gray-700">
                  <input type="radio" :value="'ACCEPTED'" v-model="forms[item.id].result" />
                  <CircleCheck class="w-4 h-4 text-green-600" /> 接收
                </label>
                <label class="flex items-center gap-1 text-sm text-gray-700">
                  <input type="radio" :value="'REJECTED'" v-model="forms[item.id].result" />
                  <CircleClose class="w-4 h-4 text-red-600" /> 拒收
                </label>

                <select
                  v-if="forms[item.id].result === 'ACCEPTED'"
                  v-model="forms[item.id].toAreaId"
                  class="px-2 py-1.5 border border-gray-300 rounded text-sm"
                >
                  <option :value="undefined">选择目标区域 *</option>
                  <option v-for="a in targetAreas" :key="a.id" :value="a.id">{{ a.areaName }}</option>
                </select>

                <input
                  v-else
                  v-model="forms[item.id].reason"
                  type="text"
                  maxlength="500"
                  placeholder="拒收原因 *"
                  class="px-2 py-1.5 border border-gray-300 rounded text-sm w-56"
                />

                <button
                  @click="submitItem(item)"
                  :disabled="submittingId === item.id"
                  class="px-4 py-1.5 bg-primary-600 text-white rounded text-sm hover:bg-primary-700 disabled:bg-gray-300"
                >
                  {{ submittingId === item.id ? '提交中…' : '提交核验' }}
                </button>
              </div>
            </div>
            <div v-if="rowErrors[item.id]" class="mt-2 text-sm text-red-600 font-medium">
              ✗ {{ rowErrors[item.id] }}（仅本件未生效，其他已确认结果不受影响）
            </div>
          </div>
        </div>
      </div>

      <!-- 全部单件明细与时间线 -->
      <div class="bg-white rounded-lg card-shadow p-6">
        <h3 class="text-lg font-semibold text-gray-800 mb-4">单件明细与去向（{{ batch.items?.length }}）</h3>
        <div class="overflow-x-auto">
          <table class="w-full text-sm">
            <thead>
              <tr class="bg-gray-50 text-gray-600">
                <th class="px-3 py-2 text-left">卡座编号</th>
                <th class="px-3 py-2 text-left">来源快照</th>
                <th class="px-3 py-2 text-left">核验结果</th>
                <th class="px-3 py-2 text-left">最终去向</th>
                <th class="px-3 py-2 text-left">发起 → 核验时间线 / 操作人</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-gray-200">
              <tr v-for="item in batch.items" :key="item.id"
                  :class="item.result ? '' : 'bg-orange-50/40'">
                <td class="px-3 py-3">
                  <div class="font-medium text-gray-800">{{ item.boothNo }}</div>
                  <div class="text-xs text-gray-400">
                    发起时状态：{{ boothStatusText(item.boothStatusSnapshot) }}
                  </div>
                </td>
                <td class="px-3 py-3 text-gray-600">
                  {{ item.fromStoreName }}<br />
                  <span class="text-xs text-gray-400">{{ item.fromAreaName || '未分区' }}</span>
                </td>
                <td class="px-3 py-3">
                  <span v-if="item.result === 'ACCEPTED'"
                        class="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-green-100 text-green-700 text-xs">
                    <CircleCheck class="w-3.5 h-3.5" /> 接收
                  </span>
                  <span v-else-if="item.result === 'REJECTED'"
                        class="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-red-100 text-red-700 text-xs">
                    <CircleClose class="w-3.5 h-3.5" /> 拒收
                  </span>
                  <span v-else class="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-orange-100 text-orange-700 text-xs">
                    <Clock class="w-3.5 h-3.5" /> 待核验
                  </span>
                  <div v-if="item.rejectReason" class="text-xs text-red-600 mt-1 max-w-[180px]">
                    原因：{{ item.rejectReason }}
                  </div>
                </td>
                <td class="px-3 py-3 text-gray-600">
                  <template v-if="item.result === 'ACCEPTED'">
                    {{ item.finalStoreName }}<br />
                    <span class="text-xs text-gray-400">{{ item.finalAreaName || '-' }}</span>
                  </template>
                  <template v-else-if="item.result === 'REJECTED'">
                    <span class="text-gray-500">保留原门店</span><br />
                    <span class="text-xs text-gray-400">
                      {{ item.finalStoreName }} / {{ item.finalAreaName || '未分区' }}
                    </span>
                  </template>
                  <span v-else class="text-gray-400">-</span>
                </td>
                <td class="px-3 py-3 text-xs text-gray-500">
                  <div>发起：{{ formatTime(item.batchInitiatedAt) }} · {{ batch.initiatedBy }}</div>
                  <div v-if="item.verifiedAt">
                    核验：{{ formatTime(item.verifiedAt) }} · {{ item.verifiedBy }}
                    <span :class="item.result === 'ACCEPTED' ? 'text-green-600' : 'text-red-600'">
                      （{{ item.result === 'ACCEPTED' ? '接收' : '拒收' }}）
                    </span>
                  </div>
                  <div v-if="batch.status === 'CLOSED'">收口：{{ formatTime(batch.closedAt) }} · {{ batch.closedBy }}</div>
                  <div v-if="batch.status === 'WITHDRAWN'">撤回：{{ formatTime(batch.withdrawnAt) }} · {{ batch.withdrawnBy }}</div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <div v-else-if="!loading" class="flex flex-col items-center justify-center py-20 text-gray-400">
      批次不存在
    </div>
  </div>
</template>
