import { createRouter, createWebHistory } from 'vue-router'
import Dashboard from '@/views/Dashboard.vue'
import StoreManagement from '@/views/StoreManagement.vue'
import BoothManagement from '@/views/BoothManagement.vue'
import BoothDetail from '@/views/BoothDetail.vue'
import TransferManagement from '@/views/TransferManagement.vue'
import HandoverList from '@/views/HandoverList.vue'
import HandoverDetail from '@/views/HandoverDetail.vue'
import HandoverCreate from '@/views/HandoverCreate.vue'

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
  },
  {
    path: '/handover',
    name: 'HandoverList',
    component: HandoverList
  },
  {
    path: '/handover/create',
    name: 'HandoverCreate',
    component: HandoverCreate
  },
  {
    path: '/handover/:id',
    name: 'HandoverDetail',
    component: HandoverDetail
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
