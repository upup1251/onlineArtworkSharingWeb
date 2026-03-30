import { createRouter, createWebHistory } from 'vue-router'

// 页面组件
/**
 * 作用：处理Login相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
const Login = () => import('@/views/Login.vue')
/**
 * 作用：处理HomeView相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
const HomeView = () => import('@/views/HomeView.vue')

const routes = [
  {
    path: '/',
    redirect: '/artworks',  // 默认访问根路径跳转到作品列表页
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { fullPage: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'), // 懒加载注册页
    meta: { fullPage: true }
  },
  {
    path: '/artworks',
    name: 'ArtworkList',
    component: HomeView,
    meta: { requiresAuth: true } // 可用于路由守卫判断是否登录
  },
  {
    path: '/search',
    name: 'Search',
    component: () => import('@/views/SearchView.vue'),
    meta: { requiresAuth: true }
  }, {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/Profile.vue'),
    meta: { requiresAuth: true }
  }, {
    path: '/profile/:id',
    name: 'UserProfile',
    component: () => import('@/views/Profile.vue'),
    meta: { requiresAuth: true }
  },
  // 修改信息
  {
    path: '/editProfile',
    component: () => import('@/views/EditProfile.vue'),
    meta: { requiresAuth: true }
  },
  // 上传作品
  {
    path: '/upload',
    component: () => import('@/views/UploadArtworkView.vue'),
    meta: { requiresAuth: true }
  },
  // 查看通知
  {
    path: '/notifications',
    component: () => import('@/views/NotificationViw.vue'),
    meta: { requiresAuth: true, containedScroll: true }
  },
  {
    path: '/artworks/:id/edit',
    name: 'EditArtwork',
    component: () => import('@/views/EditArtworkView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/audit',
    name: 'Audit',
    component: () => import('@/views/AuditView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/admin/dashboard',
    name: 'AdminDashboard',
    component: () => import('@/views/AdminDashboardView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/reports/manage',
    name: 'ReportManage',
    component: () => import('@/views/ReportView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/artworks/:id',
    name: 'ArtworkDetail',
    component: () => import('@/views/ArtworkDetail.vue'),
    meta: { requiresAuth: true, containedScroll: true },
  },
  // 测试专用
  {
    path: '/test',
    name: 'Test',
    component: () => import('@/views/test.vue'),
     meta: { requiresAuth: true },
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：如果访问需要登录的页面，检查 token
router.beforeEach((to, from) => {
  const token = localStorage.getItem('token')
  const user = JSON.parse(localStorage.getItem('user') || 'null')

  if (to.meta.requiresAuth && !token) {
    return '/login' // 返回路径，跳转到登录页
  }

  if (to.meta.requiresAdmin && user?.role !== 1) {
    return '/artworks'
  }

  // 放行
  return true
})

export default router
