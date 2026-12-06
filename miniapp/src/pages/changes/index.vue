<template>
  <view class="changes">
    <view v-for="c in list" :key="c.requestId" class="card item">
      <view class="head">
        <text class="title serif">{{ c.title }}</text>
        <text class="tag" :class="statusClass[c.status]">{{ statusText[c.status] }}</text>
      </view>
      <view class="muted small">{{ c.anchorText }} · {{ relTime(c.createTime) }}</view>
      <view v-for="(l, i) in c.lines" :key="i" class="line">
        <text class="label">{{ l.label }}</text>
        <text v-if="l.before != null" class="before">{{ l.before }} → </text>
        <text>{{ l.after }}</text>
      </view>
      <view v-if="c.status === 'rejected' && c.reviewComment" class="reason">驳回原因：{{ c.reviewComment }}</view>
    </view>
    <view v-if="loaded && !list.length" class="card empty">你还没有提交过修改</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { onShow } from "@dcloudio/uni-app";
import { fetchMyChanges, type ChangeSummary } from "@/api/app";
import { appReady } from "@/utils/auth";
import { relTime } from "@/utils/time";

const list = ref<ChangeSummary[]>([]);
const loaded = ref(false);
const statusText = { pending: "审核中", approved: "已通过", rejected: "未通过" };
const statusClass = { pending: "gold", approved: "green", rejected: "red" };

onShow(async () => {
  await appReady;
  list.value = await fetchMyChanges();
  loaded.value = true;
});
</script>

<style lang="scss" scoped>
.changes {
  padding: 24rpx 32rpx 60rpx;
}

.small {
  font-size: 24rpx;
}

.item {
  margin-bottom: 20rpx;
  padding: 28rpx;

  .head {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .title {
    font-size: 32rpx;
  }

  .line {
    margin-top: 10rpx;
    font-size: 28rpx;

    .label {
      margin-right: 12rpx;
      color: $kl-ink-2;
    }

    .before {
      color: $kl-ink-3;
    }
  }

  .reason {
    margin-top: 12rpx;
    padding: 12rpx 20rpx;
    border-radius: 10rpx;
    background: #fbeeea;
    color: $kl-primary;
    font-size: 26rpx;
  }
}
</style>
