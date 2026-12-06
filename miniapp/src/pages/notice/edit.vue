<template>
  <view class="edit">
    <view class="card box">
      <view class="label">标题</view>
      <input v-model="title" class="input" maxlength="60" placeholder="如：2027 年清明祭祖时间安排" />
      <view class="label">正文</view>
      <textarea v-model="content" class="textarea" maxlength="5000" placeholder="写下通知内容，族人可以点赞和评论" auto-height />
      <view class="count muted">{{ content.length }} / 5000</view>
    </view>
    <view class="tip muted">图片上传将在后续版本开放。发布前会经过微信内容安全检测。</view>
    <view class="btn primary submit" :class="{ disabled: !canSubmit }" @tap="submit">发布通知</view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import { publishNotice } from "@/api/app";

const title = ref("");
const content = ref("");
const submitting = ref(false);
const canSubmit = computed(() => title.value.trim() && content.value.trim() && !submitting.value);

async function submit() {
  if (!canSubmit.value) return;
  submitting.value = true;
  try {
    await publishNotice(title.value.trim(), content.value.trim());
    uni.showToast({ title: "已发布", icon: "success" });
    setTimeout(() => uni.navigateBack(), 600);
  } finally {
    submitting.value = false;
  }
}
</script>

<style lang="scss" scoped>
.edit {
  padding: 24rpx 32rpx 60rpx;
}

.box {
  padding: 28rpx;
}

.label {
  margin: 12rpx 0;
  font-weight: 600;
}

.input {
  height: 88rpx;
  padding: 0 24rpx;
  border-radius: 12rpx;
  background: $kl-surface-mid;
}

.textarea {
  width: 100%;
  min-height: 400rpx;
  padding: 20rpx 24rpx;
  border-radius: 12rpx;
  background: $kl-surface-mid;
  box-sizing: border-box;
  line-height: 1.8;
}

.count {
  margin-top: 8rpx;
  text-align: right;
  font-size: 24rpx;
}

.tip {
  margin: 20rpx 8rpx;
  font-size: 24rpx;
}

.submit {
  margin-top: 32rpx;

  &.disabled {
    opacity: 0.5;
  }
}
</style>
