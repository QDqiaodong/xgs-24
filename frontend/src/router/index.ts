import { createRouter, createWebHistory } from 'vue-router'
import Dashboard from '@/views/Dashboard.vue'
import StoreManagement from '@/views/StoreManagement.vue'
import BoothManagement from '@/views/BoothManagement.vue'
import BoothDetail from '@/views/BoothDetail.vue'
import TransferManagement from '@/views/TransferManagement.vue'

const routes = [
  {
    path: '/',
    name: 'Dashboard',
    component: Dashboard
  },
  {
    path: '/stores',
    name: 'StoreManagement',
    component: StoreManagement
  },
  {
    path: '/booths',
    name: 'BoothManagement',
    component: BoothManagement
  },
  {
    path: '/booths/:id',
    name: 'BoothDetail',
    component: BoothDetail
  },
  {
    path: '/transfer',
    name: 'TransferManagement',
    component: TransferManagement
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
