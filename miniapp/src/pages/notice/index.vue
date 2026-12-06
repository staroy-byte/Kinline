<template>
  <view class="soon">
    <view class="seal serif">讯</view>
    <view class="title serif">家族通知</view>
    <view class="note">谱主发布的通知、族人的点赞与评论，将在下一阶段开放。</view>
  </view>
</template>

<script setup lang="ts">
</script>

<style lang="scss" scoped>
.soon {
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
    background: #f6e5c4;
    color: #85602a;
    font-size: 60rpx;
  }

  .title {
    margin-top: 28rpx;
    font-size: 40rpx;
  }

  .note {
    margin-top: 12rpx;
    color: $kl-ink-2;
    font-size: 28rpx;
  }
}
</style>
