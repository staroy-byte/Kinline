<template>
  <view class="home">
    <!-- 谱信息卡 -->
    <view v-if="home" class="hero">
      <view class="hero-top">
        <text class="hall serif">{{ home.genealogy.hallName || "家谱" }}</text>
        <text v-if="home.genealogy.ancestralHome" class="origin">⌖ 祖籍 · {{ home.genealogy.ancestralHome }}</text>
      </view>
      <view class="hero-name serif">{{ home.genealogy.name }}</view>
      <view class="hero-meta">共 {{ home.genealogy.generationCount }} 代 · {{ home.genealogy.totalPersons }} 人</view>
      <view class="hero-btn" @tap="goTree">翻阅家谱</view>
    </view>

    <!-- 快捷入口 -->
    <view class="quick">
      <view class="quick-item" @tap="goTree">
        <view class="quick-icon red">谱</view>
        <text>族谱树</text>
      </view>
      <view class="quick-item" @tap="goSearch">
        <view class="quick-icon gold">寻</view>
        <text>搜索族人</text>
      </view>
      <view class="quick-item" @tap="goRelation">
        <view class="quick-icon olive">称</view>
        <text>称谓计算</text>
      </view>
      <view class="quick-item" @tap="goMemorial">
        <view class="quick-icon gold">思</view>
        <text>缅怀追思</text>
      </view>
    </view>

    <!-- 近期生日 -->
    <view class="section">
      <view class="section-head">
        <view class="section-title">近期生日</view>
        <text class="section-sub">农历生辰 · 30 天内</text>
      </view>
      <scroll-view v-if="home?.birthdays.length" scroll-x class="bday-scroll">
        <view class="bday-row">
          <view v-for="b in home.birthdays" :key="b.personId" class="card bday" @tap="goPerson(b.personId)">
            <view class="bday-top">
              <view class="avatar serif">{{ b.name.slice(-1) }}</view>
              <view class="days" :class="{ today: b.daysLeft === 0 }">{{ b.daysLeft === 0 ? "今天" : `还有 ${b.daysLeft} 天` }}</view>
            </view>
            <view class="bday-name">
              <text class="serif">{{ b.name }}</text>
              <text class="rel">{{ relationOf(b.personId) }}</text>
            </view>
            <view class="bday-lunar">农历：{{ b.lunarText }}<text v-if="b.milestone" class="milestone">（{{ b.milestone }}）</text></view>
            <view class="bday-solar">公历 {{ formatSolar(b.solarDate) }}</view>
          </view>
        </view>
      </scroll-view>
      <view v-else class="card empty">近 30 天没有亲属过生日</view>
    </view>

    <!-- 家族通知 -->
    <view class="section">
      <view class="section-head">
        <view class="section-title">家族通知</view>
      </view>
      <view v-for="n in home?.notices ?? []" :key="n.postId" class="card notice" @tap="goNotice(n.postId)">
        <view class="notice-meta">
          <text class="author">谱主 · {{ n.authorName }}</text>
          <text class="muted">{{ n.createTime }}</text>
        </view>
        <view class="notice-title serif">{{ n.title }}</view>
        <view class="notice-excerpt">{{ n.excerpt }}</view>
        <view class="notice-foot">♥ {{ n.likeCount }}　💬 {{ n.commentCount }}</view>
      </view>
      <view v-if="home && !home.notices.length" class="card empty">谱主还没有发布通知</view>
    </view>

    <view class="footer serif">宗枝千派同源水</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { onLoad, onPullDownRefresh, onShow } from "@dcloudio/uni-app";
import { fetchHome, type Home, type Id } from "@/api/app";
import { appReady } from "@/utils/auth";
import { loadFamily } from "@/utils/family";
import { kinship } from "@/utils/kinship";

const home = ref<Home>();
const relations = ref<Record<string, string>>({});

async function load(force = false) {
  await appReady;
  home.value = await fetchHome();
  // 近期生日旁边标注和我的关系
  try {
    const fam = await loadFamily(force);
    const me = fam.tree.meId;
    const map: Record<string, string> = {};
    if (me != null) {
      home.value.birthdays.forEach((b) => {
        const k = kinship(fam.tree.nodes, me, b.personId);
        if (k && k.exact) map[String(b.personId)] = k.term;
      });
    }
    relations.value = map;
  } catch {
    // 称谓只是锦上添花，取不到不影响首页
  }
}

const relationOf = (id: Id) => relations.value[String(id)] ?? "";
const formatSolar = (d: string) => {
  const [, m, day] = d.split("-");
  return `${m}月${day}日`;
};

onLoad(() => load());
onShow(() => {
  if (home.value) load();
});
onPullDownRefresh(async () => {
  try {
    await load(true);
  } finally {
    uni.stopPullDownRefresh();
  }
});

const goTree = () => uni.switchTab({ url: "/pages/tree/index" });
const goSearch = () => {
  uni.setStorageSync("kl_tree_focus_search", 1);
  uni.switchTab({ url: "/pages/tree/index" });
};
const goRelation = () => uni.navigateTo({ url: "/pages/relation/index" });
const goPerson = (id: Id) => uni.navigateTo({ url: `/pages/person/detail?id=${id}` });
const goNotice = (id: Id) => uni.navigateTo({ url: `/pages/notice/detail?id=${id}` });

