<template>
  <view v-if="d" class="detail" :class="{ deceased: !p.alive }">
    <!-- 头部 -->
    <view class="head">
      <view class="avatar serif">
        {{ p.name.slice(-1) }}
        <view class="status" :class="{ dead: !p.alive }">● {{ p.alive ? "在世" : "已故" }}</view>
      </view>
      <view class="name serif">{{ p.name }}</view>
      <view class="rank" :class="{ plain: !p.alive }">
        {{ genLabel(p.generation) }}{{ p.rankLabel ? " · " + p.rankLabel : "" }}{{ isDaughter ? "（入一代）" : "" }}
      </view>
      <view v-if="!p.alive" class="life card">
        <view class="life-years serif">
          {{ p.lifeText }}<text v-if="d.ageAtDeath" class="age">（享年 {{ d.ageAtDeath }} 岁）</text>
        </view>
        <view v-if="d.birthGanZhi || d.deathGanZhi" class="life-gz">农历 {{ d.birthGanZhi || "？" }}年 — {{ d.deathGanZhi || "？" }}年</view>
      </view>
    </view>

    <!-- 与我的关系 -->
    <view v-if="kin && !d.isMe" class="card relation" @tap="openRelation">
      <view class="rel-top">
        <text class="rel-lead">{{ p.gender === "M" ? "他" : "她" }}是你的</text>
        <text class="rel-term serif">{{ kin.term }}</text>
        <text class="rel-link">查看关系路径 ›</text>
      </view>
      <view class="path">
        <template v-for="(label, i) in kin.pathLabels" :key="i">
          <text v-if="i > 0" class="arrow">→</text>
          <text class="chip" :class="{ last: i === kin.pathLabels.length - 1 }">{{ i === kin.pathLabels.length - 1 ? `${label}（${p.name}）` : label }}</text>
        </template>
      </view>
    </view>
    <view v-else-if="d.isMe" class="card relation me-card">这是你本人的资料</view>

    <!-- 缅怀追思（已故） -->
    <view v-if="!p.alive && d.blessings" class="card memorial">
      <view class="mem-head">
        <view class="section-title">缅怀追思</view>
        <text class="muted mem-stat">{{ d.blessings.flowers }} 献花 · {{ d.blessings.lamps }} 心灯 · {{ d.blessings.messages }} 寄语</text>
      </view>
      <view class="mem-actions">
        <view class="mem-btn" @tap="goMemorial"><text class="mem-icon">❀</text><text>献花</text><text class="mem-sub">敬献白菊</text></view>
        <view class="mem-btn" @tap="goMemorial"><text class="mem-icon">✦</text><text>点灯</text><text class="mem-sub">点亮心灯</text></view>
        <view class="mem-btn" @tap="goMemorial"><text class="mem-icon">✎</text><text>寄语</text><text class="mem-sub">写下怀念</text></view>
      </view>
    </view>

    <!-- 基本信息（在世） -->
    <view v-if="p.alive" class="card block">
      <view class="section-title">基本信息</view>
      <view class="row">
        <text class="row-label">出生</text>
        <view v-if="d.birthdayVisible" class="row-value">
          <view>{{ solarText }}</view>
          <view v-if="lunarText" class="sub">{{ lunarText }}</view>
        </view>
        <text v-else class="row-value muted">本人已隐藏生日</text>
      </view>
      <view v-if="p.residence" class="row">
        <text class="row-label">居住地</text>
        <text class="row-value">{{ p.residence }}</text>
      </view>
      <view v-if="d.spouses.length" class="row" @tap="goPerson(d.spouses[0].id)">
        <text class="row-label">{{ p.gender === "F" ? "丈夫" : "配偶" }}</text>
        <text class="row-value link">{{ d.spouses.map((s) => s.name).join("、") }} ›</text>
      </view>
      <view v-if="d.parents.length" class="row" @tap="goPerson(d.parents[0].id)">
        <text class="row-label">父母</text>
        <text class="row-value link">{{ d.parents.map((s) => s.name).join("、") }} ›</text>
      </view>
      <view v-if="p.memberType !== 'clan' && (p.maidenFatherName || p.maidenNativePlace)" class="row">
        <text class="row-label">娘家</text>
        <text class="row-value">{{ [p.maidenFatherName, p.maidenNativePlace].filter(Boolean).join(" · ") }}</text>
      </view>
      <view v-if="d.children.length" class="row">
        <text class="row-label">子女</text>
        <view class="kids">
          <text v-for="c in d.children" :key="c.id" class="kid" @tap.stop="goPerson(c.id)">{{ c.name }}</text>
        </view>
      </view>
      <view v-if="p.childrenNote" class="row">
        <text class="row-label">子女</text>
        <text class="row-value">{{ p.childrenNote }}</text>
      </view>
    </view>

    <!-- 生平 -->
    <view class="card block">
      <view class="section-title">生平简介</view>
      <view class="bio">{{ p.biography || "暂无生平记录，欢迎补充。" }}</view>
    </view>

    <!-- 家庭亲属（已故） -->
    <view v-if="!p.alive" class="card block">
      <view class="section-title">家庭亲属</view>
      <view v-if="d.parents.length" class="family-box">
        <view class="fb-label">父母尊长</view>
        <view class="fb-names">
          <text v-for="(r, i) in d.parents" :key="r.id" class="fb-name" @tap="goPerson(r.id)">
            <text v-if="i > 0" class="sep"> / </text>{{ r.name }}<text v-if="!r.alive" class="muted">（已故）</text>
          </text>
        </view>
      </view>
      <view v-for="s in d.spouses" :key="s.id" class="family-box" @tap="goPerson(s.id)">
        <view class="fb-label">{{ p.gender === "F" ? "丈夫" : "配偶" }}</view>
        <view class="fb-name">{{ s.name }}<text v-if="s.lifeText" class="muted">　{{ s.lifeText }}（已故）</text></view>
      </view>
      <view v-if="d.children.length" class="family-box">
        <view class="fb-label">子女（{{ d.children.length }}位）</view>
        <view v-for="c in d.children" :key="c.id" class="kid-row" @tap="goPerson(c.id)">
          <text class="serif">{{ c.name }}</text>
          <text class="muted">{{ c.rankLabel }}</text>
        </view>
      </view>
      <view v-if="p.childrenNote" class="family-box">
        <view class="fb-label">子女（不入谱）</view>
        <view class="fb-name">{{ p.childrenNote }}</view>
      </view>
    </view>

    <!-- 族人寄语（已故） -->
    <view v-if="!p.alive && messages.length" class="card block">
      <view class="msg-head">
        <view class="section-title">族人寄语</view>
        <text class="msg-more" @tap="goMemorial">写寄语 ›</text>
      </view>
      <view v-for="b in messages" :key="b.blessingId" class="msg">
        <view class="msg-name">{{ b.author.name }}<text class="muted msg-time">{{ relTime(b.createTime) }}</text></view>
        <view class="msg-body">{{ b.message }}</view>
      </view>
    </view>

    <view class="source">
      <text v-if="p.sourceNote">信息来源：{{ p.sourceNote }}</text>
      <text v-if="p.pendingVerify" class="tag gold">待核实</text>
    </view>

    <!-- 底部操作 -->
    <view class="actions">
      <view class="btn soft" @tap="p.alive ? goEdit('add') : goEdit('edit')">{{ p.alive ? "添加亲属" : "补充信息" }}</view>
      <view class="btn" :class="p.alive ? 'primary' : 'ink'" @tap="p.alive ? goEdit('edit') : goMemorial()">{{ p.alive ? "补充 / 修改信息" : "进入缅怀追思" }}</view>
    </view>
  </view>
  <view v-else class="empty">加载中…</view>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import { onLoad, onShow } from "@dcloudio/uni-app";
