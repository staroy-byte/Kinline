<template>
  <view class="relation">
    <!-- 两人 -->
    <view class="pair">
      <view class="card person">
        <text class="gen-tag">{{ genLabel(from?.generation) }}</text>
        <view class="avatar serif">{{ from?.name.slice(-1) || "?" }}</view>
        <view class="p-name serif">{{ from?.name || "未选择" }}</view>
        <view class="p-sub">{{ fromIsMe ? "我" : "起点" }}</view>
        <view class="p-btn soft" @tap="openPicker('from')">切换本人</view>
      </view>
      <view class="swap" @tap="swap">
        <view class="swap-btn">⇄</view>
        <text>互换</text>
      </view>
      <view class="card person">
        <text class="gen-tag">{{ genLabel(to?.generation) }}</text>
        <view class="avatar serif">{{ to?.name.slice(-1) || "?" }}</view>
        <view class="p-name serif">{{ to?.name || "请选择" }}</view>
        <view class="p-sub">{{ result && !result.exact ? result.term : "对方" }}</view>
        <view class="p-btn red" @tap="openPicker('to')">⌕ 重新选择</view>
      </view>
    </view>

    <!-- 结果 -->
    <view v-if="result" class="card result">
      <view class="result-main">
        <view class="r-lead">你应称呼对方</view>
        <view class="r-term serif">{{ result.term }}</view>
        <view class="r-back">对方称呼你 —— <text class="gold">{{ reverse?.term }}</text></view>
      </view>
      <view class="r-grid">
        <view class="r-cell"><text class="r-label">称呼</text><text class="serif">{{ result.exact ? result.term : "—" }}</text></view>
        <view class="r-cell"><text class="r-label">对方称呼你</text><text class="serif">{{ reverse?.exact ? reverse.term : "—" }}</text></view>
        <view class="r-cell"><text class="r-label">辈分</text><text class="serif red">{{ gap }}</text></view>
      </view>
      <view v-if="!result.exact" class="r-note">谱中暂无这层关系的固定称谓，以上为关系路径描述。</view>
      <view class="copy" @tap="copy">复制称谓</view>
    </view>
    <view v-else-if="to && from" class="card result empty">两人之间在谱中没有找到关系路径</view>

    <!-- 路径 -->
    <view v-if="result && result.pathIds.length > 1" class="section">
      <view class="section-head">
        <text class="h">关系路径</text>
        <text class="muted small">左右滑动查看 →</text>
      </view>
      <scroll-view scroll-x class="path-scroll">
        <view class="path">
          <template v-for="(pid, i) in result.pathIds" :key="pid">
            <text v-if="i > 0" class="arrow">→</text>
            <view class="step" :class="{ first: i === 0 }" @tap="goPerson(pid)">
              <text class="step-gen">{{ genLabel(node(pid)?.generation) }}</text>
              <text class="step-name serif">{{ node(pid)?.name }}</text>
              <text class="step-label">{{ result.pathLabels[i] }}</text>
            </view>
          </template>
        </view>
      </scroll-view>
    </view>

    <!-- 最近查询 -->
    <view v-if="history.length" class="section">
      <view class="section-head">
        <text class="h">最近查询</text>
        <text class="muted small" @tap="clearHistory">清空记录</text>
      </view>
      <view v-for="h in history" :key="h.from + '-' + h.to" class="card hist" @tap="useHistory(h)">
        <view>
          <text class="serif hist-name">{{ node(h.to)?.name }}</text>
          <text class="tag">{{ genLabel(node(h.to)?.generation) }}</text>
        </view>
        <view class="hist-sub">{{ h.fromName }} 应称呼 <text class="red">{{ h.term }}</text></view>
      </view>
    </view>

    <!-- 选人 -->
    <view v-if="picker" class="mask" @tap="picker = ''">
      <view class="sheet" @tap.stop>
        <view class="sheet-title">选择{{ picker === "from" ? "本人" : "对方" }}</view>
        <input v-model="pickKeyword" class="sheet-input" placeholder="输入姓名搜索" />
        <scroll-view scroll-y class="sheet-list">
          <view v-for="n in pickList" :key="n.id" class="sheet-item" @tap="choose(n.id)">
            <text class="serif">{{ n.name }}</text>
            <text class="muted">{{ genLabel(n.generation) }} · {{ n.rankLabel }}</text>
          </view>
        </scroll-view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import { onLoad } from "@dcloudio/uni-app";
