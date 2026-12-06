<template>
  <view class="tree-page">
    <!-- 搜索 -->
    <view class="search">
      <view class="search-box">
        <text class="search-icon">⌕</text>
        <input v-model="keyword" class="search-input" placeholder="搜索族人姓名" :focus="searchFocus" confirm-type="search" />
        <text v-if="keyword" class="clear" @tap="keyword = ''">✕</text>
      </view>
      <view v-if="keyword && matches.length" class="results card">
        <view v-for="n in matches" :key="n.id" class="result" @tap="locate(n.id, true)">
          <text class="serif">{{ n.name }}</text>
          <text class="muted">{{ genLabel(n.generation) }} · {{ n.rankLabel }}</text>
        </view>
      </view>
      <view v-else-if="keyword" class="results card"><view class="result muted">没有找到「{{ keyword }}」</view></view>
    </view>

    <!-- 谱信息与图例 -->
    <view v-if="fam" class="info card">
      <view class="info-top">
        <text v-if="fam.tree.genealogy.hallName" class="hall">{{ fam.tree.genealogy.hallName }}</text>
        <text class="info-name serif">{{ fam.tree.genealogy.name }}</text>
        <text class="muted"> · 共 {{ fam.tree.genealogy.generationCount }} 代 · {{ fam.tree.genealogy.totalPersons }} 人</text>
      </view>
      <view class="legend">
        <text><text class="bar ink"></text>本宗男性</text>
        <text><text class="bar red"></text>女儿</text>
        <text><text class="bar gold"></text>嫁入配偶</text>
        <text><text class="dead-mark">故</text>已故</text>
      </view>
    </view>

    <!-- 树 -->
    <view class="canvas-wrap">
    <scroll-view
      v-if="layout"
      class="canvas"
      scroll-x
      scroll-y
      :scroll-left="scrollLeft"
      :scroll-top="scrollTop"
      scroll-with-animation
      @scroll="onScroll"
    >
      <view class="stage" :style="{ width: px(layout.width * scale), height: px(layout.height * scale) }">
        <view class="inner" :style="{ width: rpx(layout.width), height: rpx(layout.height), transform: `scale(${scale})` }">
          <view v-for="(l, i) in layout.lines" :key="'l' + i" class="line" :style="{ left: rpx(l.x), top: rpx(l.y), width: rpx(l.w), height: rpx(l.h) }" />
          <view
            v-for="p in layout.placed"
            :key="p.node.id"
            class="node"
            :class="[typeClass(p.node), { me: isMeNode(p.node), focus: focusId === String(p.node.id), dead: !p.node.alive }]"
            :style="{ left: rpx(p.x), top: rpx(p.y), width: rpx(CARD_W), height: rpx(CARD_H) }"
            @tap="openPerson(p.node.id)"
          >
            <view class="node-name serif">{{ p.node.name }}</view>
            <view class="node-rank">{{ p.node.rankLabel || (p.node.gender === "M" ? "男" : "女") }}</view>
            <text v-if="!p.node.alive" class="badge-dead">故</text>
            <text v-if="isMeNode(p.node)" class="badge-me">我</text>
            <text v-if="p.node.pendingVerify" class="badge-verify">待核</text>
          </view>
        </view>
      </view>
    </scroll-view>
    <!-- 世代标签固定在左侧，只随纵向滚动 -->
    <view v-if="layout" class="gen-rail">
      <view
        v-for="g in generations"
        :key="g"
        class="gen-label"
        :class="{ mine: g === myGen }"
        :style="{ top: `${(rowTop(g) + 22) * scale * rpxRatio - liveTop}px` }"
      >
        {{ genLabel(g) }}
      </view>
    </view>
    </view>
    <view v-if="!layout" class="empty">正在展开族谱…</view>

    <!-- 悬浮操作 -->
    <view class="fab">
      <view v-if="fam?.tree.meId" class="locate" @tap="locate(fam!.tree.meId!, true)">◎ 定位到我</view>
      <view class="zoom">
        <text @tap="zoom(-0.15)">－</text>
        <text class="zoom-line"></text>
        <text @tap="zoom(0.15)">＋</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, nextTick, ref } from "vue";
import { onLoad, onShow } from "@dcloudio/uni-app";
import type { Id, TreeNode } from "@/api/app";
import { appReady } from "@/utils/auth";
import { loadFamily, genLabel } from "@/utils/family";
import { layoutTree, CARD_W, CARD_H, ROW_H, PAD, type Layout } from "@/utils/treeLayout";

type Family = Awaited<ReturnType<typeof loadFamily>>;

