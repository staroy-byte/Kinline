<template>
  <view class="audit">
    <view class="card stats">
      <view class="stat"><text class="muted">待审核</text><text class="num red serif">{{ data?.pending ?? 0 }}</text></view>
      <view class="divider"></view>
      <view class="stat"><text class="muted">今日已处理</text><text class="num gold serif">{{ data?.processedToday ?? 0 }}</text></view>
    </view>

    <view class="tabs">
      <view class="tab" :class="{ on: tab === 'join' }" @tap="tab = 'join'">加入申请（{{ data?.joins.length ?? 0 }}）</view>
      <view class="tab" :class="{ on: tab === 'change' }" @tap="tab = 'change'">信息修改（{{ data?.changes.length ?? 0 }}）</view>
    </view>

    <template v-if="tab === 'join'">
      <view v-for="j in data?.joins ?? []" :key="j.memberId" class="card item">
        <view class="item-head">
          <view class="avatar serif">{{ j.nickname.slice(0, 1) }}</view>
          <view>
            <view class="nick">{{ j.nickname }}</view>
            <view class="muted small">微信昵称</view>
          </view>
          <text class="tag" :class="j.applyType === 'claim' ? 'red' : 'gold'">{{ j.applyType === "claim" ? "认领身份" : "申请建档" }}</text>
        </view>
        <view class="lines">
          <view v-for="(l, i) in j.lines" :key="i" class="line"><text class="muted">{{ l.label }}</text><text class="strong">{{ l.after }}</text></view>
          <view class="line"><text class="muted">申请时间</text><text>{{ j.createTime }}</text></view>
        </view>
        <view class="ops">
          <view class="btn soft" @tap="decideJoin(j.memberId, false)">拒绝</view>
          <view class="btn primary" @tap="decideJoin(j.memberId, true)">通过</view>
        </view>
      </view>
      <view v-if="data && !data.joins.length" class="empty">没有待审核的加入申请</view>
    </template>

    <template v-else>
      <view v-for="c in data?.changes ?? []" :key="c.requestId" class="card item">
        <view class="item-head col">
          <view class="row-between">
            <text class="change-title serif">{{ c.title }}</text>
            <text class="muted small">{{ relTime(c.createTime) }}</text>
          </view>
          <view class="small">修改对象：<text class="link" @tap="goPerson(c.anchorPersonId)">{{ c.anchorText }}</text></view>
          <view v-if="c.submitterName" class="small muted">提交人：{{ c.submitterName }}</view>
        </view>
        <view v-for="(l, i) in c.lines" :key="i" class="diff">
          <view class="diff-label">{{ l.label }}</view>
          <view class="diff-body">
            <text v-if="l.before != null" class="before">{{ l.before }}</text>
            <text v-if="l.before != null" class="arrow">→</text>
            <text class="after">{{ l.after }}</text>
          </view>
        </view>
        <view v-if="c.note" class="source">信息来源：{{ c.note }}</view>
        <view class="ops">
          <view class="btn soft" @tap="decideChange(c.requestId, false)">驳回</view>
          <view class="btn primary" @tap="decideChange(c.requestId, true)">通过</view>
        </view>
      </view>
      <view v-if="data && !data.changes.length" class="empty">没有待审核的信息修改</view>
    </template>
  </view>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { onLoad, onPullDownRefresh } from "@dcloudio/uni-app";
import { fetchAudit, reviewChange, reviewJoin, type AuditOverview, type Id } from "@/api/app";
import { appReady } from "@/utils/auth";
import { clearFamilyCache } from "@/utils/family";
import { relTime } from "@/utils/time";

const data = ref<AuditOverview>();
const tab = ref<"join" | "change">("join");

async function load() {
  await appReady;
  data.value = await fetchAudit();
  if (!data.value.joins.length && data.value.changes.length) tab.value = "change";
}

onLoad(load);
onPullDownRefresh(async () => {
  try {
    await load();
  } finally {
    uni.stopPullDownRefresh();
  }
});

