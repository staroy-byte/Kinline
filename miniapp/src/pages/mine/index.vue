<template>
  <view v-if="me" class="mine">
    <!-- 个人卡 -->
    <view class="card profile" @tap="me.person && goPerson(me.person.personId)">
      <view class="avatar serif">{{ me.person?.name.slice(-1) || "?" }}</view>
      <view>
        <view class="p-name">
          <text class="serif">{{ me.person?.name || "未认领" }}</text>
          <text v-if="me.owner" class="owner">谱主</text>
        </view>
        <view class="p-sub">{{ me.person ? `${genLabel(me.person.generation)} · ${me.person.rankLabel}` : "还没有认领谱中的人物" }}</view>
      </view>
    </view>

    <!-- 审核中心（谱主） -->
    <view v-if="me.owner" class="card audit">
      <view class="audit-head">
        <text class="audit-title serif">审核中心</text>
        <text class="audit-count">{{ me.pendingAudit }} 条待审</text>
        <view class="audit-btn" @tap="goAudit">去处理 →</view>
      </view>
      <view class="muted audit-note">族人的加入申请与资料修改都在这里审核。</view>
    </view>

    <!-- 快捷 -->
    <view class="quick">
      <view class="card q" @tap="goTree">
        <view class="q-icon red">◎</view>
        <text>我在族谱中的位置</text>
      </view>
      <view class="card q" @tap="me.person && goPerson(me.person.personId)">
        <view class="q-icon gold">亲</view>
        <text>我的直系亲属</text>
      </view>
      <view class="card q" @tap="goChanges">
        <view class="q-icon olive">✎</view>
        <text>我提交的修改</text>
      </view>
    </view>

    <!-- 设置 -->
    <view class="card settings">
      <view class="set-row">
        <view class="set-icon gold">寿</view>
        <view class="set-text">
          <view class="set-title serif">生日提醒</view>
          <view class="set-sub">直系亲属农历生日前 1 天和当天，通过微信提醒你</view>
          <view v-if="me.reminderRemaining > 0" class="set-quota">还可收到 {{ me.reminderRemaining }} 次提醒，点右侧可继续增加</view>
        </view>
        <switch :key="remindKey" :checked="me.reminderRemaining > 0" color="#A23B2C" @change="onRemindSwitch" />
      </view>
      <view class="set-row">
        <view class="set-icon red">隐</view>
        <view class="set-text">
          <view class="set-title serif">隐藏我的生日</view>
          <view class="set-sub">开启后其他族人看不到你的生日，也不会收到你的生日提醒</view>
        </view>
        <switch :checked="!!me.person?.birthdayHidden" :disabled="!me.person" color="#A23B2C" @change="toggleHidden" />
      </view>
    </view>

    <view class="card links">
      <view class="link-row" @tap="showInfo('隐私说明', '家谱内容仅对通过谱主审核的本家族成员可见。隐藏生日后，其他族人看不到你的生日，系统也不会为你推送生日提醒。')">
        <view class="set-icon olive">锁</view>
        <view class="set-text">
          <view class="set-title serif">隐私说明</view>
          <view class="set-sub">家谱内容仅对通过审核的本家族成员可见</view>
        </view>
        <text class="chev">›</text>
      </view>
      <view class="link-row" @tap="showInfo('联系谱主', '资料补充、身份核对有问题，可直接联系谱主。')">
        <view class="set-icon olive">谱</view>
        <view class="set-text">
          <view class="set-title serif">联系谱主</view>
          <view class="set-sub">资料补充、身份核对有问题可直接联系谱主</view>
        </view>
        <text class="chev">›</text>
      </view>
      <view class="link-row" @tap="showInfo('关于承脉', '承脉 KinLine：记录家族脉络，连结每一位家人。')">
        <view class="set-icon olive">脉</view>
        <view class="set-text">
          <view class="set-title serif">关于承脉</view>
          <view class="set-sub">记录家族脉络，连结每一位家人</view>
        </view>
        <text class="chev">›</text>
      </view>
    </view>

    <view class="logout" @tap="doLogout">退出登录</view>
  </view>
  <view v-else class="empty">加载中…</view>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { onLoad, onPullDownRefresh, onShow } from "@dcloudio/uni-app";
import { fetchMe, setBirthdayHidden, logout, subscribeReminder, type Id, type Me } from "@/api/app";
import { appReady, clearToken } from "@/utils/auth";
import { clearFamilyCache, genLabel } from "@/utils/family";

const me = ref<Me>();
const remindKey = ref(0);

async function load() {
  await appReady;
  me.value = await fetchMe();
}

onLoad(load);
onShow(() => {
  if (me.value) load();
});
onPullDownRefresh(async () => {
  try {
    await load();
  } finally {
    uni.stopPullDownRefresh();
  }
});

async function toggleHidden(e: any) {
  const hidden = !!e.detail.value;
  await setBirthdayHidden(hidden);
  if (me.value?.person) me.value.person.birthdayHidden = hidden;
  clearFamilyCache();
  uni.showToast({ title: hidden ? "已隐藏生日" : "已公开生日", icon: "none" });
}

/**
 * 微信订阅消息是一次性的：每授权一次，可以收到一条提醒。
 * 所以开关每次点亮都去请求一次授权，并把次数累计到服务器。
 */
