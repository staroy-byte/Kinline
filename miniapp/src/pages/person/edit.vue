<template>
  <view v-if="anchor" class="edit">
    <view class="anchor-bar">
      <text class="anchor-icon">{{ mode === "add" ? "＋" : "✎" }}</text>
      <text>正在为 <text class="red">{{ anchor.name }}（{{ genLabel(anchor.generation) }} · {{ anchor.rankLabel }}）</text>{{ mode === "add" ? "添加亲属" : "补充 / 修改信息" }}</text>
    </view>

    <!-- 已加入本批的亲属 -->
    <view v-if="batch.length" class="card batch">
      <view class="batch-title">本次已添加 {{ batch.length }} 人，提交时一起送审</view>
      <view v-for="(b, i) in batch" :key="i" class="batch-item">
        <text class="tag gold">{{ RELATION[b.relation!] }}</text>
        <text class="serif">{{ b.fields.name }}</text>
        <text class="batch-del" @tap="batch.splice(i, 1)">移除</text>
      </view>
    </view>

    <!-- 选择关系 -->
    <template v-if="mode === 'add'">
      <view class="section-head"><view class="section-title">选择亲属关系</view></view>
      <view class="relations">
        <view
          v-for="r in relationOptions"
          :key="r.key"
          class="rel"
          :class="{ on: relation === r.key, disabled: !!r.disabled }"
          @tap="pickRelation(r.key, r.disabled)"
        >
          <view class="rel-icon serif">{{ r.icon }}</view>
          <text>{{ RELATION[r.key] }}</text>
        </view>
      </view>
      <view v-if="relationTip" class="tip">{{ relationTip }}</view>
    </template>

    <!-- 基本信息 -->
    <view class="card block">
      <view class="block-head"><text class="block-title serif">基本信息</text><text class="req">● 姓名必填</text></view>
      <view class="label">姓名</view>
      <input v-model="f.name" class="input" maxlength="32" :placeholder="mode === 'add' ? '如：王秀英' : ''" />

      <view v-if="mode === 'add'" class="label">性别</view>
      <view v-if="mode === 'add'" class="seg readonly">
        <view :class="{ on: gender === 'M' }">♂ 男</view>
        <view :class="{ on: gender === 'F' }">♀ 女</view>
      </view>

      <view v-if="showOrder" class="order">
        <view>
          <view class="order-label">排行</view>
          <view class="muted small">同一父母的子女不分男女统一排序</view>
        </view>
        <view class="stepper">
          <text @tap="f.siblingOrder = Math.max(1, (f.siblingOrder || 1) - 1)">－</text>
          <text class="red serif">第 {{ f.siblingOrder || 1 }} 位</text>
          <text @tap="f.siblingOrder = (f.siblingOrder || 1) + 1">＋</text>
        </view>
      </view>

      <view class="label">农历生辰</view>
      <view class="lunar">
        <input v-model="lunarYear" class="input" type="number" maxlength="4" placeholder="年" />
        <input v-model="lunarMonth" class="input" type="number" maxlength="2" placeholder="月" />
        <input v-model="lunarDay" class="input" type="number" maxlength="2" placeholder="日" />
      </view>
      <view class="chips">
        <text v-for="c in ['只知道年份', '约', '不详']" :key="c" class="chip" :class="{ on: f.birthText === c }" @tap="toggleBirthText(c)">{{ c }}</text>
      </view>

      <view class="label">生存状态</view>
      <view class="seg">
        <view :class="{ on: f.alive !== false }" @tap="f.alive = true">● 在世</view>
        <view :class="{ on: f.alive === false }" @tap="f.alive = false">● 已故</view>
      </view>
      <template v-if="f.alive === false">
        <view class="label">卒年</view>
        <input v-model="f.deathText" class="input" placeholder="如：1976 年、民国三十年、不详" />
      </template>

      <template v-if="mode === 'edit'">
        <view class="label">居住地</view>
        <input v-model="f.residence" class="input" placeholder="如：福建泉州" />
        <view class="label">生平简介</view>
        <textarea v-model="f.biography" class="textarea" maxlength="1000" auto-height placeholder="生平事迹、为人处世，长辈口述也可以记下" />
      </template>
    </view>

    <!-- 娘家信息 -->
    <view v-if="showMaiden" class="card block">
      <view class="block-head"><text class="block-title serif">娘家信息</text></view>
      <view class="label">父亲姓名</view>
      <input v-model="f.maidenFatherName" class="input" />
      <view class="label">籍贯</view>
      <input v-model="f.maidenNativePlace" class="input" placeholder="如：福建省泉州市晋江" />
    </view>

    <!-- 子女简述（女儿） -->
    <view v-if="showChildrenNote" class="card block">
      <view class="block-head"><text class="block-title serif">子女简述</text></view>
      <view class="muted small">女儿入谱一代，她的子女只以文字记录，不进族谱树。</view>
      <input v-model="f.childrenNote" class="input mt" placeholder="如：长子王志远（1975），长女王志华（1978）" />
    </view>

    <!-- 信息来源 -->
    <view class="card block">
      <view class="block-head"><text class="block-title serif">信息来源</text></view>
      <view class="label">谁提供的信息</view>
      <input v-model="f.sourceNote" class="input" placeholder="如：三叔公口述" />
      <view class="verify">
        <view>
          <view class="red strong">标记为待核实</view>
          <view class="muted small">暂时记不准时开启，方便以后再核对</view>
        </view>
        <switch :checked="!!f.pendingVerify" color="#A23B2C" @change="(e: any) => (f.pendingVerify = e.detail.value)" />
      </view>
    </view>

    <view class="bar">
      <view class="bar-btns">
        <view v-if="mode === 'add'" class="btn outline" @tap="addMore">保存并继续添加</view>
        <view class="btn primary" @tap="submit">{{ mode === "add" ? `提交${batch.length ? `（共 ${batch.length + 1} 人）` : ""}` : "提交修改" }}</view>
      </view>
      <view class="bar-note muted">{{ isOwner ? "你是谱主，提交后直接生效" : "提交后需谱主审核" }}</view>
    </view>
  </view>
  <view v-else class="empty">加载中…</view>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from "vue";
