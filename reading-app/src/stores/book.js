import { defineStore } from 'pinia'
import { bookApi } from '@/utils/api'

export const useBookStore = defineStore('book', {
  state: () => ({
    // 图书列表
    bookList: [],
    // 当前图书详情
    currentBook: null,
    // 分类列表
    categories: [],
    // 推荐图书
    recommendedBooks: [],
    // 搜索关键词
    searchKeyword: '',
    // 当前分类
    currentCategory: null,
    // 分页信息
    pagination: {
      currentPage: 1,
      pageSize: 10,
      total: 0
    }
  }),
  
  getters: {
    // 获取图书列表
    getBookList: (state) => state.bookList,
    
    // 获取当前图书
    getCurrentBook: (state) => state.currentBook,
    
    // 获取分类列表
    getCategories: (state) => state.categories,
    
    // 根据ID获取图书
    getBookById: (state) => (id) => {
      return state.bookList.find(book => book.id === id)
    }
  },
  
  actions: {
    // 获取图书列表
    async fetchBookList(params = {}) {
      try {
        const response = await bookApi.getBookList({
          pageNum: this.pagination.currentPage,
          pageSize: this.pagination.pageSize,
          categoryId: this.currentCategory,
          keyword: this.searchKeyword,
          ...params
        })
        
        if (response.code === 200) {
          this.bookList = response.data.records
          this.pagination.total = response.data.total
          return response.data
        }
      } catch (error) {
        console.error('获取图书列表失败:', error)
      }
    },
    
    // 获取图书详情
    async fetchBookDetail(id) {
      try {
        const response = await bookApi.getBookDetail(id)
        if (response.code === 200) {
          this.currentBook = response.data
          return response.data
        }
      } catch (error) {
        console.error('获取图书详情失败:', error)
      }
    },
    
    // 搜索图书
    async searchBooks(keyword, categoryId = null) {
      try {
        this.searchKeyword = keyword
        this.currentCategory = categoryId
        
        const response = await bookApi.searchBooks({
          keyword,
          categoryId
        })
        
        if (response.code === 200) {
          this.bookList = response.data
          return response.data
        }
      } catch (error) {
        console.error('搜索图书失败:', error)
      }
    },
    
    // 获取分类列表
    async fetchCategories() {
      try {
        const response = await bookApi.getCategories()
        if (response.code === 200) {
          this.categories = response.data
          return response.data
        }
      } catch (error) {
        console.error('获取分类失败:', error)
      }
    },
    
    // 获取推荐图书
    async fetchRecommendedBooks(size = 10) {
      try {
        const response = await bookApi.getRecommendedBooks({ size })
        if (response.code === 200) {
          this.recommendedBooks = response.data
          return response.data
        }
      } catch (error) {
        console.error('获取推荐图书失败:', error)
      }
    },
    
    // 清空搜索条件
    clearSearch() {
      this.searchKeyword = ''
      this.currentCategory = null
    },
    
    // 重置分页
    resetPagination() {
      this.pagination.currentPage = 1
      this.pagination.total = 0
    }
  }
})