import { fetchMemorial, fetchPerson, type BlessingItem, type Id, type PersonDetail } from "@/api/app";
import { relTime } from "@/utils/time";
import { appReady } from "@/utils/auth";
import { loadFamily, genLabel } from "@/utils/family";
import { kinship, type KinshipResult } from "@/utils/kinship";

const d = ref<PersonDetail>();
const messages = ref<BlessingItem[]>([]);
let personId = "";
const kin = ref<KinshipResult | null>(null);
const p = computed(() => d.value!.person);
const isDaughter = computed(() => p.value.memberType === "clan" && p.value.gender === "F");

const solarText = computed(() => {
  const s = p.value.lifeText || "";
  const solar = s.split("（")[0];
  return solar && /\d/.test(solar) ? `公历 ${solar}` : s || "不详";
});
const lunarText = computed(() => {
  const m = (p.value.lifeText || "").match(/（(.+)）/);
  return m ? `农历 ${m[1]}` : "";
});

async function load() {
  const id = personId;
  d.value = await fetchPerson(id);
  if (!d.value.person.alive) {
    fetchMemorial(id, 10)
      .then((m) => (messages.value = m.recent.filter((b) => b.type === "message").slice(0, 3)))
      .catch(() => (messages.value = []));
  }
  uni.setNavigationBarTitle({ title: d.value.person.name });
  try {
    const fam = await loadFamily();
    if (fam.tree.meId != null) kin.value = kinship(fam.tree.nodes, fam.tree.meId, id);
  } catch {
    kin.value = null;
  }
}

