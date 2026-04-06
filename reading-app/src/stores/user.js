import { defineStore } from 'pinia'
import { userApi } from '@/utils/api'

export const useUserStore = defineStore('user', {
  state: () => ({
    userInfo: null,
    token: localStorage.getItem('token') || '',
    isLoggedIn: false
  }),
  
  getters: {
    // 获取用户信息
    getUserInfo: (state) => state.userInfo,
    
    // 是否已登录
    isLogin: (state) => !!state.token,
    
    // 用户角色
    userRole: (state) => state.userInfo?.role || 'USER'
  },
  
  actions: {
    // 用户登录
    async login(loginData) {
      try {
        const response = await userApi.login(loginData)
        if (response.code === 200) {
          this.token = response.data.token
          localStorage.setItem('token', response.data.token)
          this.userInfo = response.data.user
          localStorage.setItem('userInfo', JSON.stringify(response.data.user))
          this.isLoggedIn = true
          return { success: true, message: '登录成功' }
        } else {
          return { success: false, message: response.message }
        }
      } catch (error) {
        return { success: false, message: error.message || '登录失败' }
      }
    },
    
    // 用户注册
    async register(registerData) {
      try {
        const response = await userApi.register(registerData)
        if (response.code === 200) {
          return { success: true, message: '注册成功' }
        } else {
          return { success: false, message: response.message }
        }
      } catch (error) {
        return { success: false, message: error.message || '注册失败' }
      }
    },
    
    // 获取用户信息
    async fetchUserInfo() {
      try {
        const response = await userApi.getUserInfo()
        if (response.code === 200) {
          this.userInfo = response.data
          localStorage.setItem('userInfo', JSON.stringify(response.data))
          return response.data
        }
      } catch (error) {
        console.error('获取用户信息失败:', error)
      }
    },
    
    // 退出登录
    logout() {
      this.userInfo = null
      this.token = ''
      this.isLoggedIn = false
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
    },
    

    
    // 初始化用户状态
    initUserState() {
      const token = localStorage.getItem('token')
      const userInfo = localStorage.getItem('userInfo')
      
      if (token) {
        this.token = token
        this.isLoggedIn = true
      }
      
      if (userInfo) {
        this.userInfo = JSON.parse(userInfo)
      }
    }
  }
})