<template>
  <view class="join">
    <view class="card hero">
      <view class="hero-top">
        <text class="hall">{{ genealogyName || "家谱" }}</text>
      </view>
      <view class="welcome serif">欢迎回家</view>
      <view class="hint">请确认你在家谱中的身份，提交后由谱主审核</view>
    </view>

    <template v-if="mode === 'claim'">
      <view class="tabs">
        <view class="tab" :class="{ on: !byFather }" @tap="switchTab(false)">按我的姓名</view>
        <view class="tab" :class="{ on: byFather }" @tap="switchTab(true)">按父亲姓名</view>
      </view>
      <view class="search">
        <text class="search-icon">⌕</text>
        <input v-model="keyword" class="search-input" :placeholder="byFather ? '输入父亲姓名，至少两个字' : '输入你的姓名，至少两个字'" confirm-type="search" @confirm="search" @input="onInput" />
      </view>
      <view v-for="c in candidates" :key="c.personId" class="card cand">
        <view class="avatar serif">{{ c.name.slice(-1) }}</view>
        <view class="cand-info">
          <view><text class="serif cand-name">{{ c.name }}</text><text class="tag red">{{ genLabel(c.generation) }}</text></view>
          <view class="muted cand-sub">{{ c.fatherName ? `父 ${c.fatherName}` : c.rankLabel }}</view>
        </view>
        <view class="me-btn" @tap="claim(c.personId, c.name)">这是我</view>
      </view>
      <view v-if="searched && !candidates.length" class="empty">没有找到，可以换个写法，或申请建档</view>

      <view class="card create-entry">
        <view class="ce-title">谱中暂时没有我？</view>
        <view class="ce-text">填写你的姓名，并选择你在谱中的父亲、母亲或配偶，谱主审核通过后会为你建档。</view>
        <view class="ce-btn" @tap="mode = 'create'">我不在谱中，申请建档 →</view>
      </view>
    </template>

    <view v-else class="card form">
      <view class="form-title serif">申请建档</view>
      <view class="label">你的姓名</view>
      <input v-model="form.name" class="input" maxlength="32" placeholder="与族谱登记一致的姓名" />
      <view class="label">性别</view>
      <view class="seg">
        <view :class="{ on: form.gender === 'M' }" @tap="form.gender = 'M'">男</view>
        <view :class="{ on: form.gender === 'F' }" @tap="form.gender = 'F'">女</view>
      </view>
      <view class="label">你在谱中的亲属（至少选一位）</view>
      <view v-for="r in relFields" :key="r.key" class="pick" @tap="openPicker(r.key)">
        <text class="pick-label">{{ r.label }}</text>
        <text :class="{ muted: !relName(r.key) }">{{ relName(r.key) || "点击搜索选择" }}</text>
        <text v-if="relName(r.key)" class="pick-clear" @tap.stop="clearRel(r.key)">✕</text>
      </view>
      <view class="label">出生年份（农历，可不填）</view>
      <input v-model="birthYear" class="input" type="number" maxlength="4" placeholder="如：1998" />
      <view class="label">补充说明（可不填）</view>
      <input v-model="form.note" class="input" maxlength="100" placeholder="如：李文渊的长孙，现居上海" />
      <view class="form-actions">
        <view class="btn soft" @tap="mode = 'claim'">返回认领</view>
        <view class="btn primary" @tap="submitCreate">提交申请</view>
      </view>
    </view>

    <view class="foot muted">提交后由谱主审核，通过后才能查看完整家谱</view>

    <!-- 选择亲属 -->
    <view v-if="picking" class="mask" @tap="picking = ''">
      <view class="sheet" @tap.stop>
        <view class="sheet-title">选择{{ relFields.find((r) => r.key === picking)?.label }}</view>
        <input v-model="pickKeyword" class="sheet-input" placeholder="输入姓名，至少两个字" confirm-type="search" @confirm="searchPick" />
        <view class="btn soft sheet-search" @tap="searchPick">搜索</view>
        <view v-for="c in pickResults" :key="c.personId" class="sheet-item" @tap="choose(c)">
          <text class="serif">{{ c.name }}</text>
          <text class="muted">{{ genLabel(c.generation) }}{{ c.fatherName ? " · 父 " + c.fatherName : "" }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { reactive, ref } from "vue";
import { onLoad } from "@dcloudio/uni-app";
import { applyCreate, claimPerson, fetchJoinStatus, searchCandidates, type Candidate, type Id } from "@/api/app";
import { appReady } from "@/utils/auth";
import { genLabel } from "@/utils/family";

type RelKey = "fatherId" | "motherId" | "spouseId";

const mode = ref<"claim" | "create">("claim");
const genealogyName = ref("");
const byFather = ref(false);
const keyword = ref("");
const candidates = ref<Candidate[]>([]);
const searched = ref(false);

const form = reactive<{ name: string; gender: "M" | "F"; note: string; fatherId?: Id; motherId?: Id; spouseId?: Id }>({
  name: "",
  gender: "M",
  note: "",
});
const relNames = reactive<Record<RelKey, string>>({ fatherId: "", motherId: "", spouseId: "" });
const relFields: { key: RelKey; label: string }[] = [
  { key: "fatherId", label: "父亲" },
  { key: "motherId", label: "母亲" },
  { key: "spouseId", label: "配偶" },
];
const birthYear = ref("");
const picking = ref<"" | RelKey>("");
const pickKeyword = ref("");
const pickResults = ref<Candidate[]>([]);

onLoad(async (q) => {
  await appReady;
  const s = await fetchJoinStatus();
  genealogyName.value = s.genealogyName;
  // 从「等待审核」页点「修改申请信息」进来时，允许重新提交
  if (s.joinStatus === "pending" && !q?.again) uni.reLaunch({ url: "/pages/join/pending" });
  if (s.joinStatus === "approved") uni.switchTab({ url: "/pages/home/index" });
});

let timer: ReturnType<typeof setTimeout> | undefined;
function onInput() {
  clearTimeout(timer);
  timer = setTimeout(search, 400);
}

function switchTab(f: boolean) {
  byFather.value = f;
  candidates.value = [];
  searched.value = false;
  if (keyword.value.trim().length >= 2) search();
}

async function search() {
  const k = keyword.value.trim();
  if (k.length < 2) return;
  candidates.value = await searchCandidates(k, byFather.value);
  searched.value = true;
}

async function claim(personId: Id, name: string) {
  const { confirm } = await uni.showModal({ title: "确认身份", content: `确认你就是「${name}」吗？提交后由谱主审核。` });
  if (!confirm) return;
  await claimPerson(personId);
  uni.reLaunch({ url: "/pages/join/pending" });
}

// ---------- 申请建档 ----------
const relName = (k: RelKey) => relNames[k];
function clearRel(k: RelKey) {
  form[k] = undefined;
  relNames[k] = "";
}
function openPicker(k: RelKey) {
  picking.value = k;
  pickKeyword.value = "";
  pickResults.value = [];
}
async function searchPick() {
  const k = pickKeyword.value.trim();
  if (k.length < 2) {
    uni.showToast({ title: "请至少输入两个字", icon: "none" });
    return;
  }
  pickResults.value = await searchCandidates(k, false);
}
function choose(c: Candidate) {
  if (!picking.value) return;
  form[picking.value] = c.personId;
  relNames[picking.value] = c.name;
  picking.value = "";
}

async function submitCreate() {
  if (!form.name.trim()) return uni.showToast({ title: "请填写姓名", icon: "none" });
  if (!form.fatherId && !form.motherId && !form.spouseId) return uni.showToast({ title: "请至少选择一位亲属", icon: "none" });
  await applyCreate({ ...form, name: form.name.trim(), birthLunarYear: birthYear.value ? Number(birthYear.value) : undefined });
  uni.reLaunch({ url: "/pages/join/pending" });
}
</script>

<style lang="scss" scoped>
.join {
  padding: 24rpx 32rpx 60rpx;
}

.hero {
  padding: 32rpx;
  background: linear-gradient(135deg, #fffcf7, #f6ecdc);

  .hall {
    padding: 4rpx 16rpx;
    border-radius: 8rpx;
    background: $kl-primary;
    color: #fff;
    font-size: 26rpx;
  }

  .welcome {
    margin-top: 24rpx;
    font-size: 40rpx;
  }

  .hint {
    font-size: 28rpx;
    color: $kl-ink-2;
  }
}

.tabs {
  display: flex;
  margin-top: 28rpx;
  padding: 8rpx;
  border-radius: 16rpx;
  background: $kl-surface-mid;

  .tab {
    flex: 1;
    padding: 18rpx 0;
    border-radius: 12rpx;
    text-align: center;
    font-size: 30rpx;
    color: $kl-ink-2;

    &.on {
      background: $kl-surface;
      color: $kl-primary;
      font-weight: 600;
    }
  }
}

.search {
  display: flex;
  align-items: center;
  height: 96rpx;
  margin: 24rpx 0;
  padding: 0 28rpx;
  border-radius: 20rpx;
  background: $kl-surface;

  .search-icon {
    margin-right: 16rpx;
    color: $kl-primary;
    font-size: 36rpx;
  }

  .search-input {
    flex: 1;
    font-size: 32rpx;
  }
}

.cand {
  display: flex;
  align-items: center;
  gap: 24rpx;
  margin-bottom: 20rpx;
  padding: 28rpx;

  .avatar {
    width: 88rpx;
    height: 88rpx;
    line-height: 88rpx;
    border-radius: 50%;
    background: #efe5d2;
    color: #85602a;
    text-align: center;
    font-size: 36rpx;
  }

  .cand-info {
    flex: 1;
  }

  .cand-name {
    margin-right: 12rpx;
    font-size: 36rpx;
  }

  .cand-sub {
    font-size: 26rpx;
  }

  .me-btn {
    padding: 20rpx 28rpx;
    border-radius: 14rpx;
    background: $kl-primary;
    color: #fff;
    font-size: 28rpx;
  }
}

.create-entry {
  margin-top: 32rpx;
  padding: 32rpx;
  background: #f3ece0;

  .ce-title {
    font-size: 32rpx;
    font-weight: 600;
  }

  .ce-text {
    margin: 12rpx 0 24rpx;
    font-size: 28rpx;
    color: $kl-ink-2;
  }

  .ce-btn {
    padding: 24rpx 0;
    border-radius: 16rpx;
    background: $kl-surface;
    text-align: center;
    color: #85602a;
    font-weight: 600;
  }
}

.form {
  margin-top: 28rpx;
  padding: 32rpx;

  .form-title {
    font-size: 36rpx;
    margin-bottom: 8rpx;
  }
}

.label {
  margin: 24rpx 0 12rpx;
  font-weight: 600;
}

.input {
  height: 88rpx;
  padding: 0 24rpx;
  border-radius: 12rpx;
  background: $kl-surface-mid;
}

.seg {
  display: flex;
  padding: 6rpx;
  border-radius: 14rpx;
  background: $kl-surface-mid;

  view {
    flex: 1;
    padding: 16rpx 0;
    border-radius: 10rpx;
    text-align: center;

    &.on {
      background: $kl-surface;
      color: $kl-primary;
      font-weight: 600;
    }
  }
}

.pick {
  display: flex;
  align-items: center;
  gap: 20rpx;
  min-height: 88rpx;
  margin-bottom: 12rpx;
  padding: 0 24rpx;
  border-radius: 12rpx;
  background: $kl-surface-mid;

  .pick-label {
    width: 80rpx;
    color: $kl-ink-2;
  }

  .pick-clear {
    margin-left: auto;
    color: $kl-ink-3;
  }
}

.form-actions {
  display: flex;
  gap: 20rpx;
  margin-top: 36rpx;

  .btn {
    flex: 1;
  }
}

.foot {
  margin-top: 40rpx;
  text-align: center;
  font-size: 24rpx;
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
  overflow-y: auto;

  .sheet-title {
    font-size: 34rpx;
    font-weight: 600;
  }

  .sheet-input {
    height: 80rpx;
    margin: 20rpx 0 12rpx;
    padding: 0 24rpx;
    border-radius: 40rpx;
    background: $kl-surface;
  }

  .sheet-search {
    min-height: 72rpx;
    margin-bottom: 12rpx;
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