import type { Id, TreeNode } from "@/api/app";
import { appReady } from "@/utils/auth";
import { loadFamily, genLabel } from "@/utils/family";
import { kinship, gapText } from "@/utils/kinship";

interface HistoryItem {
  from: string;
  to: string;
  fromName: string;
  term: string;
}
const HISTORY_KEY = "kl_relation_history";

const nodes = ref<TreeNode[]>([]);
const meId = ref<string>("");
const fromId = ref<string>("");
const toId = ref<string>("");
const picker = ref<"" | "from" | "to">("");
const pickKeyword = ref("");
const history = ref<HistoryItem[]>(uni.getStorageSync(HISTORY_KEY) || []);

const node = (id?: Id) => nodes.value.find((n) => String(n.id) === String(id));
const from = computed(() => node(fromId.value));
const to = computed(() => node(toId.value));
const fromIsMe = computed(() => fromId.value === meId.value);

const result = computed(() => (from.value && to.value ? kinship(nodes.value, fromId.value, toId.value) : null));
const reverse = computed(() => (from.value && to.value ? kinship(nodes.value, toId.value, fromId.value) : null));
const gap = computed(() => (from.value && to.value ? gapText(from.value.generation, to.value.generation) : ""));

const pickList = computed(() => {
  const k = pickKeyword.value.trim();
  return nodes.value.filter((n) => !k || n.name.includes(k)).slice(0, 60);
});

onLoad(async (q) => {
  await appReady;
  const fam = await loadFamily();
  nodes.value = fam.tree.nodes;
  meId.value = fam.tree.meId != null ? String(fam.tree.meId) : "";
  fromId.value = meId.value || String(fam.tree.nodes[fam.tree.nodes.length - 1]?.id ?? "");
  if (q?.target) {
    toId.value = String(q.target);
    remember();
  }
});

function remember() {
  if (!result.value || !from.value) return;
  const item: HistoryItem = { from: fromId.value, to: toId.value, fromName: fromIsMe.value ? "我" : from.value.name, term: result.value.term };
  history.value = [item, ...history.value.filter((h) => !(h.from === item.from && h.to === item.to))].slice(0, 8);
  uni.setStorageSync(HISTORY_KEY, history.value);
}

function openPicker(which: "from" | "to") {
  pickKeyword.value = "";
  picker.value = which;
}

function choose(id: Id) {
  if (picker.value === "from") fromId.value = String(id);
  else toId.value = String(id);
  picker.value = "";
  remember();
}

function swap() {
  [fromId.value, toId.value] = [toId.value, fromId.value];
}

function useHistory(h: HistoryItem) {
  fromId.value = h.from;
  toId.value = h.to;
}

function clearHistory() {
  history.value = [];
  uni.removeStorageSync(HISTORY_KEY);
}

function copy() {
  if (!result.value) return;
  uni.setClipboardData({ data: result.value.term });
}

const goPerson = (id: Id) => uni.navigateTo({ url: `/pages/person/detail?id=${id}` });
</script>

<style lang="scss" scoped>
.relation {
  padding: 24rpx 32rpx 60rpx;
}