let shown = false;
onLoad(async (q) => {
  await appReady;
  personId = q?.id as string;
  await load();
});
// 从编辑页、追思页回来时刷新
onShow(() => {
  if (shown) load();
  shown = true;
});

const goPerson = (id: Id) => uni.navigateTo({ url: `/pages/person/detail?id=${id}` });
const openRelation = () => uni.navigateTo({ url: `/pages/relation/index?target=${p.value.personId}` });
const goEdit = (mode: "add" | "edit") => uni.navigateTo({ url: `/pages/person/edit?id=${p.value.personId}&mode=${mode}` });
const goMemorial = () => uni.navigateTo({ url: `/pages/memorial/index?id=${p.value.personId}` });
</script>

<style lang="scss" scoped>
.detail {
  padding: 24rpx 32rpx 200rpx;
}

.head {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16rpx 0 32rpx;

  .avatar {
    position: relative;
    width: 200rpx;
    height: 200rpx;
    line-height: 200rpx;
    border-radius: 50%;
    border: 6rpx solid #c9a56c;
    background: #efe5d2;
    color: #85602a;
    text-align: center;
    font-size: 88rpx;
  }

  .status {
    position: absolute;
    left: 50%;
    bottom: -14rpx;
    transform: translateX(-50%);
    padding: 0 16rpx;
    border-radius: 20rpx;
    background: #f3e6c8;
    color: #5f6b3a;
    font-family: -apple-system, sans-serif;
    font-size: 22rpx;
    line-height: 40rpx;
    white-space: nowrap;

    &.dead {
      background: #5d574a;
      color: #f1ebdd;
    }
  }

  .name {
    margin-top: 32rpx;
    font-size: 56rpx;
    font-weight: 600;
    letter-spacing: 4rpx;
  }

  .rank {
    margin-top: 8rpx;
    padding: 6rpx 24rpx;
    border-radius: 24rpx;
    background: #f6dba8;
    color: #6b4a16;
    font-size: 28rpx;

    &.plain {
      background: none;
      color: $kl-ink-2;
    }
  }

  .life {
    width: 100%;
    margin-top: 28rpx;
    padding: 24rpx;
    text-align: center;
    background: $kl-surface-mid;
    box-sizing: border-box;

    .life-years {
      font-size: 34rpx;
    }

    .age {
      font-size: 28rpx;
      color: $kl-ink-2;
    }

    .life-gz {
      margin-top: 4rpx;
      font-size: 26rpx;
      color: $kl-ink-2;
    }
  }
}