const fam = ref<Family>();
const layout = ref<Layout>();
const keyword = ref("");
const searchFocus = ref(false);
const scale = ref(1);
const scrollLeft = ref(0);
const scrollTop = ref(0);
const focusId = ref("");
let current = { left: 0, top: 0 };
const liveTop = ref(0);

const sys = uni.getSystemInfoSync();
const rpxRatio = sys.windowWidth / 750;
const rpx = (v: number) => `${v}rpx`;
const px = (vRpx: number) => `${vRpx * rpxRatio}px`;

const generations = computed(() => {
  if (!layout.value) return [];
  const list: number[] = [];
  for (let g = layout.value.minGen; g <= layout.value.maxGen; g++) list.push(g);
  return list;
});
const rowTop = (g: number) => PAD + (g - (layout.value?.minGen ?? 1)) * ROW_H;
const myGen = computed(() => (fam.value?.tree.meId != null ? fam.value.byId.get(String(fam.value.tree.meId))?.generation : undefined));

const matches = computed(() => {
  const k = keyword.value.trim();
  if (!k || !fam.value) return [];
  return fam.value.tree.nodes.filter((n) => n.name.includes(k)).slice(0, 8);
});

const typeClass = (n: TreeNode) => (n.memberType !== "clan" ? "t-spouse" : n.gender === "F" ? "t-daughter" : "t-clan");
const isMeNode = (n: TreeNode) => fam.value?.tree.meId != null && String(fam.value.tree.meId) === String(n.id);

async function load(force = false) {
  await appReady;
  fam.value = await loadFamily(force);
  layout.value = layoutTree(fam.value.tree.nodes, fam.value.tree.founderId);
  if (fam.value.tree.meId != null && !focusId.value) {
    await nextTick();
    locate(fam.value.tree.meId, false);
  }
}

onLoad(() => load());
onShow(() => {
  if (uni.getStorageSync("kl_tree_focus_search")) {
    uni.removeStorageSync("kl_tree_focus_search");
    searchFocus.value = false;
    nextTick(() => (searchFocus.value = true));
  }
  if (fam.value) load();
});

function onScroll(e: any) {
  current = { left: e.detail.scrollLeft, top: e.detail.scrollTop };
  liveTop.value = e.detail.scrollTop;
}

/** 把某人滚动到屏幕中间 */
function locate(id: Id, highlight: boolean) {
  const p = layout.value?.placed.find((x) => String(x.node.id) === String(id));
  if (!p) return;
  keyword.value = "";
  const cx = (p.x + CARD_W / 2) * scale.value * rpxRatio;
  const cy = (p.y + CARD_H / 2) * scale.value * rpxRatio;
  // 先设成当前值再设目标值，保证重复定位同一个人也会触发滚动
  scrollLeft.value = current.left;
  scrollTop.value = current.top;
  nextTick(() => {
    scrollLeft.value = Math.max(0, cx - sys.windowWidth / 2);
    scrollTop.value = Math.max(0, cy - sys.windowHeight * 0.3);
  });
  if (highlight) {
    focusId.value = String(id);
    setTimeout(() => (focusId.value = ""), 2400);
  }
}

function zoom(delta: number) {
  scale.value = Math.min(1.6, Math.max(0.4, +(scale.value + delta).toFixed(2)));
}

const openPerson = (id: Id) => uni.navigateTo({ url: `/pages/person/detail?id=${id}` });
</script>

<style lang="scss" scoped>
.tree-page {
  position: relative;
  display: flex;
  flex-direction: column;
  height: calc(100vh - var(--window-top, 0px) - var(--window-bottom, 0px));
  padding: 20rpx 24rpx 0;
  box-sizing: border-box;
}

.search {
  position: relative;
  z-index: 20;

  .search-box {
    display: flex;
    align-items: center;
    height: 88rpx;
    padding: 0 28rpx;
    border-radius: 44rpx;
    background: $kl-surface;
    border: 1rpx solid $kl-border-soft;
  }

  .search-icon {
    margin-right: 12rpx;
    font-size: 36rpx;
    color: $kl-ink-3;
  }

  .search-input {
    flex: 1;
    font-size: 30rpx;
  }

  .clear {
    padding: 0 8rpx;
    color: $kl-ink-3;
  }

  .results {
    position: absolute;
    left: 0;
    right: 0;
    top: 100rpx;
    padding: 8rpx 0;
    box-shadow: 0 12rpx 32rpx rgba(80, 50, 20, 0.12);
  }

  .result {
    display: flex;
    justify-content: space-between;
    padding: 20rpx 28rpx;
    font-size: 30rpx;
  }
}