import { onLoad } from "@dcloudio/uni-app";
import { fetchMe, fetchPerson, submitChange, type ChangeItem, type PersonDetail, type PersonVO, type Relation } from "@/api/app";
import { appReady } from "@/utils/auth";
import { clearFamilyCache, genLabel } from "@/utils/family";

const RELATION: Record<Relation, string> = { spouse: "配偶", son: "儿子", daughter: "女儿", father: "父亲", mother: "母亲" };

const mode = ref<"add" | "edit">("add");
const detail = ref<PersonDetail>();
const anchor = computed<PersonVO | undefined>(() => detail.value?.person);
const isOwner = ref(false);
const relation = ref<Relation>("son");
const batch = ref<ChangeItem[]>([]);

type Form = Partial<PersonVO>;
const blank = (): Form => ({ name: "", siblingOrder: undefined, alive: true, birthText: "", pendingVerify: false, sourceNote: "" });
const f = reactive<Form>(blank());
const lunarYear = ref("");
const lunarMonth = ref("");
const lunarDay = ref("");

const isClan = computed(() => anchor.value?.memberType === "clan");
const relationOptions = computed(() => {
  const a = anchor.value!;
  const daughter = isClan.value && a.gender === "F";
  return [
    { key: "spouse" as Relation, icon: "偶", disabled: !isClan.value && "嫁入的配偶不能再添加配偶" },
    { key: "son" as Relation, icon: "子", disabled: daughter && "女儿入谱一代，她的子女请写在「子女简述」里" },
    { key: "daughter" as Relation, icon: "女", disabled: daughter && "女儿入谱一代，她的子女请写在「子女简述」里" },
    { key: "father" as Relation, icon: "父", disabled: (!isClan.value && "嫁入配偶的父母记在娘家信息里") || (a.fatherId != null && "已记录父亲，如有错误请修改其资料") },
    { key: "mother" as Relation, icon: "母", disabled: (!isClan.value && "嫁入配偶的父母记在娘家信息里") || (a.motherId != null && "已记录母亲，如有错误请修改其资料") },
  ];
});
const relationTip = computed(() => {
  if (relation.value === "spouse" && anchor.value?.gender === "F") return "女儿的丈夫只记姓名，不展开他的家族。";
  if (relation.value === "son" || relation.value === "daughter") return "子女的排行与已有子女统一排序，提交后可在资料里调整。";
  return "";
});

const gender = computed<"M" | "F">(() => {
  if (relation.value === "spouse") return anchor.value?.gender === "M" ? "F" : "M";
  return relation.value === "son" || relation.value === "father" ? "M" : "F";
});
const showOrder = computed(() => (mode.value === "add" ? ["son", "daughter", "father"].includes(relation.value) : isClan.value));
const showMaiden = computed(() =>
  mode.value === "add" ? (relation.value === "spouse" && anchor.value?.gender === "M") || relation.value === "mother" : anchor.value?.memberType === "spouse"
);
const showChildrenNote = computed(() => mode.value === "edit" && isClan.value && anchor.value?.gender === "F");