/** 缅怀追思：沿父系往上找最近的一位已故先人 */
async function goMemorial() {
  const fam = await loadFamily();
  let cur = fam.tree.meId != null ? fam.byId.get(String(fam.tree.meId)) : undefined;
  while (cur) {
    const parentId = cur.fatherId ?? cur.motherId;
    cur = parentId != null ? fam.byId.get(String(parentId)) : undefined;
    if (cur && !cur.alive) {
      uni.navigateTo({ url: `/pages/memorial/index?id=${cur.id}` });
      return;
    }
  }
  const founder = fam.tree.founderId != null ? fam.byId.get(String(fam.tree.founderId)) : undefined;
  if (founder && !founder.alive) {
    uni.navigateTo({ url: `/pages/memorial/index?id=${founder.id}` });
  } else {
    uni.showToast({ title: "可在族谱里选择一位已故先人进行缅怀", icon: "none" });
  }
}
</script>

<style lang="scss" scoped>
.home {
  padding: 24rpx 32rpx 48rpx;
}

.hero {
  position: relative;
  padding: 36rpx 36rpx 40rpx;
  border-radius: 28rpx;
  border: 1rpx solid $kl-border;
  background: linear-gradient(135deg, #fbf3e6 0%, #f3e3cc 100%);
  overflow: hidden;

  .hero-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .hall {
    padding: 4rpx 16rpx;
    border: 1rpx solid #e1b9ae;
    border-radius: 8rpx;
    background: #f6e2dc;
    color: $kl-primary;
    font-size: 26rpx;
  }

  .origin {
    font-size: 24rpx;
    color: $kl-ink-2;
  }

  .hero-name {
    margin-top: 24rpx;
    font-size: 64rpx;
    font-weight: 700;
    color: $kl-primary;
    letter-spacing: 4rpx;
  }

  .hero-meta {
    margin-top: 8rpx;
    font-size: 30rpx;
    color: #85602a;
  }

  .hero-btn {
    position: absolute;
    right: 32rpx;
    bottom: 36rpx;
    padding: 16rpx 32rpx;
    border-radius: 40rpx;
    background: $kl-primary;
    color: #fff;
    font-size: 28rpx;
  }
}

.quick {
  display: flex;
  justify-content: space-between;
  margin: 32rpx 0 8rpx;

  .quick-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    width: 160rpx;
    padding: 24rpx 0;
    border-radius: 24rpx;
    background: $kl-surface;
    font-size: 28rpx;
  }

  .quick-icon {
    width: 88rpx;
    height: 88rpx;
    line-height: 88rpx;
    margin-bottom: 12rpx;
    border-radius: 50%;
    text-align: center;
    font-family: $kl-font-serif;
    font-size: 36rpx;

    &.red { background: #f8e0db; color: $kl-primary; }
    &.gold { background: #f6e5c4; color: #85602a; }
    &.olive { background: #ece6d6; color: $kl-ink-deep; }
  }
}

.section {
  margin-top: 40rpx;
}

.section-head {
  display: flex;
  align-items: baseline;
  gap: 16rpx;
  margin-bottom: 20rpx;

  .section-sub {
    font-size: 24rpx;
    color: $kl-ink-3;
  }
}

.bday-scroll {
  white-space: nowrap;
}

.bday-row {
  display: inline-flex;
  gap: 20rpx;
  padding-bottom: 8rpx;
}

.bday {
  display: inline-block;
  width: 440rpx;
  padding: 28rpx;
  white-space: normal;
  box-sizing: border-box;

  .bday-top {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .avatar {
    width: 88rpx;
    height: 88rpx;
    line-height: 88rpx;
    border-radius: 50%;
    text-align: center;
    background: #efe5d2;
    color: #85602a;
    font-size: 36rpx;
  }

  .days {
    padding: 6rpx 18rpx;
    border-radius: 24rpx;
    background: #f8e4e0;
    color: $kl-primary;
    font-size: 24rpx;

    &.today {
      background: $kl-primary;
      color: #fff;
    }
  }

  .bday-name {
    margin-top: 16rpx;
    font-size: 36rpx;

    .rel {
      margin-left: 12rpx;
      font-size: 26rpx;
      color: #85602a;
    }
  }

  .bday-lunar {
    margin-top: 4rpx;
    font-size: 28rpx;
    color: $kl-ink-2;
  }

  .milestone {
    color: $kl-primary;
  }

  .bday-solar {
    margin-top: 16rpx;
    padding-top: 16rpx;
    border-top: 1rpx solid $kl-border-soft;
    font-size: 26rpx;
    color: #85602a;
  }
}

.notice {
  padding: 28rpx;
  margin-bottom: 20rpx;

  .notice-meta {
    display: flex;
    justify-content: space-between;
    font-size: 24rpx;

    .author {
      color: #85602a;
    }
  }

  .notice-title {
    margin-top: 8rpx;
    font-size: 36rpx;
  }

  .notice-excerpt {
    margin-top: 8rpx;
    font-size: 28rpx;
    color: $kl-ink-2;
  }

  .notice-foot {
    margin-top: 16rpx;
    font-size: 24rpx;
    color: $kl-ink-3;
    text-align: right;
  }
}

.footer {
  margin-top: 56rpx;
  text-align: center;
  color: $kl-gold;
  font-size: 26rpx;
  letter-spacing: 6rpx;
}
</style>