.info {
  margin: 20rpx 0;
  padding: 20rpx 24rpx;

  .info-top {
    font-size: 28rpx;
  }

  .hall {
    margin-right: 12rpx;
    padding: 2rpx 12rpx;
    border-radius: 6rpx;
    background: #f6e2dc;
    color: $kl-primary;
    font-size: 24rpx;
  }

  .info-name {
    font-size: 30rpx;
  }

  .legend {
    display: flex;
    flex-wrap: wrap;
    gap: 24rpx;
    margin-top: 12rpx;
    font-size: 24rpx;
    color: $kl-ink-2;
  }

  .bar {
    display: inline-block;
    width: 8rpx;
    height: 22rpx;
    margin-right: 8rpx;
    border-radius: 4rpx;
    vertical-align: -2rpx;

    &.ink { background: $kl-ink-deep; }
    &.red { background: $kl-primary; }
    &.gold { background: #a8782f; }
  }

  .dead-mark {
    margin-right: 6rpx;
    padding: 0 6rpx;
    border-radius: 4rpx;
    background: $kl-surface-mid;
    color: $kl-ink-3;
    font-size: 20rpx;
  }
}

.canvas-wrap {
  position: relative;
  flex: 1;
  height: 0;
  overflow: hidden;
}

.canvas {
  width: 100%;
  height: 100%;
}

.gen-rail {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 96rpx;
  pointer-events: none;
  background: linear-gradient(90deg, rgba(247, 243, 234, 0.95) 70%, rgba(247, 243, 234, 0));
}

.stage {
  position: relative;
}

.inner {
  position: absolute;
  left: 0;
  top: 0;
  transform-origin: 0 0;
}

.gen-label {
  position: absolute;
  left: 8rpx;
  width: 76rpx;
  padding: 10rpx 0;
  border-radius: 10rpx;
  background: $kl-surface-mid;
  color: $kl-ink-2;
  font-family: $kl-font-serif;
  font-size: 24rpx;
  line-height: 1.3;
  text-align: center;

  &.mine {
    background: #f6dba8;
    color: #6b4a16;
  }
}

.line {
  position: absolute;
  background: $kl-gold;
  opacity: 0.75;
}

.node {
  position: absolute;
  box-sizing: border-box;
  padding: 14rpx 16rpx 0 26rpx;
  border-radius: 14rpx;
  background: $kl-surface;
  border: 1rpx solid $kl-border-soft;
  box-shadow: 0 4rpx 10rpx rgba(80, 50, 20, 0.05);
  overflow: hidden;

  &::before {
    content: "";
    position: absolute;
    left: 10rpx;
    top: 16rpx;
    bottom: 16rpx;
    width: 6rpx;
    border-radius: 3rpx;
  }

  &.t-clan::before { background: $kl-ink-deep; }
  &.t-daughter::before { background: $kl-primary; }
  &.t-spouse::before { background: #a8782f; }

  &.dead {
    background: #f3efe6;

    .node-name { color: $kl-ink-2; }
  }

  &.me {
    border: 3rpx solid #85602a;
    background: #fff8ea;
  }

  &.focus {
    border: 3rpx solid $kl-primary;
    box-shadow: 0 0 0 8rpx rgba(162, 59, 44, 0.15);
  }

  .node-name {
    font-size: 32rpx;
    line-height: 1.3;
  }

  .node-rank {
    font-size: 22rpx;
    color: $kl-ink-3;
  }

  .badge-dead,
  .badge-me,
  .badge-verify {
    position: absolute;
    top: 8rpx;
    right: 8rpx;
    padding: 0 8rpx;
    border-radius: 6rpx;
    font-size: 20rpx;
    line-height: 1.5;
  }

  .badge-dead { background: $kl-surface-mid; color: $kl-ink-3; }
  .badge-me { background: #85602a; color: #fff; }
  .badge-verify { top: auto; bottom: 8rpx; background: #f6e5c4; color: #85602a; }
}

.fab {
  position: absolute;
  right: 24rpx;
  bottom: 40rpx;
  display: flex;
  align-items: center;
  gap: 16rpx;
  z-index: 10;

  .locate {
    height: 80rpx;
    line-height: 80rpx;
    padding: 0 32rpx;
    border-radius: 40rpx;
    background: $kl-primary;
    color: #fff;
    font-size: 28rpx;
    box-shadow: 0 8rpx 20rpx rgba(130, 36, 23, 0.25);
  }

  .zoom {
    display: flex;
    align-items: center;
    height: 80rpx;
    padding: 0 12rpx;
    border-radius: 40rpx;
    background: $kl-surface;
    box-shadow: 0 8rpx 20rpx rgba(80, 50, 20, 0.12);

    text {
      padding: 0 20rpx;
      font-size: 36rpx;
    }

    .zoom-line {
      width: 2rpx;
      height: 36rpx;
      padding: 0;
      background: $kl-border;
    }
  }
}
</style>