onLoad(async (q) => {
  await appReady;
  mode.value = q?.mode === "edit" ? "edit" : "add";
  uni.setNavigationBarTitle({ title: mode.value === "edit" ? "补充 / 修改信息" : "添加亲属" });
  const [d, me] = await Promise.all([fetchPerson(q?.id as string), fetchMe()]);
  detail.value = d;
  isOwner.value = me.owner;
  if (mode.value === "edit") {
    const p = d.person;
    Object.assign(f, {
      name: p.name,
      siblingOrder: p.siblingOrder,
      alive: p.alive,
      birthText: p.birthText ?? "",
      deathText: p.deathText ?? "",
      residence: p.residence ?? "",
      biography: p.biography ?? "",
      maidenFatherName: p.maidenFatherName ?? "",
      maidenNativePlace: p.maidenNativePlace ?? "",
      childrenNote: p.childrenNote ?? "",
      sourceNote: p.sourceNote ?? "",
      pendingVerify: !!p.pendingVerify,
    });
    lunarYear.value = p.birthLunarYear ? String(p.birthLunarYear) : "";
    lunarMonth.value = p.birthLunarMonth ? String(p.birthLunarMonth) : "";
    lunarDay.value = p.birthLunarDay ? String(p.birthLunarDay) : "";
  } else {
    const first = relationOptions.value.find((r) => !r.disabled);
    if (first) relation.value = first.key;
    f.siblingOrder = nextOrder();
  }
});

function nextOrder() {
  const kids = detail.value?.children.length ?? 0;
  return kids + batch.value.filter((b) => b.relation === "son" || b.relation === "daughter").length + 1;
}

function pickRelation(r: Relation, disabled: string | false | undefined) {
  if (disabled) {
    uni.showToast({ title: disabled, icon: "none" });
    return;
  }
  relation.value = r;
  f.siblingOrder = r === "son" || r === "daughter" ? nextOrder() : r === "father" ? 1 : undefined;
}

function toggleBirthText(c: string) {
  f.birthText = f.birthText === c ? "" : c;
}

const num = (s: string) => (s.trim() ? Number(s) : undefined);

/** 组装提交用的字段，空字符串转为 null，便于清空 */
function collectFields(): Record<string, unknown> | null {
  if (!f.name?.trim()) {
    uni.showToast({ title: "请填写姓名", icon: "none" });
    return null;
  }
  const m = num(lunarMonth.value);
  const d = num(lunarDay.value);
  if ((m != null && (m < 1 || m > 12)) || (d != null && (d < 1 || d > 30))) {
    uni.showToast({ title: "农历月份 1–12，日期 1–30", icon: "none" });
    return null;
  }
  const fields: Record<string, unknown> = {
    name: f.name.trim(),
    birthLunarYear: num(lunarYear.value) ?? null,
    birthLunarMonth: m ?? null,
    birthLunarDay: d ?? null,
    birthText: f.birthText || null,
    alive: f.alive !== false,
    deathText: f.alive === false ? f.deathText || null : null,
    sourceNote: f.sourceNote || null,
    pendingVerify: !!f.pendingVerify,
  };
  if (showOrder.value) fields.siblingOrder = f.siblingOrder ?? null;
  if (showMaiden.value) {
    fields.maidenFatherName = f.maidenFatherName || null;
    fields.maidenNativePlace = f.maidenNativePlace || null;
  }
  if (mode.value === "edit") {
    fields.residence = f.residence || null;
    fields.biography = f.biography || null;
    if (showChildrenNote.value) fields.childrenNote = f.childrenNote || null;
  }
  return fields;
}

function resetForm() {
  Object.assign(f, blank());
  lunarYear.value = lunarMonth.value = lunarDay.value = "";
  f.siblingOrder = relation.value === "son" || relation.value === "daughter" ? nextOrder() : undefined;
}

function addMore() {
  const fields = collectFields();
  if (!fields) return;
  batch.value.push({ op: "add", relation: relation.value, fields });
  resetForm();
  uni.pageScrollTo({ scrollTop: 0, duration: 200 });
  uni.showToast({ title: "已加入本次提交，继续填写下一位", icon: "none" });
}

async function submit() {
  const fields = collectFields();
  if (!fields) return;
  const items: ChangeItem[] = mode.value === "edit" ? [{ op: "update", fields }] : [...batch.value, { op: "add", relation: relation.value, fields }];
  const res = await submitChange(anchor.value!.personId, items);
  clearFamilyCache();
  await uni.showModal({
    title: res.applied ? "已生效" : "已提交",
    content: res.applied ? "修改已写入家谱。" : "谱主审核通过后会写入家谱，可在「我的 → 我提交的修改」查看进度。",
    showCancel: false,
  });
  uni.navigateBack();
}
</script>