async function askComment(approve: boolean) {
  if (approve) return { ok: true, comment: "" };
  const res: any = await uni.showModal({ title: "驳回原因", editable: true, placeholderText: "可不填，会告知申请人" } as any);
  return { ok: !!res.confirm, comment: res.content || "" };
}

async function decideJoin(id: Id, approve: boolean) {
  const { ok, comment } = await askComment(approve);
  if (!ok) return;
  await reviewJoin(id, approve, comment);
  uni.showToast({ title: approve ? "已通过" : "已拒绝", icon: "none" });
  clearFamilyCache();
  await load();
}

async function decideChange(id: Id, approve: boolean) {
  const { ok, comment } = await askComment(approve);
  if (!ok) return;
  await reviewChange(id, approve, comment);
  uni.showToast({ title: approve ? "已通过并写入家谱" : "已驳回", icon: "none" });
  clearFamilyCache();
  await load();
}

const goPerson = (id: Id) => uni.navigateTo({ url: `/pages/person/detail?id=${id}` });
</script>

<style lang="scss" scoped>
.audit {
  padding: 24rpx 32rpx 60rpx;
}

.red { color: $kl-primary; }
.gold { color: #85602a; }
.small { font-size: 24rpx; }
.strong { font-weight: 600; }

.stats {
  display: flex;
  align-items: center;
  padding: 28rpx 0;

  .stat {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    font-size: 26rpx;
  }

  .num {
    font-size: 52rpx;
  }

  .divider {
    width: 2rpx;
    height: 80rpx;
    background: $kl-border;
  }
}

.tabs {
  display: flex;
  margin: 28rpx 0;
  padding: 8rpx;
  border-radius: 16rpx;
  background: $kl-surface-mid;

  .tab {
    flex: 1;
    padding: 18rpx 0;
    border-radius: 12rpx;
    text-align: center;
    font-size: 28rpx;
    color: $kl-ink-2;

    &.on {
      background: $kl-surface;
      color: $kl-primary;
      font-weight: 600;
    }
  }
}

.item {
  margin-bottom: 24rpx;
  padding: 28rpx;

  .item-head {
    display: flex;
    align-items: center;
    gap: 20rpx;

    &.col {
      flex-direction: column;
      align-items: stretch;
      gap: 6rpx;
    }
  }

  .avatar {
    width: 80rpx;
    height: 80rpx;
    line-height: 80rpx;
    border-radius: 50%;
    background: #efe5d2;
    color: #85602a;
    text-align: center;
    font-size: 34rpx;
  }

  .nick {
    font-size: 32rpx;
  }

  .tag {
    margin-left: auto;
  }

  .row-between {
    display: flex;
    justify-content: space-between;
    align-items: baseline;
  }

  .change-title {
    font-size: 34rpx;
  }

  .link {
    color: $kl-primary;
  }

  .lines {
    margin-top: 20rpx;
    padding: 16rpx 24rpx;
    border-radius: 12rpx;
    background: $kl-surface-mid;
  }

  .line {
    display: flex;
    justify-content: space-between;
    gap: 20rpx;
    padding: 10rpx 0;
    font-size: 28rpx;
  }

  .diff {
    margin-top: 16rpx;
    padding: 16rpx 24rpx;
    border-radius: 12rpx;
    background: $kl-surface-mid;

    .diff-label {
      font-size: 24rpx;
      color: $kl-ink-2;
      font-weight: 600;
    }

    .diff-body {
      margin-top: 6rpx;
      font-size: 28rpx;
    }

    .before {
      color: $kl-ink-3;
      text-decoration: line-through;
    }

    .arrow {
      margin: 0 12rpx;
      color: $kl-primary;
    }

    .after {
      padding: 2rpx 12rpx;
      border-radius: 8rpx;
      background: #f3ddd7;
      color: $kl-primary;
    }
  }

  .source {
    margin-top: 16rpx;
    font-size: 24rpx;
    color: $kl-ink-2;
  }

  .ops {
    display: flex;
    gap: 20rpx;
    margin-top: 24rpx;

    .btn {
      flex: 1;
    }

    .btn.soft {
      flex: 0.8;
    }
  }
}
</style>
