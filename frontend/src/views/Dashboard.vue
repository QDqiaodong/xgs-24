<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { statisticsApi, type StatisticsOverview, type StoreAsset } from '@/api'
import {
  Monitor as Armchair,
  Shop,
  RefreshRight,
  RefreshRight as TrendingUp
} from '@element-plus/icons-vue'

const overview = ref<StatisticsOverview>({
  totalBooths: 0,
  totalTransfers: 0,
  totalStores: 0,
  materialStats: {}
})

const storeAssets = ref<StoreAsset[]>([])

onMounted(() => {
  loadData()
})

const loadData = async () => {
  overview.value = await statisticsApi.getOverview()
  storeAssets.value = await statisticsApi.getStoreAssets()
}

const stats = [
  { label: '总卡座数', value: () => overview.value.totalBooths, icon: Armchair, color: 'bg-blue-500' },
  { label: '总门店数', value: () => overview.value.totalStores, icon: Shop, color: 'bg-green-500' },
  { label: '调配记录', value: () => overview.value.totalTransfers, icon: RefreshRight, color: 'bg-orange-500' },
  { label: '材质种类', value: () => Object.keys(overview.value.materialStats).length, icon: TrendingUp, color: 'bg-purple-500' }
]
</script>

<template>
  <div class="page-container">
    <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-8">
      <div 
        v-for="stat in stats" 
        :key="stat.label"
        class="bg-white rounded-lg p-6 card-shadow"
      >
        <div class="flex items-center justify-between">
          <div>
            <p class="text-gray-500 text-sm">{{ stat.label }}</p>
            <p class="text-3xl font-bold text-gray-800 mt-2">{{ stat.value() }}</p>
          </div>
          <div :class="[stat.color, 'w-12 h-12 rounded-full flex items-center justify-center']">
            <component :is="stat.icon" class="w-6 h-6 text-white" />
          </div>
        </div>
      </div>
    </div>
    
    <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
      <div class="bg-white rounded-lg p-6 card-shadow">
        <h3 class="text-lg font-semibold text-gray-800 mb-4">材质分布</h3>
        <div class="space-y-3">
          <div 
            v-for="(count, material) in overview.materialStats" 
            :key="material"
            class="flex items-center"
          >
            <span class="w-24 text-sm text-gray-600">{{ material }}</span>
            <div class="flex-1 h-4 bg-gray-200 rounded-full overflow-hidden mx-4">
              <div 
                class="h-full bg-primary-500 rounded-full transition-all"
                :style="{ width: `${(count / overview.totalBooths) * 100}%` }"
              ></div>
            </div>
            <span class="text-sm font-medium text-gray-800">{{ count }}</span>
          </div>
          <div v-if="Object.keys(overview.materialStats).length === 0" class="text-center text-gray-400 py-8">
            暂无数据
          </div>
        </div>
      </div>
      
      <div class="bg-white rounded-lg p-6 card-shadow">
        <h3 class="text-lg font-semibold text-gray-800 mb-4">门店资产汇总</h3>
        <div class="overflow-x-auto">
          <table class="w-full">
            <thead>
              <tr class="text-left text-sm text-gray-500 border-b">
                <th class="pb-3 font-medium">门店名称</th>
                <th class="pb-3 font-medium">门店编码</th>
                <th class="pb-3 font-medium">卡座数量</th>
              </tr>
            </thead>
            <tbody>
              <tr 
                v-for="asset in storeAssets" 
                :key="asset.storeId"
                class="border-b last:border-0"
              >
                <td class="py-3 text-gray-800">{{ asset.storeName }}</td>
                <td class="py-3 text-gray-600">{{ asset.storeCode }}</td>
                <td class="py-3">
                  <span :class="[
                    'px-2 py-1 rounded text-sm',
                    asset.boothCount > 5 ? 'bg-green-100 text-green-700' : 
                    asset.boothCount > 0 ? 'bg-yellow-100 text-yellow-700' : 
                    'bg-gray-100 text-gray-500'
                  ]">{{ asset.boothCount }}</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </div>
</template>
