<template>
  <view class="pending">
    <view class="seal serif">候</view>
    <view class="title serif">等待谱主审核</view>
    <view class="note">你的加入申请已提交，谱主核对身份后即可查看家谱。认领与申请流程将在下一阶段完善。</view>
    <view class="btn soft" @tap="relogin">换个身份登录</view>
  </view>
</template>

<script setup lang="ts">
import { clearToken } from "@/utils/auth";

function relogin() {
  clearToken();
  uni.reLaunch({ url: "/pages/login/index" });
}
</script>

<style lang="scss" scoped>
.pending {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 200rpx 60rpx;
  text-align: center;

  .seal {
    width: 120rpx;
    height: 120rpx;
    line-height: 120rpx;
    border-radius: 20rpx;
    background: #f8e0db;
    color: $kl-primary;
    font-size: 60rpx;
  }

  .title {
    margin-top: 28rpx;
    font-size: 40rpx;
  }

  .note {
    margin: 12rpx 0 48rpx;
    color: $kl-ink-2;
    font-size: 28rpx;
  }
}
</style>