async function onRemindSwitch() {
  if (!me.value) return;
  const tpl = me.value.birthdayTemplateId;
  // 开关的显示以服务器次数为准：重新渲染一次，撤销用户这次拨动
  remindKey.value++;
  if (!tpl) {
    uni.showToast({ title: "服务器还没有配置生日提醒模板，请联系谱主", icon: "none" });
    return;
  }
  // #ifdef MP-WEIXIN
  try {
    const res: any = await uni.requestSubscribeMessage({ tmplIds: [tpl] } as any);
    if (res[tpl] === "accept") {
      me.value.reminderRemaining = await subscribeReminder();
      uni.showToast({ title: "已开启，生日前会提醒你", icon: "none" });
    } else {
      uni.showToast({ title: "没有授权，无法发送提醒", icon: "none" });
    }
  } catch {
    uni.showToast({ title: "授权失败，请稍后重试", icon: "none" });
  }
  // #endif
  // #ifndef MP-WEIXIN
  uni.showToast({ title: "请在微信小程序中开启生日提醒", icon: "none" });
  // #endif
}
const goAudit = () => uni.navigateTo({ url: "/pages/audit/index" });
const goChanges = () => uni.navigateTo({ url: "/pages/changes/index" });
const showInfo = (title: string, content: string) => uni.showModal({ title, content, showCancel: false, confirmText: "知道了" });
const goPerson = (id: Id) => uni.navigateTo({ url: `/pages/person/detail?id=${id}` });
const goTree = () => uni.switchTab({ url: "/pages/tree/index" });

async function doLogout() {
  await logout().catch(() => undefined);
  clearToken();
  clearFamilyCache();
  uni.reLaunch({ url: "/pages/login/index" });
}
</script>

<style lang="scss" scoped>
.mine {
  padding: 24rpx 32rpx 60rpx;
}

.profile {
  display: flex;
  align-items: center;
  gap: 28rpx;
  padding: 32rpx;
  background: linear-gradient(135deg, #fffcf7 0%, #f6ecdc 100%);

  .avatar {
    width: 128rpx;
    height: 128rpx;
    line-height: 128rpx;
    border-radius: 50%;
    border: 4rpx solid #c9a56c;
    background: #efe5d2;
    color: #85602a;
    text-align: center;
    font-size: 56rpx;
  }

  .p-name {
    font-size: 44rpx;
  }

  .owner {
    margin-left: 12rpx;
    padding: 2rpx 12rpx;
    border-radius: 6rpx;
    background: $kl-primary;
    color: #fff;
    font-size: 22rpx;
    vertical-align: 6rpx;
  }

  .p-sub {
    font-size: 28rpx;
    color: $kl-ink-2;
  }
}

.audit {
  margin-top: 24rpx;
  padding: 28rpx;
  border-top: 6rpx solid $kl-primary;

  .audit-head {
    display: flex;
    align-items: center;
    gap: 16rpx;
  }

  .audit-title {
    font-size: 36rpx;
  }

  .audit-count {
    padding: 2rpx 16rpx;
    border-radius: 20rpx;
    background: #8a2e20;
    color: #fff;
    font-size: 24rpx;
  }

  .audit-btn {
    margin-left: auto;
    padding: 12rpx 24rpx;
    border-radius: 12rpx;
    background: #8a2e20;
    color: #fff;
    font-size: 26rpx;
  }

  .audit-note {
    margin-top: 12rpx;
    font-size: 24rpx;
  }
}

.quick {
  display: flex;
  gap: 16rpx;
  margin-top: 24rpx;

  .q {
    flex: 1;
    padding: 24rpx 20rpx;
    font-size: 28rpx;
    line-height: 1.4;
  }

  .q-icon {
    width: 64rpx;
    height: 64rpx;
    line-height: 64rpx;
    margin-bottom: 20rpx;
    border-radius: 14rpx;
    text-align: center;
    font-family: $kl-font-serif;

    &.red { background: #f8e0db; color: $kl-primary; }
    &.gold { background: #f6e5c4; color: #85602a; }
    &.olive { background: #ece6d6; color: $kl-ink-deep; }
  }
}

.settings,
.links {
  margin-top: 24rpx;
  padding: 0 28rpx;
}

.set-row,
.link-row {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 28rpx 0;
  border-bottom: 1rpx solid $kl-border-soft;

  &:last-child {
    border-bottom: none;
  }
}

.set-icon {
  flex-shrink: 0;
  width: 64rpx;
  height: 64rpx;
  line-height: 64rpx;
  border-radius: 50%;
  text-align: center;
  font-family: $kl-font-serif;
  font-size: 28rpx;

  &.red { background: #f8e0db; color: $kl-primary; }
  &.gold { background: #f6e5c4; color: #85602a; }
  &.olive { background: #ece6d6; color: $kl-ink-deep; }
}

.set-text {
  flex: 1;
}

.set-title {
  font-size: 32rpx;
}

.set-sub {
  font-size: 24rpx;
  color: $kl-ink-2;
}

.set-quota {
  margin-top: 4rpx;
  font-size: 22rpx;
  color: #85602a;
}

.chev {
  font-size: 36rpx;
  color: $kl-ink-3;
}

.logout {
  margin-top: 40rpx;
  text-align: center;
  color: $kl-ink-3;
  font-size: 28rpx;
}
</style>
