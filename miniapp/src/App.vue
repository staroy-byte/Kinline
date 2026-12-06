<script setup lang="ts">
import { onLaunch } from "@dcloudio/uni-app";
import { bootstrapLogin } from "@/utils/auth";

onLaunch(() => {
  bootstrapLogin();
});
</script>

<style lang="scss">
page {
  background-color: $kl-bg;
  color: $kl-ink;
  font-size: $kl-font-body;
  line-height: 1.6;
  font-family: -apple-system, "PingFang SC", "Noto Sans SC", sans-serif;
}

.serif {
  font-family: $kl-font-serif;
}

.card {
  background: $kl-surface;
  border-radius: $kl-radius-card;
  border: 1rpx solid $kl-border-soft;
}

.section-title {
  display: flex;
  align-items: center;
  font-family: $kl-font-serif;
  font-size: 36rpx;
  font-weight: 600;
  color: $kl-ink;

  &::before {
    content: "";
    width: 8rpx;
    height: 34rpx;
    margin-right: 16rpx;
    border-radius: 4rpx;
    background: $kl-primary;
  }
}

.tag {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 16rpx;
  border-radius: 8rpx;
  font-size: 24rpx;
  line-height: 1.5;
  background: $kl-surface-mid;
  color: $kl-ink-2;

  &.red {
    background: #f8e4e0;
    color: $kl-primary;
  }

  &.gold {
    background: #f6e5c4;
    color: #85602a;
  }

  &.green {
    background: #e3efe5;
    color: #3f7d4e;
  }
}

.btn {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: $kl-touch-min;
  padding: 0 32rpx;
  border-radius: 16rpx;
  font-size: 32rpx;
  font-weight: 600;

  &.primary {
    background: $kl-primary;
    color: #fff;
  }

  &.soft {
    background: $kl-surface-mid;
    color: $kl-ink;
  }

  &.ink {
    background: #4b4630;
    color: #fff;
  }
}

.muted {
  color: $kl-ink-3;
}

.empty {
  padding: 48rpx 0;
  text-align: center;
  color: $kl-ink-3;
  font-size: 28rpx;
}
</style>
