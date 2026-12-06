<template>
  <view class="login">
    <view class="brand">
      <view class="seal serif">脉</view>
      <view class="brand-name serif">承脉</view>
      <view class="brand-sub">记录家族脉络，连结每一位家人</view>
    </view>

    <view v-if="devEnabled" class="card dev">
      <view class="dev-title">开发登录</view>
      <view class="dev-note">本地测试用：选择谱中的一个人，以他的身份进入。正式环境通过微信登录，不会出现此页。</view>
      <view class="owner-row">
        <text>以谱主身份登录</text>
        <switch :checked="asOwner" color="#A23B2C" @change="(e: any) => (asOwner = e.detail.value)" />
      </view>
      <view v-for="group in groups" :key="group.gen" class="group">
        <view class="group-title serif">{{ genLabel(group.gen) }}</view>
        <view class="chips">
          <view v-for="p in group.list" :key="p.personId" class="chip" :class="{ dead: !p.alive }" @tap="pick(p)">
            {{ p.name }}<text class="chip-sub">{{ p.rankLabel }}</text>
          </view>
        </view>
      </view>
    </view>

    <view v-else-if="loaded" class="card dev">
      <view class="dev-title">无法登录</view>
      <view class="dev-note">请在微信中打开承脉小程序。如果你在微信中仍看到此页，请联系谱主确认服务器的微信配置。</view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import { onLoad } from "@dcloudio/uni-app";
import { fetchDevPersons, devLogin, type DevPerson } from "@/api/app";
import { saveToken, clearToken } from "@/utils/auth";
import { clearFamilyCache, genLabel } from "@/utils/family";

const persons = ref<DevPerson[]>([]);
const devEnabled = ref(false);
const loaded = ref(false);
const asOwner = ref(false);

const groups = computed(() => {
  const map = new Map<number, DevPerson[]>();
  persons.value.forEach((p) => {
    if (!map.has(p.generation)) map.set(p.generation, []);
    map.get(p.generation)!.push(p);
  });
  return [...map.entries()].sort((a, b) => a[0] - b[0]).map(([gen, list]) => ({ gen, list }));
});

onLoad(async () => {
  try {
    persons.value = await fetchDevPersons();
    devEnabled.value = true;
  } catch {
    devEnabled.value = false;
  } finally {
    loaded.value = true;
  }
});

async function pick(p: DevPerson) {
  clearToken();
  clearFamilyCache();
  uni.showLoading({ title: "登录中" });
  try {
    const res = await devLogin(p.personId, asOwner.value);
    saveToken(res.token);
    uni.switchTab({ url: "/pages/home/index" });
  } finally {
    uni.hideLoading();
  }
}
</script>

<style lang="scss" scoped>
.login {
  min-height: 100vh;
  padding: 80rpx 32rpx 60rpx;
  box-sizing: border-box;
}

.brand {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 56rpx;

  .seal {
    width: 120rpx;
    height: 120rpx;
    line-height: 120rpx;
    text-align: center;
    border-radius: 20rpx;
    background: $kl-primary;
    color: #fff;
    font-size: 64rpx;
  }

  .brand-name {
    margin-top: 24rpx;
    font-size: 48rpx;
    font-weight: 600;
  }

  .brand-sub {
    margin-top: 8rpx;
    color: $kl-ink-2;
    font-size: 28rpx;
  }
}

.dev {
  padding: 32rpx;
}

.dev-title {
  font-size: 34rpx;
  font-weight: 600;
}

.dev-note {
  margin: 8rpx 0 24rpx;
  font-size: 26rpx;
  color: $kl-ink-3;
}

.owner-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 0;
  border-top: 1rpx solid $kl-border-soft;
  border-bottom: 1rpx solid $kl-border-soft;
  margin-bottom: 12rpx;
}

.group-title {
  margin: 24rpx 0 12rpx;
  color: $kl-ink-2;
  font-size: 28rpx;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.chip {
  display: flex;
  align-items: center;
  min-height: 80rpx;
  padding: 0 24rpx;
  border-radius: 12rpx;
  background: $kl-surface-mid;
  font-size: 30rpx;

  .chip-sub {
    margin-left: 8rpx;
    font-size: 22rpx;
    color: $kl-ink-3;
  }

  &.dead {
    opacity: 0.6;
  }
}
</style>