<style lang="scss" scoped>
.edit {
  padding: 0 32rpx 240rpx;
}

.red {
  color: $kl-primary;
}

.strong {
  font-weight: 600;
}

.small {
  font-size: 24rpx;
}

.mt {
  margin-top: 16rpx;
}

.anchor-bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin: 0 -32rpx 24rpx;
  padding: 20rpx 32rpx;
  background: #f3e8df;
  font-size: 26rpx;

  .anchor-icon {
    width: 44rpx;
    height: 44rpx;
    line-height: 44rpx;
    border-radius: 8rpx;
    background: $kl-primary;
    color: #fff;
    text-align: center;
  }
}

.batch {
  margin-bottom: 24rpx;
  padding: 24rpx 28rpx;

  .batch-title {
    margin-bottom: 12rpx;
    font-size: 26rpx;
    color: #85602a;
  }

  .batch-item {
    display: flex;
    align-items: center;
    gap: 16rpx;
    padding: 12rpx 0;
  }

  .batch-del {
    margin-left: auto;
    font-size: 24rpx;
    color: $kl-ink-3;
  }
}

.section-head {
  margin: 8rpx 0 20rpx;
}

.relations {
  display: flex;
  gap: 16rpx;

  .rel {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 20rpx 0;
    border-radius: 20rpx;
    border: 2rpx solid transparent;
    background: $kl-surface;
    font-size: 28rpx;

    &.on {
      border-color: $kl-primary;
      color: $kl-primary;
      font-weight: 600;
    }

    &.disabled {
      opacity: 0.4;
    }
  }

  .rel-icon {
    width: 72rpx;
    height: 72rpx;
    line-height: 72rpx;
    margin-bottom: 8rpx;
    border-radius: 50%;
    background: $kl-surface-mid;
    text-align: center;
  }
}

.tip {
  margin-top: 16rpx;
  font-size: 24rpx;
  color: #85602a;
}

.block {
  margin-top: 24rpx;
  padding: 28rpx;

  .block-head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8rpx;
  }

  .block-title {
    font-size: 34rpx;
  }

  .req {
    font-size: 22rpx;
    color: $kl-primary;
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

.textarea {
  width: 100%;
  min-height: 200rpx;
  padding: 20rpx 24rpx;
  border-radius: 12rpx;
  background: $kl-surface-mid;
  box-sizing: border-box;
  line-height: 1.7;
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
    color: $kl-ink-2;

    &.on {
      background: $kl-surface;
      color: $kl-primary;
      font-weight: 600;
    }
  }

  &.readonly view:not(.on) {
    opacity: 0.5;
  }
}

.order {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 24rpx;
  padding: 20rpx 24rpx;
  border-radius: 14rpx;
  background: $kl-surface-mid;

  .order-label {
    font-weight: 600;
  }

  .stepper {
    display: flex;
    flex-shrink: 0;
    align-items: center;
    gap: 20rpx;
    white-space: nowrap;

    text:first-child,
    text:last-child {
      width: 64rpx;
      height: 64rpx;
      line-height: 64rpx;
      border-radius: 50%;
      background: $kl-surface;
      text-align: center;
      font-size: 36rpx;
    }
  }
}

.lunar {
  display: flex;
  gap: 12rpx;

  .input {
    flex: 1;
    text-align: center;
  }

  .input:first-child {
    flex: 1.5;
  }
}

.chips {
  display: flex;
  gap: 12rpx;
  margin-top: 16rpx;

  .chip {
    padding: 8rpx 20rpx;
    border-radius: 24rpx;
    background: $kl-surface-mid;
    font-size: 24rpx;

    &.on {
      background: #f6e5c4;
      color: #85602a;
    }
  }
}

.verify {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 24rpx;
  padding: 20rpx 24rpx;
  border-radius: 14rpx;
  background: #fbeeea;
}

.bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 20rpx 32rpx calc(12rpx + env(safe-area-inset-bottom));
  background: rgba(247, 243, 234, 0.97);
  border-top: 1rpx solid $kl-border-soft;

  .bar-btns {
    display: flex;
    gap: 20rpx;

    .btn {
      flex: 1;
    }

    .outline {
      border: 2rpx solid $kl-primary;
      color: $kl-primary;
      background: $kl-surface;
    }
  }

  .bar-note {
    margin-top: 8rpx;
    text-align: center;
    font-size: 22rpx;
  }
}
</style>
