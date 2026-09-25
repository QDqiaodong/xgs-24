<script setup lang="ts">
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  Monitor,
  Shop,
  Monitor as Armchair,
  RefreshRight,
  Connection,
  Menu,
  Close
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const collapsed = ref(false)

const menuItems = [
  { path: '/', name: '仪表盘', icon: Monitor },
  { path: '/stores', name: '门店区域管理', icon: Shop },
  { path: '/booths', name: '卡座管理', icon: Armchair },
  { path: '/transfer', name: '调配登记', icon: RefreshRight },
  { path: '/handover', name: '交接批次', icon: Connection }
]

const toggleCollapse = () => {
  collapsed.value = !collapsed.value
}
</script>

<template>
  <div class="flex h-screen bg-gray-50">
    <aside 
      :class="[
        'bg-primary-800 text-white transition-all duration-300',
        collapsed ? 'w-16' : 'w-56'
      ]"
    >
      <div class="h-14 flex items-center justify-center border-b border-primary-700">
        <span v-if="!collapsed" class="text-lg font-bold">卡座调配系统</span>
        <span v-else class="text-lg">🪑</span>
      </div>
      
      <nav class="mt-4">
        <div 
          v-for="item in menuItems" 
          :key="item.path"
          @click="router.push(item.path)"
          :class="[
            'flex items-center px-4 py-3 cursor-pointer transition-colors',
            (item.path === '/' ? route.path === '/' : route.path.startsWith(item.path))
              ? 'bg-primary-700 text-white'
              : 'text-gray-300 hover:bg-primary-700'
          ]"
        >
          <component :is="item.icon" class="w-5 h-5 flex-shrink-0" />
          <span v-if="!collapsed" class="ml-3">{{ item.name }}</span>
        </div>
      </nav>
      
      <button 
        @click="toggleCollapse"
        class="absolute bottom-4 left-1/2 -translate-x-1/2 w-8 h-8 rounded-full bg-primary-700 flex items-center justify-center hover:bg-primary-600 transition-colors"
      >
        <component :is="collapsed ? Menu : Close" class="w-4 h-4" />
      </button>
    </aside>
    
    <main class="flex-1 flex flex-col overflow-hidden">
      <header class="h-14 bg-white border-b border-gray-200 flex items-center justify-between px-6 shadow-sm">
        <h1 class="text-lg font-semibold text-gray-800">
          {{ menuItems.find(i => i.path === '/' ? route.path === '/' : route.path.startsWith(i.path))?.name || '仪表盘' }}
        </h1>
        <div class="flex items-center gap-4">
          <span class="text-gray-600 text-sm">后勤管理员</span>
        </div>
      </header>
      
      <div class="flex-1 overflow-auto">
        <router-view />
      </div>
    </main>
  </div>
</template>
