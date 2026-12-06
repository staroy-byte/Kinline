<template>
  <view class="pending">
    <view class="seal-box">
      <view class="seal serif">候</view>
      <view class="badge">● 审核中</view>
    </view>
    <view class="title serif">申请已提交，等待谱主审核</view>
    <view class="sub">谱主审核通过后，你就能查看完整家谱</view>

    <view class="card steps">
      <view class="step done"><view class="dot">✓</view><text>提交申请</text></view>
      <view class="line on"></view>
      <view class="step cur"><view class="dot">⌛</view><text>谱主审核</text></view>
      <view class="line"></view>
      <view class="step"><view class="dot">谱</view><text>加入家谱</text></view>
    </view>

    <view v-if="s" class="card info">
      <view class="info-title">申请信息</view>
      <view class="row"><text class="muted">申请人</text><text>{{ s.applicantName || s.nickname || "—" }}</text></view>
      <view class="row"><text class="muted">{{ s.applyType === "create" ? "申请内容" : "认领身份" }}</text><text class="strong">{{ s.identityText || "—" }}</text></view>
      <view class="row"><text class="muted">提交时间</text><text>{{ s.submitTime || "—" }}</text></view>
      <view class="row"><text class="muted">审核人</text><text class="red">谱主{{ s.ownerName ? " · " + s.ownerName : "" }}</text></view>
    </view>

    <view class="card notice">审核通过后会通过微信通知你（订阅消息需正式上线后开放）</view>
    <view class="btn primary" @tap="refresh">刷新审核状态</view>
    <view class="btn soft again" @tap="reapply">修改申请信息</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { onShow } from "@dcloudio/uni-app";
import { fetchJoinStatus, type JoinStatus } from "@/api/app";
import { appReady } from "@/utils/auth";
import { clearFamilyCache } from "@/utils/family";

const s = ref<JoinStatus>();

async function refresh() {
  await appReady;
  s.value = await fetchJoinStatus();
  if (s.value.joinStatus === "approved") {
    clearFamilyCache();
    uni.showToast({ title: "已通过审核", icon: "success" });
    setTimeout(() => uni.reLaunch({ url: "/pages/home/index" }), 600);
  } else if (s.value.joinStatus !== "pending") {
    if (s.value.joinStatus === "rejected") {
      await uni.showModal({ title: "申请未通过", content: "谱主没有通过你的申请，请核对信息后重新申请，或直接联系谱主。", showCancel: false });
    }
    uni.reLaunch({ url: "/pages/join/index" });
  }
}

const reapply = () => uni.navigateTo({ url: "/pages/join/index?again=1" });

onShow(refresh);
</script>

<style lang="scss" scoped>
.pending {
  padding: 48rpx 32rpx 60rpx;
}

.seal-box {
  position: relative;
  width: 220rpx;
  margin: 0 auto;

  .seal {
    width: 220rpx;
    height: 220rpx;
    line-height: 220rpx;
    border-radius: 24rpx;
    background: linear-gradient(135deg, #f6e5c4, #e8d2a6);
    color: #85602a;
    text-align: center;
    font-size: 100rpx;
  }

  .badge {
    position: absolute;
    right: -24rpx;
    bottom: -12rpx;
    padding: 4rpx 16rpx;
    border-radius: 8rpx;
    background: $kl-primary;
    color: #fff;
    font-size: 22rpx;
  }
}

.title {
  margin-top: 40rpx;
  text-align: center;
  font-size: 38rpx;
  color: $kl-primary;
}

.sub {
  margin-top: 8rpx;
  text-align: center;
  font-size: 28rpx;
  color: $kl-ink-2;
}

.steps {
  display: flex;
  align-items: center;
  margin-top: 40rpx;
  padding: 32rpx 24rpx;

  .step {
    display: flex;
    flex-direction: column;
    align-items: center;
    font-size: 24rpx;
    color: $kl-ink-3;

    .dot {
      width: 60rpx;
      height: 60rpx;
      line-height: 60rpx;
      margin-bottom: 8rpx;
      border-radius: 50%;
      background: $kl-surface-mid;
      text-align: center;
    }

    &.done .dot {
      background: $kl-primary;
      color: #fff;
    }

    &.cur {
      color: #85602a;
      font-weight: 600;

      .dot {
        background: #85602a;
        color: #fff;
      }
    }

    &.done {
      color: $kl-primary;
    }
  }

  .line {
    flex: 1;
    height: 4rpx;
    margin: 0 8rpx 36rpx;
    background: $kl-surface-mid;

    &.on {
      background: #85602a;
    }
  }
}

.info {
  margin-top: 28rpx;
  padding: 28rpx;

  .info-title {
    margin-bottom: 12rpx;
    font-weight: 600;
  }

  .row {
    display: flex;
    justify-content: space-between;
    padding: 16rpx 0;
    font-size: 28rpx;
    border-bottom: 1rpx solid $kl-border-soft;

    &:last-child {
      border-bottom: none;
    }
  }

  .strong {
    font-weight: 600;
  }

  .red {
    color: $kl-primary;
  }
}

.notice {
  margin: 28rpx 0;
  padding: 24rpx 28rpx;
  font-size: 26rpx;
  color: $kl-ink-2;
}

.again {
  margin-top: 20rpx;
}
</style>
