<script setup lang="ts">
import { onLaunch } from "@dcloudio/uni-app";

onLaunch(() => {
  // TODO 静默登录：uni.login 取 code → 后端换取 token；未加入家谱的用户跳转 pages/join/index
});
</script>

<style lang="scss">
page {
  background-color: $kl-bg;
  color: $kl-ink;
  font-size: $kl-font-body;
  line-height: 1.6;
}

.page {
  padding: 40rpx;
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.page-title {
  font-family: $kl-font-serif;
  font-size: 44rpx;
  font-weight: 600;
}

.page-note {
  color: $kl-ink-2;
}
</style>
