<template>
  <svg
    viewBox="0 0 24 24"
    :fill="filled ? 'currentColor' : 'none'"
    :stroke="currentColor"
    stroke-width="2"
    :class="className"
  >
    <path
      stroke-linecap="round"
      stroke-linejoin="round"
      d="M21 8.25c0-2.485-2.099-4.5-4.688-4.5-1.935 0-3.597 1.126-4.312 2.733-.715-1.607-2.377-2.733-4.313-2.733C5.1 3.75 3 5.765 3 8.25c0 7.22 9 12 9 12s9-4.78 9-12z"
    />
  </svg>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  // 是否实心（已点赞状态）
  filled: {
    type: Boolean,
    default: false
  },
  // 自定义颜色
  color: {
    type: String,
    default: null
  },
  // 已点赞时的颜色（红色）
  likedColor: {
    type: String,
    default: '#f56c6c'
  },
  // 未点赞时的颜色
  defaultColor: {
    type: String,
    default: 'currentColor'
  },
  // 自定义类名
  className: {
    type: String,
    default: 'heart-icon'
  }
})

// 根据 filled 状态决定颜色
const currentColor = computed(() => {
  if (props.color) return props.color
  return props.filled ? props.likedColor : props.defaultColor
})
</script>

<style scoped>
.heart-icon {
  width: 1em;
  height: 1em;
  display: inline-block;
  vertical-align: middle;
  transition: all 0.2s ease;
}

/* 点赞时的动画效果 */
.heart-icon.liked {
  animation: heartBeat 0.4s ease-in-out;
}

@keyframes heartBeat {
  0% {
    transform: scale(1);
  }
  25% {
    transform: scale(1.3);
  }
  50% {
    transform: scale(0.9);
  }
  75% {
    transform: scale(1.15);
  }
  100% {
    transform: scale(1);
  }
}
</style>