.relation {
  padding: 28rpx;
  margin-bottom: 24rpx;

  &.me-card {
    text-align: center;
    color: #85602a;
  }

  .rel-top {
    display: flex;
    align-items: baseline;
  }

  .rel-lead {
    font-size: 28rpx;
    color: $kl-ink-2;
  }

  .rel-term {
    margin-left: 12rpx;
    font-size: 44rpx;
    color: $kl-primary;
  }

  .rel-link {
    margin-left: auto;
    font-size: 26rpx;
    color: #85602a;
  }

  .path {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10rpx;
    margin-top: 20rpx;
    padding: 16rpx;
    border-radius: 12rpx;
    background: $kl-surface-mid;
  }

  .chip {
    padding: 6rpx 18rpx;
    border-radius: 24rpx;
    background: #fff;
    font-size: 26rpx;

    &.last {
      background: #f8e0db;
      color: $kl-primary;
    }
  }

  .arrow {
    color: $kl-gold;
    font-size: 24rpx;
  }
}

.memorial {
  margin-bottom: 24rpx;
  padding: 28rpx;

  .mem-head {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .mem-stat {
    font-size: 24rpx;
  }

  .mem-actions {
    display: flex;
    gap: 16rpx;
    margin-top: 24rpx;
  }

  .mem-btn {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 24rpx 0;
    border-radius: 16rpx;
    background: $kl-surface-mid;
    font-size: 30rpx;
  }

  .mem-icon {
    margin-bottom: 8rpx;
    font-size: 40rpx;
    color: #85602a;
  }

  .mem-sub {
    font-size: 22rpx;
    color: $kl-ink-3;
  }
}

.block {
  padding: 28rpx;
  margin-bottom: 24rpx;

  .section-title {
    margin-bottom: 20rpx;
  }
}

.row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  min-height: 96rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 12rpx;
  border-radius: 12rpx;
  background: $kl-surface-mid;
  box-sizing: border-box;

  .row-label {
    flex-shrink: 0;
    width: 140rpx;
    font-weight: 600;
    color: $kl-ink-2;
  }

  .row-value {
    text-align: right;
    font-size: 30rpx;

    .sub {
      font-size: 26rpx;
      color: $kl-ink-2;
    }

    &.link {
      color: $kl-primary;
    }
  }
}

.kids {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 12rpx;

  .kid {
    padding: 8rpx 20rpx;
    border-radius: 28rpx;
    background: #fff;
    font-size: 28rpx;
  }
}

.bio {
  font-size: 32rpx;
  line-height: 1.8;
  color: $kl-ink;
}

.family-box {
  margin-bottom: 16rpx;
  padding: 20rpx 24rpx;
  border-radius: 12rpx;
  background: $kl-surface-mid;

  .fb-label {
    font-size: 24rpx;
    color: $kl-ink-3;
  }

  .fb-name {
    margin-top: 6rpx;
    font-size: 32rpx;
  }

  .sep {
    color: $kl-gold;
  }

  .kid-row {
    display: flex;
    justify-content: space-between;
    margin-top: 12rpx;
    padding: 16rpx 20rpx;
    border-radius: 10rpx;
    background: #fff;
  }
}

.msg-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16rpx;

  .section-title {
    margin-bottom: 0;
  }

  .msg-more {
    font-size: 26rpx;
    color: #85602a;
  }
}

.msg {
  margin-bottom: 16rpx;
  padding: 20rpx 24rpx;
  border-radius: 12rpx;
  background: $kl-surface-mid;

  .msg-name {
    font-weight: 600;
  }

  .msg-time {
    margin-left: 12rpx;
    font-size: 22rpx;
    font-weight: normal;
  }

  .msg-body {
    margin-top: 6rpx;
    font-size: 30rpx;
  }
}

.source {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16rpx;
  margin-top: 8rpx;
  font-size: 26rpx;
  color: $kl-ink-2;
}

.actions {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 20rpx;
  padding: 20rpx 32rpx calc(20rpx + env(safe-area-inset-bottom));
  background: rgba(247, 243, 234, 0.96);
  border-top: 1rpx solid $kl-border-soft;

  .btn:first-child {
    flex: 1;
  }

  .btn:last-child {
    flex: 2;
  }
}
</style>
