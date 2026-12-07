<template>
  <view class="mobile-tabbar">
    <view
      v-for="item in tabs"
      :key="item.key"
      :class="['tab-item', active === item.key ? 'on' : '', item.key === 'publish' ? 'primary' : '']"
      @click="go(item)"
    >
      <view class="tab-icon-wrap">
        <text class="tab-icon">{{ item.icon }}</text>
        <text v-if="item.key === 'my' && unread > 0" class="tab-badge">{{ unreadText }}</text>
      </view>
      <text class="tab-label">{{ item.label }}</text>
    </view>
  </view>
</template>

<script>
export default {
  name: 'MobileTabBar',
  props: {
    active: {
      type: String,
      default: 'home'
    },
    unread: {
      type: Number,
      default: 0
    }
  },
  computed: {
    unreadText() {
      return this.unread > 99 ? '99+' : String(this.unread)
    }
  },
  data() {
    return {
      tabs: [
        { key: 'home', label: '首页', icon: '🏠', url: '/pages/home/home' },
        { key: 'publish', label: '发布', icon: '＋', url: '/pages/publish/publish' },
        { key: 'my', label: '我的', icon: '👤', url: '/pages/my/my' }
      ]
    }
  },
  methods: {
    go(item) {
      if (item.key === this.active) return
      uni.reLaunch({ url: item.url })
    }
  }
}
</script>

<style scoped>
/* 桌面端不显示，只在移动端出现 */
.mobile-tabbar {
  display: none;
}

@media (max-width: 640px) {
  .mobile-tabbar {
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 80;
    display: flex;
    align-items: flex-end;
    height: calc(60px + env(safe-area-inset-bottom));
    padding: 0 18px env(safe-area-inset-bottom);
    background: rgba(255, 255, 255, 0.97);
    border-top: 1px solid #eaeef6;
    box-shadow: 0 -8px 24px rgba(31, 36, 48, 0.07);
    backdrop-filter: blur(14px);
  }

  .tab-item {
    position: relative;
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 60px;
    color: #98a1b3;
    -webkit-tap-highlight-color: transparent;
  }

  .tab-item.on {
    color: #2f6fed;
  }

  .tab-icon-wrap {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    font-size: 18px;
    line-height: 1;
  }

  .tab-badge {
    position: absolute;
    top: -7px;
    right: -10px;
    min-width: 16px;
    height: 16px;
    padding: 0 4px;
    box-sizing: border-box;
    font-size: 9px;
    line-height: 16px;
    font-weight: 600;
    text-align: center;
    color: #ffffff;
    background: #e5484d;
    border: 1px solid #ffffff;
    border-radius: 8px;
  }

  .tab-label {
    margin-top: 3px;
    font-size: 10px;
    line-height: 1;
  }

  .tab-item.on .tab-label {
    font-weight: 600;
  }

  /* 中间发布按钮：上浮圆形主按钮 */
  .tab-item.primary .tab-icon-wrap {
    width: 46px;
    height: 46px;
    margin-top: -18px;
    font-size: 25px;
    font-weight: 600;
    color: #ffffff;
    background: linear-gradient(135deg, #2f6fed, #4b8bff);
    border: 3px solid #ffffff;
    border-radius: 50%;
    box-shadow: 0 8px 20px rgba(47, 111, 237, 0.35);
  }

  .tab-item.primary .tab-label {
    margin-top: 5px;
    color: #2f6fed;
    font-weight: 600;
  }
}
</style>
