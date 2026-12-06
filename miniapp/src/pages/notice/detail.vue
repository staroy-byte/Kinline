<template>
  <view v-if="d" class="detail">
    <view class="title serif">{{ d.title }}</view>
    <view class="author-box">
      <view class="avatar serif">{{ d.author.name.slice(0, 1) }}</view>
      <view>
        <view class="author-name">{{ d.author.owner ? "谱主 · " : "" }}{{ d.author.name }}</view>
        <view class="muted small">{{ d.createTime }}</view>
      </view>
      <text v-if="d.canManage" class="delete" @tap="removeNotice">删除</text>
    </view>

    <view class="content">{{ d.content }}</view>

    <view class="like-box">
      <view class="like-btn" :class="{ on: d.liked }" @tap="like">{{ d.liked ? "♥" : "♡" }} 赞 {{ d.likeCount }}</view>
      <view v-if="d.likerNames.length" class="likers muted">
        {{ d.likerNames.join("、") }}{{ d.likeCount > d.likerNames.length ? ` 等 ${d.likeCount} 位族人` : "" }}点赞
      </view>
    </view>

    <view class="section-title comments-title">评论（{{ d.comments.length }}）</view>
    <view v-for="c in d.comments" :key="c.commentId" class="card comment">
      <view class="c-head">
        <view class="c-avatar serif">{{ c.author.name.slice(-1) }}</view>
        <view>
          <view>
            <text class="c-name">{{ c.author.name }}</text>
            <text v-if="relationOf(c.author.personId)" class="tag gold">{{ relationOf(c.author.personId) }}</text>
          </view>
          <view class="muted small">{{ relTime(c.createTime) }}</view>
        </view>
        <text v-if="c.mine || d.canManage" class="c-del" @tap="removeComment(c.commentId)">删除</text>
      </view>
      <view class="c-content">{{ c.content }}</view>
    </view>
    <view v-if="!d.comments.length" class="empty">还没有评论</view>

    <view class="bar">
      <input
        v-model="draft"
        class="input"
        :disabled="!d.canComment"
        :placeholder="d.canComment ? '写评论…' : '谱主暂时关闭了评论'"
        confirm-type="send"
        maxlength="300"
        @confirm="send"
      />
      <view class="bar-like" :class="{ on: d.liked }" @tap="like">{{ d.liked ? "♥" : "♡" }}<text>{{ d.likeCount }}</text></view>
      <view class="send" :class="{ disabled: !draft.trim() || !d.canComment }" @tap="send">发送</view>
    </view>
  </view>
  <view v-else class="empty">加载中…</view>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { onLoad } from "@dcloudio/uni-app";
import { addComment, deleteComment, deleteNotice, fetchNotice, toggleLike, type Id, type NoticeDetail } from "@/api/app";
import { appReady } from "@/utils/auth";
import { loadFamily } from "@/utils/family";
import { kinship } from "@/utils/kinship";
import { relTime } from "@/utils/time";

const d = ref<NoticeDetail>();
const draft = ref("");
const relations = ref<Record<string, string>>({});
let id: Id = "";

async function load() {
  d.value = await fetchNotice(id);
  try {
    const fam = await loadFamily();
    const me = fam.tree.meId;
    const map: Record<string, string> = {};
    if (me != null) {
      d.value.comments.forEach((c) => {
        if (c.author.personId == null) return;
        const k = kinship(fam.tree.nodes, me, c.author.personId);
        if (k && k.exact && k.term !== "本人") map[String(c.author.personId)] = k.term;
      });
    }
    relations.value = map;
  } catch {
    relations.value = {};
  }
}

const relationOf = (pid?: Id) => (pid == null ? "" : relations.value[String(pid)] ?? "");

onLoad(async (q) => {
  await appReady;
  id = q?.id as string;
  await load();
});

