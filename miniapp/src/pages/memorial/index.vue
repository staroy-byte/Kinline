<template>
  <view class="memorial">
    <template v-if="m">
      <view class="top">
        <text class="visitors">● 今日 {{ m.visitorsToday }} 位族人前来缅怀</text>
      </view>

      <view class="portrait">
        <view class="frame">
          <view class="photo serif">{{ m.name.slice(-1) }}</view>
        </view>
        <view class="gen">{{ genLabel(m.generation) }} · 先祖</view>
        <view class="name serif">{{ m.name }}</view>
        <view class="life serif">{{ m.lifeText }}<text v-if="m.ageAtDeath">（享年 {{ m.ageAtDeath }} 岁）</text></view>
      </view>

      <view class="altar">
        <view class="altar-row">
          <text class="flower" :class="{ lit: m.flowers > 0 }">✲</text>
          <view class="lamp" :class="{ lit: m.lamps > 0 }">
            <view class="flame"></view>
            <view class="cup"></view>
          </view>
          <text class="flower" :class="{ lit: m.flowers > 0 }">✲</text>
        </view>
        <view class="altar-text">已献白菊 {{ m.flowers }} 朵 · 心灯 {{ m.lamps }} 盏 · 寄语 {{ m.messages }} 条</view>
      </view>

      <view class="actions">
        <view class="act" :class="{ done: m.flowerToday }" @tap="give('flower')">
          <view class="act-icon">❀</view>
          <text>{{ m.flowerToday ? "今日已献" : "献花" }}</text>
        </view>
        <view class="act" :class="{ done: m.lampToday }" @tap="give('lamp')">
          <view class="act-icon">✦</view>
          <text>{{ m.lampToday ? "今日已点" : "点灯" }}</text>
        </view>
        <view class="act" @tap="focusInput">
          <view class="act-icon">✎</view>
          <text>寄语</text>
        </view>
      </view>

      <view class="messages">
        <view class="msg-title serif">族人寄语</view>
        <view v-for="b in m.recent" :key="b.blessingId" class="msg">
          <view class="msg-head">
            <text class="msg-name">{{ b.author.name }}</text>
            <text v-if="relationOf(b.author.personId)" class="msg-rel">{{ relationOf(b.author.personId) }}</text>
            <text class="msg-time">{{ relTime(b.createTime) }}</text>
          </view>
          <view class="msg-body">{{ b.type === "message" ? b.message : b.type === "flower" ? "敬献了一束白菊" : "点亮了一盏心灯" }}</view>
        </view>
        <view v-if="!m.recent.length" class="msg-empty">还没有人来缅怀，你可以第一个献上心意</view>
      </view>

      <view class="bar">
        <input
          v-model="draft"
          class="input"
          :focus="inputFocus"
          :disabled="!m.commentEnabled"
          :placeholder="m.commentEnabled ? '写下想对他说的话……' : '谱主暂时关闭了寄语'"
          placeholder-class="ph"
          maxlength="200"
          confirm-type="send"
          @confirm="sendMessage"
          @blur="inputFocus = false"
        />
        <view class="send" @tap="sendMessage">发送</view>
      </view>
    </template>
    <view v-else class="loading">加载中…</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { onLoad } from "@dcloudio/uni-app";
import { bless, fetchMemorial, type Id, type Memorial } from "@/api/app";
import { appReady } from "@/utils/auth";
import { loadFamily, genLabel } from "@/utils/family";
import { kinship } from "@/utils/kinship";
import { relTime } from "@/utils/time";

const m = ref<Memorial>();
const draft = ref("");
const inputFocus = ref(false);
const relations = ref<Record<string, string>>({});
let personId: Id = "";