.pair {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.person {
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 40rpx 20rpx 24rpx;
  overflow: hidden;

  .gen-tag {
    position: absolute;
    top: 0;
    left: 0;
    padding: 4rpx 16rpx;
    border-bottom-right-radius: 12rpx;
    background: #f8e4e0;
    color: $kl-primary;
    font-size: 22rpx;
  }

  .avatar {
    width: 112rpx;
    height: 112rpx;
    line-height: 112rpx;
    border-radius: 50%;
    background: #efe5d2;
    color: #85602a;
    text-align: center;
    font-size: 48rpx;
  }

  .p-name {
    margin-top: 16rpx;
    font-size: 36rpx;
  }

  .p-sub {
    font-size: 24rpx;
    color: $kl-ink-3;
    text-align: center;
  }

  .p-btn {
    width: 100%;
    margin-top: 20rpx;
    padding: 14rpx 0;
    border-radius: 12rpx;
    text-align: center;
    font-size: 26rpx;

    &.soft { background: $kl-surface-mid; color: #6b4a16; }
    &.red { background: #f8e4e0; color: $kl-primary; }
  }
}

.swap {
  display: flex;
  flex-direction: column;
  align-items: center;
  font-size: 22rpx;
  color: $kl-ink-3;

  .swap-btn {
    width: 80rpx;
    height: 80rpx;
    line-height: 80rpx;
    margin-bottom: 8rpx;
    border-radius: 50%;
    background: $kl-primary;
    color: #fff;
    text-align: center;
    font-size: 36rpx;
  }
}

.result {
  margin-top: 32rpx;
  padding: 28rpx;
  background: #f1ebdf;

  .result-main {
    padding: 32rpx;
    border-radius: 20rpx;
    background: $kl-surface;
    text-align: center;
  }

  .r-lead {
    color: $kl-ink-2;
    font-size: 28rpx;
  }

  .r-term {
    margin: 8rpx 0;
    font-size: 72rpx;
    color: $kl-primary;
    line-height: 1.3;
  }

  .r-back {
    font-size: 28rpx;
    color: $kl-ink-2;
  }

  .r-grid {
    display: flex;
    gap: 16rpx;
    margin-top: 20rpx;
  }

  .r-cell {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 20rpx 0;
    border-radius: 14rpx;
    background: $kl-surface-mid;
    font-size: 32rpx;
  }

  .r-label {
    font-size: 22rpx;
    color: $kl-ink-3;
  }

  .r-note {
    margin-top: 16rpx;
    font-size: 24rpx;
    color: $kl-ink-3;
  }

  .copy {
    width: 220rpx;
    margin: 24rpx 0 0 auto;
    padding: 16rpx 0;
    border-radius: 12rpx;
    background: $kl-primary;
    color: #fff;
    text-align: center;
    font-size: 28rpx;
  }
}

.gold { color: #85602a; }
.red { color: $kl-primary; }
.small { font-size: 24rpx; }

.section {
  margin-top: 40rpx;

  .section-head {
    display: flex;
    justify-content: space-between;
    align-items: baseline;
    margin-bottom: 16rpx;
  }

  .h {
    font-family: $kl-font-serif;
    font-size: 36rpx;
  }
}

.path-scroll {
  white-space: nowrap;
}

.path {
  display: inline-flex;
  align-items: center;
  gap: 16rpx;
  padding-bottom: 8rpx;

  .arrow {
    color: $kl-gold;
  }

  .step {
    display: flex;
    flex-direction: column;
    align-items: center;
    min-width: 190rpx;
    padding: 20rpx 16rpx;
    border-radius: 20rpx;
    background: $kl-surface;
    border: 1rpx solid $kl-border-soft;

    &.first {
      background: $kl-primary;
      color: #fff;

      .step-gen { background: rgba(255, 255, 255, 0.2); color: #fff; }
      .step-label { color: #fff; }
    }
  }

  .step-gen {
    padding: 2rpx 12rpx;
    border-radius: 16rpx;
    background: $kl-surface-mid;
    font-size: 20rpx;
    color: $kl-ink-2;
  }

  .step-name {
    margin-top: 8rpx;
    font-size: 32rpx;
  }

  .step-label {
    font-size: 22rpx;
    color: $kl-ink-3;
  }
}

.hist {
  margin-bottom: 16rpx;
  padding: 24rpx 28rpx;

  .hist-name {
    margin-right: 12rpx;
    font-size: 34rpx;
  }

  .hist-sub {
    margin-top: 6rpx;
    font-size: 26rpx;
    color: $kl-ink-2;
  }
}

.mask {
  position: fixed;
  inset: 0;
  z-index: 100;
  display: flex;
  align-items: flex-end;
  background: rgba(30, 20, 10, 0.4);
}

.sheet {
  width: 100%;
  max-height: 75vh;
  padding: 32rpx 32rpx calc(32rpx + env(safe-area-inset-bottom));
  border-radius: 28rpx 28rpx 0 0;
  background: $kl-bg;
  box-sizing: border-box;

  .sheet-title {
    font-size: 34rpx;
    font-weight: 600;
  }

  .sheet-input {
    height: 80rpx;
    margin: 20rpx 0;
    padding: 0 24rpx;
    border-radius: 40rpx;
    background: $kl-surface;
  }

  .sheet-list {
    max-height: 50vh;
  }

  .sheet-item {
    display: flex;
    justify-content: space-between;
    padding: 24rpx 8rpx;
    border-bottom: 1rpx solid $kl-border-soft;
    font-size: 32rpx;
  }
}
</style>
