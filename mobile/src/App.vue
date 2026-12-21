<script>
import { guardRoute } from '@/utils/guard'

export default {
  onLaunch() {
    console.log('勤工助学移动端启动')
    // 全局路由守卫：所有页面跳转统一校验登录态与角色，避免页面漏调 guardPage
    ;['navigateTo', 'redirectTo', 'reLaunch', 'switchTab'].forEach((method) => {
      uni.addInterceptor(method, {
        invoke(args) {
          if (args && args.url && !guardRoute(args.url)) {
            return false
          }
          return args
        }
      })
    })
  }
}
</script>

<style lang="scss">
/* 全局基础样式（香芋·奶甜） */
@import './styles/theme.scss';

page {
  background-color: $bg-page;
  color: $ink;
  font-size: 28rpx;
  line-height: 1.6;
}

view, text, button, input, image {
  box-sizing: border-box;
}

.card {
  background: $card-bg;
  border-radius: $radius-card;
  box-shadow: $shadow-sm;
  border: 1rpx solid rgba(123, 99, 184, 0.06);
}

.mb { margin-bottom: 24rpx; }

.flex { display: flex; align-items: center; }
.flex-between { display: flex; align-items: center; justify-content: space-between; }

.text-primary { color: $primary-deep; }
.text-sub { color: $ink-2; font-size: 24rpx; }
.text-cream { color: $cream-deep; }
.text-success { color: $success; }
.text-danger { color: $danger; }

.num {
  font-family: 'DIN Alternate', 'SF Pro Display', -apple-system, sans-serif;
  font-variant-numeric: tabular-nums;
}

/* 按钮主色 */
.uni-btn-primary {
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%) !important;
  color: #fff !important;
  border-radius: $radius-round !important;
  border: none !important;
  box-shadow: 0 6rpx 24rpx rgba(174, 150, 220, 0.35);
}
</style>
