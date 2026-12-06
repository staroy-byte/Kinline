<template>
  <view class="notices">
    <view class="top">
      <text class="muted">家族日常事务通知</text>
      <view v-if="isOwner" class="publish" @tap="goPublish">✎ 发布</view>
    </view>

    <view v-for="n in list" :key="n.postId" class="card item" @tap="open(n.postId)">
      <view class="head">
        <view class="avatar serif">{{ n.author.name.slice(0, 1) }}</view>
        <text class="author">{{ n.author.owner ? "谱主 · " : "" }}{{ n.author.name }}</text>
        <text class="time muted">{{ relTime(n.createTime) }}</text>
      </view>
      <view class="title serif">{{ n.title }}</view>
      <view class="excerpt">{{ n.excerpt }}</view>
      <view class="foot">
        <text :class="{ liked: n.liked }" @tap.stop="like(n)">{{ n.liked ? "♥" : "♡" }} {{ n.likeCount }}</text>
        <text>💬 {{ n.commentCount }}</text>
      </view>
    </view>

    <view v-if="loaded && !list.length" class="card empty">谱主还没有发布通知</view>
    <view v-if="list.length && noMore" class="end muted">没有更多了</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { onLoad, onPullDownRefresh, onReachBottom, onShow } from "@dcloudio/uni-app";
import { fetchMe, fetchNotices, toggleLike, type Id, type NoticeItem } from "@/api/app";
import { appReady } from "@/utils/auth";
import { relTime } from "@/utils/time";

const PAGE = 10;
const list = ref<NoticeItem[]>([]);
const page = ref(1);
const noMore = ref(false);
const loaded = ref(false);
const isOwner = ref(false);

async function load(reset = true) {
  await appReady;
  if (reset) {
    page.value = 1;
    noMore.value = false;
  }
  const rows = await fetchNotices(page.value, PAGE);
  list.value = reset ? rows : [...list.value, ...rows];
  noMore.value = rows.length < PAGE;
  loaded.value = true;
}

onLoad(async () => {
  await load();
  isOwner.value = (await fetchMe()).owner;
});
onShow(() => {
  if (loaded.value) load();
});
onPullDownRefresh(async () => {
  try {
    await load();
  } finally {
    uni.stopPullDownRefresh();
  }
});
onReachBottom(() => {
  if (noMore.value) return;
  page.value++;
  load(false);
});

async function like(n: NoticeItem) {
  n.likeCount = await toggleLike(n.postId);
  n.liked = !n.liked;
}

const open = (id: Id) => uni.navigateTo({ url: `/pages/notice/detail?id=${id}` });
const goPublish = () => uni.navigateTo({ url: "/pages/notice/edit" });
</script>

<style lang="scss" scoped>
.notices {
  padding: 24rpx 32rpx 60rpx;
}

.top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20rpx;
  font-size: 28rpx;

  .publish {
    padding: 12rpx 28rpx;
    border-radius: 32rpx;
    background: $kl-primary;
    color: #fff;
    font-size: 28rpx;
  }
}

.item {
  margin-bottom: 24rpx;
  padding: 28rpx;

  .head {
    display: flex;
    align-items: center;
    gap: 16rpx;
  }

  .avatar {
    width: 64rpx;
    height: 64rpx;
    line-height: 64rpx;
    border-radius: 50%;
    background: $kl-primary;
    color: #fff;
    text-align: center;
    font-size: 30rpx;
  }

  .author {
    font-size: 28rpx;
    font-weight: 600;
  }

  .time {
    margin-left: auto;
    font-size: 24rpx;
  }

  .title {
    margin-top: 16rpx;
    font-size: 36rpx;
    font-weight: 600;
  }

  .excerpt {
    margin-top: 8rpx;
    font-size: 30rpx;
    color: $kl-ink-2;
    display: -webkit-box;
    -webkit-line-clamp: 3;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  .foot {
    display: flex;
    justify-content: flex-end;
    gap: 40rpx;
    margin-top: 20rpx;
    padding-top: 20rpx;
    border-top: 1rpx solid $kl-border-soft;
    font-size: 28rpx;
    color: $kl-ink-2;

    .liked {
      color: $kl-primary;
    }
  }
}

.end {
  text-align: center;
  font-size: 24rpx;
}
</style>