async function load() {
  m.value = await fetchMemorial(personId);
  try {
    const fam = await loadFamily();
    const me = fam.tree.meId;
    const map: Record<string, string> = {};
    if (me != null) {
      m.value.recent.forEach((b) => {
        if (b.author.personId == null) return;
        const k = kinship(fam.tree.nodes, me, b.author.personId);
        if (k && k.exact && k.term !== "本人") map[String(b.author.personId)] = k.term;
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
  personId = q?.id as string;
  await load();
});

async function give(type: "flower" | "lamp") {
  if (!m.value) return;
  if ((type === "flower" && m.value.flowerToday) || (type === "lamp" && m.value.lampToday)) {
    uni.showToast({ title: type === "flower" ? "今天已经献过花了" : "今天已经点过心灯了", icon: "none" });
    return;
  }
  await bless(personId, type);
  uni.showToast({ title: type === "flower" ? "已敬献白菊" : "已点亮心灯", icon: "none" });
  await load();
}

function focusInput() {
  inputFocus.value = false;
  setTimeout(() => (inputFocus.value = true), 50);
}

async function sendMessage() {
  const text = draft.value.trim();
  if (!text || !m.value?.commentEnabled) return;
  await bless(personId, "message", text);
  draft.value = "";
  uni.showToast({ title: "寄语已送达", icon: "none" });
  await load();
}
</script>

<style lang="scss" scoped>
.memorial {
  min-height: 100vh;
  padding: 24rpx 32rpx 180rpx;
  background: linear-gradient(180deg, #2a1d1a 0%, #3a201b 55%, #5a241c 100%);
  color: #efe3d2;
  box-sizing: border-box;
}

.loading {
  padding-top: 200rpx;
  text-align: center;
  color: #c9b49a;
}

.top {
  .visitors {
    display: inline-block;
    padding: 8rpx 24rpx;
    border-radius: 32rpx;
    border: 1rpx solid rgba(214, 173, 114, 0.4);
    background: rgba(255, 255, 255, 0.05);
    font-size: 24rpx;
    color: #e9d3ae;
  }
}

.portrait {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: 40rpx;

  .frame {
    padding: 20rpx;
    border-radius: 12rpx;
    background: linear-gradient(135deg, #8a6a3a, #4d3820);
    box-shadow: 0 16rpx 40rpx rgba(0, 0, 0, 0.4);
  }

  .photo {
    width: 280rpx;
    height: 340rpx;
    line-height: 340rpx;
    border: 6rpx solid #e8e2d4;
    background: linear-gradient(180deg, #8d877b, #4f4a42);
    color: #f3eee2;
    text-align: center;
    font-size: 120rpx;
  }

  .gen {
    margin-top: 32rpx;
    padding: 4rpx 20rpx;
    border-radius: 20rpx;
    background: rgba(255, 255, 255, 0.08);
    font-size: 24rpx;
    color: #d8c3a5;
  }

  .name {
    margin-top: 12rpx;
    font-size: 52rpx;
    letter-spacing: 8rpx;
    color: #fff;
  }

  .life {
    margin-top: 6rpx;
    font-size: 30rpx;
    color: #e0b878;
  }
}

.altar {
  margin-top: 48rpx;
  padding: 36rpx 24rpx 28rpx;
  border-radius: 24rpx;
  background: rgba(0, 0, 0, 0.22);
  border: 1rpx solid rgba(214, 173, 114, 0.18);
  text-align: center;

  .altar-row {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 56rpx;
  }

  .flower {
    font-size: 56rpx;
    color: #8c8070;

    &.lit {
      color: #f6f1e6;
      text-shadow: 0 0 16rpx rgba(255, 240, 210, 0.6);
    }
  }

  .lamp {
    display: flex;
    flex-direction: column;
    align-items: center;

    .flame {
      width: 20rpx;
      height: 34rpx;
      border-radius: 50% 50% 50% 50% / 60% 60% 40% 40%;
      background: #6d5c45;
    }

    .cup {
      width: 44rpx;
      height: 30rpx;
      margin-top: 4rpx;
      border-radius: 0 0 12rpx 12rpx;
      background: #a88a5a;
    }

    &.lit .flame {
      background: radial-gradient(circle at 50% 70%, #fff6d8, #ffc35a 60%, #f08a24);
      box-shadow: 0 0 30rpx 10rpx rgba(255, 190, 90, 0.45);
    }
  }

  .altar-text {
    margin-top: 20rpx;
    font-size: 26rpx;
    color: #e0b878;
  }
}

.actions {
  display: flex;
  justify-content: space-around;
  margin-top: 48rpx;

  .act {
    display: flex;
    flex-direction: column;
    align-items: center;
    font-size: 28rpx;
    color: #efe3d2;

    &.done {
      opacity: 0.6;
    }
  }

  .act-icon {
    width: 104rpx;
    height: 104rpx;
    line-height: 104rpx;
    margin-bottom: 12rpx;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.12);
    text-align: center;
    font-size: 44rpx;
  }
}

.messages {
  margin-top: 56rpx;

  .msg-title {
    margin-bottom: 20rpx;
    font-size: 34rpx;
    color: #fff;
  }

  .msg {
    margin-bottom: 16rpx;
    padding: 24rpx;
    border-radius: 16rpx;
    background: rgba(255, 255, 255, 0.06);
  }

  .msg-head {
    display: flex;
    align-items: center;
    gap: 12rpx;
    font-size: 26rpx;
  }

  .msg-name {
    color: #fff;
    font-weight: 600;
  }

  .msg-rel {
    padding: 0 10rpx;
    border-radius: 6rpx;
    background: rgba(224, 184, 120, 0.2);
    color: #e0b878;
    font-size: 22rpx;
  }

  .msg-time {
    margin-left: auto;
    color: #a8957d;
    font-size: 22rpx;
  }

  .msg-body {
    margin-top: 8rpx;
    font-size: 30rpx;
    line-height: 1.7;
  }

  .msg-empty {
    padding: 32rpx 0;
    text-align: center;
    font-size: 26rpx;
    color: #a8957d;
  }
}

.bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 16rpx;
  padding: 20rpx 32rpx calc(20rpx + env(safe-area-inset-bottom));
  background: rgba(42, 20, 16, 0.96);
  border-top: 1rpx solid rgba(214, 173, 114, 0.2);

  .input {
    flex: 1;
    height: 84rpx;
    padding: 0 28rpx;
    border-radius: 42rpx;
    background: rgba(255, 255, 255, 0.08);
    color: #fff;
    font-size: 30rpx;
  }

  .send {
    padding: 0 36rpx;
    line-height: 84rpx;
    border-radius: 42rpx;
    background: #b0453a;
    color: #fff;
    font-size: 28rpx;
  }
}
</style>

<style lang="scss">
.ph {
  color: rgba(239, 227, 210, 0.45);
}
</style>