async function like() {
  if (!d.value) return;
  d.value.likeCount = await toggleLike(id);
  d.value.liked = !d.value.liked;
}

async function send() {
  const text = draft.value.trim();
  if (!text || !d.value?.canComment) return;
  await addComment(id, text);
  draft.value = "";
  uni.showToast({ title: "已发送", icon: "none" });
  await load();
}

async function removeComment(cid: Id) {
  const { confirm } = await uni.showModal({ title: "删除评论", content: "确定删除这条评论吗？" });
  if (!confirm) return;
  await deleteComment(cid);
  await load();
}

async function removeNotice() {
  const { confirm } = await uni.showModal({ title: "删除通知", content: "删除后族人将看不到这条通知，确定删除吗？" });
  if (!confirm) return;
  await deleteNotice(id);
  uni.navigateBack();
}
</script>

<style lang="scss" scoped>
.detail {
  padding: 24rpx 32rpx 180rpx;
}

.title {
  font-size: 44rpx;
  font-weight: 600;
  line-height: 1.4;
}

.small {
  font-size: 24rpx;
}

.author-box {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin: 24rpx 0;
  padding: 20rpx 24rpx;
  border-radius: 16rpx;
  background: $kl-surface-mid;

  .avatar {
    width: 72rpx;
    height: 72rpx;
    line-height: 72rpx;
    border-radius: 50%;
    background: $kl-primary;
    color: #fff;
    text-align: center;
  }

  .author-name {
    font-size: 28rpx;
    color: #85602a;
    font-weight: 600;
  }

  .delete {
    margin-left: auto;
    font-size: 26rpx;
    color: $kl-ink-3;
  }
}

.content {
  font-size: 32rpx;
  line-height: 1.9;
  white-space: pre-wrap;
}

.like-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin: 40rpx 0;
  padding: 32rpx;
  border-radius: 20rpx;
  background: $kl-surface-mid;

  .like-btn {
    padding: 16rpx 64rpx;
    border-radius: 48rpx;
    border: 2rpx solid $kl-primary;
    color: $kl-primary;
    font-size: 32rpx;

    &.on {
      background: $kl-primary;
      color: #fff;
    }
  }

  .likers {
    margin-top: 16rpx;
    font-size: 24rpx;
  }
}

.comments-title {
  margin-bottom: 20rpx;
}

.comment {
  margin-bottom: 20rpx;
  padding: 24rpx 28rpx;

  .c-head {
    display: flex;
    align-items: center;
    gap: 16rpx;
  }

  .c-avatar {
    width: 64rpx;
    height: 64rpx;
    line-height: 64rpx;
    border-radius: 50%;
    background: #efe5d2;
    color: #85602a;
    text-align: center;
  }

  .c-name {
    margin-right: 12rpx;
    font-weight: 600;
  }

  .c-del {
    margin-left: auto;
    font-size: 24rpx;
    color: $kl-ink-3;
  }

  .c-content {
    margin-top: 12rpx;
    padding-left: 80rpx;
    font-size: 30rpx;
  }
}

.bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 16rpx 24rpx calc(16rpx + env(safe-area-inset-bottom));
  background: rgba(247, 243, 234, 0.97);
  border-top: 1rpx solid $kl-border-soft;

  .input {
    flex: 1;
    height: 80rpx;
    padding: 0 28rpx;
    border-radius: 40rpx;
    background: $kl-surface;
    font-size: 30rpx;
  }

  .bar-like {
    display: flex;
    flex-direction: column;
    align-items: center;
    color: $kl-ink-2;
    font-size: 36rpx;
    line-height: 1;

    text {
      font-size: 20rpx;
    }

    &.on {
      color: $kl-primary;
    }
  }

  .send {
    padding: 18rpx 32rpx;
    border-radius: 40rpx;
    background: $kl-primary;
    color: #fff;
    font-size: 28rpx;

    &.disabled {
      opacity: 0.5;
    }
  }
}
</style>
