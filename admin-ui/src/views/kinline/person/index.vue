<template>
  <div class="kl-person">
    <!-- 左侧世代树 -->
    <aside class="card tree">
      <el-input v-model="treeFilter" placeholder="筛选世代或状态" prefix-icon="Search" clearable />
      <div class="tree-root">▾ {{ stats?.genealogyName || '家谱' }}（{{ stats?.total ?? 0 }}人）</div>
      <div class="tree-item" :class="{ active: view === 'all' }" @click="pickView('all')">
        <span>全部世代</span><b>{{ stats?.total ?? 0 }}</b>
      </div>
      <div
        v-for="g in filteredGenerations"
        :key="g.generation"
        class="tree-item sub"
        :class="{ active: view === 'gen' && queryParams.generation === g.generation }"
        @click="pickView('gen', g.generation)"
      >
        <span>第{{ cn(g.generation) }}世</span><b>{{ g.total }}人</b>
      </div>
      <div class="tree-divider">数据核查视图</div>
      <div class="tree-item check" :class="{ active: view === 'pending' }" @click="pickView('pending')">
        <span>待核实人物</span><b class="badge">{{ stats?.pendingVerify ?? 0 }}</b>
      </div>
      <div class="tree-item" :class="{ active: view === 'bound' }" @click="pickView('bound')">
        <span>已绑定微信成员</span><b>{{ stats?.bound ?? 0 }}</b>
      </div>
    </aside>

    <main class="main">
      <!-- 筛选 -->
      <section class="card search">
        <el-form :model="queryParams" inline @submit.prevent>
          <el-form-item label="姓名">
            <el-input v-model="queryParams.name" placeholder="请输入姓名" clearable style="width: 160px" @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="身份类型">
            <el-select v-model="queryParams.memberType" placeholder="全部类型" clearable style="width: 140px">
              <el-option v-for="(label, key) in MEMBER_TYPES" :key="key" :label="label" :value="key" />
            </el-select>
          </el-form-item>
          <el-form-item label="微信认领">
            <el-select v-model="queryParams.bound" placeholder="全部状态" clearable style="width: 130px">
              <el-option label="已绑定" :value="true" />
              <el-option label="未认领" :value="false" />
            </el-select>
          </el-form-item>
          <el-form-item label="生存状态">
            <el-select v-model="queryParams.alive" placeholder="全部" clearable style="width: 110px">
              <el-option label="在世" :value="true" />
              <el-option label="已故" :value="false" />
            </el-select>
          </el-form-item>
          <el-form-item class="search-btns">
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>
      </section>

      <!-- 列表 -->
      <section class="card table-card">
        <div class="toolbar">
          <el-button v-hasPermi="['kinline:person:add']" type="primary" icon="Plus" @click="handleAdd">新增人物</el-button>
          <el-button v-hasPermi="['kinline:person:edit']" class="btn-soft-red" icon="Edit" :disabled="ids.length !== 1" @click="handleUpdate()">修改</el-button>
          <el-button v-hasPermi="['kinline:person:remove']" class="btn-soft-red" icon="Delete" :disabled="ids.length === 0" @click="handleDelete()">删除</el-button>
          <el-button v-hasPermi="['kinline:person:export']" icon="Download" @click="handleExport">导出名录</el-button>
          <span class="flex-1"></span>
          <el-tooltip content="刷新" placement="top">
            <el-button circle icon="Refresh" @click="refreshAll" />
          </el-tooltip>
        </div>

        <el-table v-loading="loading" :data="personList" @selection-change="(rows: PersonVO[]) => (ids = rows.map((r) => r.personId))">
          <el-table-column type="selection" width="46" />
          <el-table-column label="姓名" min-width="120">
            <template #default="{ row }">
              <span class="name kl-serif">{{ row.name }}</span>
              <span v-if="row.owner" class="owner-tag">谱主</span>
            </template>
          </el-table-column>
          <el-table-column label="性别" width="64">
            <template #default="{ row }">
              <span :class="{ female: row.gender === 'F' }">{{ row.gender === 'M' ? '男' : '女' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="世代与排行" min-width="150">
            <template #default="{ row }">
              <span class="kl-tag" :class="genTagClass(row)">
                第{{ cn(row.generation) }}世{{ row.rankLabel ? ' · ' + row.rankLabel : '' }}{{ isDaughter(row) ? '（入一代）' : '' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="公历 / 农历生辰" prop="lifeText" min-width="200" show-overflow-tooltip />
          <el-table-column label="父母 / 配偶" prop="relationText" min-width="190" show-overflow-tooltip />
          <el-table-column label="微信认领" min-width="110">
            <template #default="{ row }">
              <span v-if="row.boundNickname" class="bound">已绑定 · {{ row.boundNickname }}</span>
              <span v-else-if="row.alive === false" class="muted">—</span>
              <span v-else class="muted">未认领</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="86">
            <template #default="{ row }">
              <span v-if="row.pendingVerify" class="kl-tag is-gold">待核实</span>
              <span v-else-if="row.alive === false" class="kl-tag">已故</span>
              <span v-else class="kl-tag is-green">在世</span>
            </template>
          </el-table-column>
          <el-table-column label="来源" prop="sourceNote" min-width="100" show-overflow-tooltip>
            <template #default="{ row }">{{ row.sourceNote || '—' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right" align="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">详情</el-button>
              <el-button v-hasPermi="['kinline:person:edit']" link type="primary" @click="handleUpdate(row)">编辑</el-button>
              <el-button v-hasPermi="['kinline:person:remove']" link type="primary" @click="handleDelete(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </section>
    </main>

    <!-- 新增 / 修改 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="820px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <div class="form-section">基本信息</div>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="姓名" prop="name"><el-input v-model="form.name" maxlength="32" placeholder="如：李建国、王氏" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="身份类型" prop="memberType">
              <el-radio-group v-model="form.memberType">
                <el-radio-button v-for="(label, key) in MEMBER_TYPES" :key="key" :value="key">{{ label }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="性别" prop="gender">
              <el-radio-group v-model="form.gender">
                <el-radio value="M">男</el-radio>
                <el-radio value="F">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="世代" prop="generation">
              <el-input-number v-model="form.generation" :min="1" :max="30" controls-position="right" style="width: 100%" @change="loadRelativeOptions" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.memberType === 'clan'" :span="8">
            <el-form-item label="同辈排行">
              <el-input-number v-model="form.siblingOrder" :min="1" :max="30" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <div v-if="form.memberType === 'clan'" class="form-tip">同辈排行在同一父亲名下的子女间不分男女统一排序（如长女为 1、次子为 2），显示时再按性别称「长子 / 次女」。</div>

        <div class="form-section">亲属关系</div>
        <el-row :gutter="16">
          <template v-if="form.memberType === 'clan'">
            <el-col :span="12">
              <el-form-item label="父亲">
                <el-select v-model="form.fatherId" filterable clearable placeholder="上一世男性" style="width: 100%">
                  <el-option v-for="p in parentOptions.filter((x) => x.gender === 'M')" :key="p.personId" :label="optionLabel(p)" :value="p.personId" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="母亲">
                <el-select v-model="form.motherId" filterable clearable placeholder="上一世女性" style="width: 100%">
                  <el-option v-for="p in parentOptions.filter((x) => x.gender === 'F')" :key="p.personId" :label="optionLabel(p)" :value="p.personId" />
                </el-select>
              </el-form-item>
            </el-col>
          </template>
          <el-col :span="12">
            <el-form-item label="配偶">
              <el-select v-model="form.spouseId" filterable clearable placeholder="同世代" style="width: 100%">
                <el-option v-for="p in spouseOptions" :key="p.personId" :label="optionLabel(p)" :value="p.personId" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <div v-if="!parentOptions.length && form.memberType === 'clan' && (form.generation ?? 1) > 1" class="form-tip">第{{ cn((form.generation ?? 2) - 1) }}世还没有人物，可先录入上一世。</div>

        <div class="form-section">生辰与生卒</div>
        <el-row :gutter="16">
          <el-col :span="10">
            <el-form-item label="农历生辰">
              <div class="lunar">
                <el-input-number v-model="form.birthLunarYear" :min="1600" :max="2100" :controls="false" placeholder="年" />
                <el-input-number v-model="form.birthLunarMonth" :min="1" :max="12" :controls="false" placeholder="月" />
                <el-input-number v-model="form.birthLunarDay" :min="1" :max="30" :controls="false" placeholder="日" />
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label-width="0"><el-checkbox v-model="form.birthLunarLeap">闰月</el-checkbox></el-form-item>
          </el-col>
          <el-col :span="10">
            <el-form-item label="生辰备注"><el-input v-model="form.birthText" placeholder="不详时填写，如：约 1885 年" /></el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="是否在世">
              <el-switch v-model="form.alive" active-text="在世" inactive-text="已故" inline-prompt />
            </el-form-item>
          </el-col>
          <el-col v-if="form.alive === false" :span="16">
            <el-form-item label="卒年"><el-input v-model="form.deathText" placeholder="如：1976 年、民国三十年、不详" /></el-form-item>
          </el-col>
          <el-col v-else :span="16">
            <el-form-item label="隐藏生日">
              <el-checkbox v-model="form.birthdayHidden">不在「近期生日」显示，也不推送提醒</el-checkbox>
            </el-form-item>
          </el-col>
        </el-row>

        <template v-if="form.memberType !== 'clan'">
          <div class="form-section">娘家信息</div>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="娘家父亲"><el-input v-model="form.maidenFatherName" /></el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="娘家籍贯"><el-input v-model="form.maidenNativePlace" placeholder="如：泉州惠安" /></el-form-item>
            </el-col>
          </el-row>
        </template>

        <div class="form-section">其他</div>
        <el-row :gutter="16">
          <el-col v-if="form.memberType === 'clan' && form.gender === 'F'" :span="24">
            <el-form-item label="子女简述">
              <el-input v-model="form.childrenNote" placeholder="女儿入一代，子女只以文字记录，如：长子王志远（1975）" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="居住地"><el-input v-model="form.residence" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="资料来源"><el-input v-model="form.sourceNote" placeholder="如：老谱整理、三叔公口述" /></el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="生平简介"><el-input v-model="form.biography" type="textarea" :rows="3" /></el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="待核实"><el-checkbox v-model="form.pendingVerify">口述资料尚未核实，在核查视图中列出</el-checkbox></el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取 消</el-button>
        <el-button :loading="submitting" type="primary" @click="submitForm">保 存</el-button>
      </template>
    </el-dialog>

    <!-- 详情 -->
    <el-drawer v-model="detail.visible" :title="detail.row?.name" size="420px" append-to-body>
      <el-descriptions v-if="detail.row" :column="1" border>
        <el-descriptions-item label="世代与排行">第{{ cn(detail.row.generation) }}世 · {{ detail.row.rankLabel || '—' }}</el-descriptions-item>
        <el-descriptions-item label="身份">{{ MEMBER_TYPES[detail.row.memberType] }}</el-descriptions-item>
        <el-descriptions-item label="性别">{{ detail.row.gender === 'M' ? '男' : '女' }}</el-descriptions-item>
        <el-descriptions-item label="生卒">{{ detail.row.lifeText }}</el-descriptions-item>
        <el-descriptions-item label="父母 / 配偶">{{ detail.row.relationText }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.row.maidenFatherName || detail.row.maidenNativePlace" label="娘家">
          {{ [detail.row.maidenFatherName, detail.row.maidenNativePlace].filter(Boolean).join(' · ') }}
        </el-descriptions-item>
        <el-descriptions-item v-if="detail.row.childrenNote" label="子女简述">{{ detail.row.childrenNote }}</el-descriptions-item>
        <el-descriptions-item label="居住地">{{ detail.row.residence || '—' }}</el-descriptions-item>
        <el-descriptions-item label="微信认领">{{ detail.row.boundNickname || '未认领' }}</el-descriptions-item>
        <el-descriptions-item label="资料来源">{{ detail.row.sourceNote || '—' }}</el-descriptions-item>
        <el-descriptions-item label="生平">{{ detail.row.biography || '—' }}</el-descriptions-item>
      </el-descriptions>
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="KinlinePerson">
import {
  listPerson,
  getPersonStats,
  listPersonOptions,
  getPerson,
  addPerson,
  updatePerson,
  delPerson,
  PersonVO,
  PersonForm,
  PersonQuery,
  PersonStats,
  MemberType
} from '@/api/kinline/person';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();

const MEMBER_TYPES: Record<MemberType, string> = { clan: '本宗', spouse: '嫁入配偶', son_in_law: '女婿' };
const CN = ['零', '一', '二', '三', '四', '五', '六', '七', '八', '九', '十'];
const cn = (n?: number) => (n == null ? '' : n <= 10 ? CN[n] : n < 20 ? '十' + CN[n - 10] : String(n));

const stats = ref<PersonStats>();
const treeFilter = ref('');
const view = ref<'all' | 'gen' | 'pending' | 'bound'>('all');
const filteredGenerations = computed(() =>
  (stats.value?.generations ?? []).filter((g) => !treeFilter.value || `第${cn(g.generation)}世`.includes(treeFilter.value))
);

const personList = ref<PersonVO[]>([]);
const loading = ref(false);
const total = ref(0);
const ids = ref<string[]>([]);
const queryParams = reactive<PersonQuery>({
  pageNum: 1,
  pageSize: 10,
  name: '',
  generation: undefined,
  memberType: '',
  alive: '',
  bound: '',
  pendingVerify: undefined
});

const clean = (q: PersonQuery) => Object.fromEntries(Object.entries(q).filter(([, v]) => v !== '' && v !== undefined && v !== null)) as PersonQuery;

const getList = async () => {
  loading.value = true;
  try {
    const res: any = await listPerson(clean(queryParams));
    personList.value = res.rows;
    total.value = res.total;
  } finally {
    loading.value = false;
  }
};

const loadStats = async () => {
  stats.value = (await getPersonStats()).data;
};

const refreshAll = () => Promise.all([getList(), loadStats()]);

const pickView = (v: typeof view.value, generation?: number) => {
  view.value = v;
  queryParams.generation = v === 'gen' ? generation : undefined;
  queryParams.pendingVerify = v === 'pending' ? true : undefined;
  queryParams.bound = v === 'bound' ? true : '';
  handleQuery();
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetQuery = () => {
  Object.assign(queryParams, { name: '', memberType: '', alive: '', bound: '', generation: undefined, pendingVerify: undefined });
  view.value = 'all';
  handleQuery();
};

const isDaughter = (row: PersonVO) => row.memberType === 'clan' && row.gender === 'F';
const genTagClass = (row: PersonVO) => (row.memberType !== 'clan' ? 'is-gold' : isDaughter(row) ? 'is-red' : '');

// ---------- 表单 ----------
const formRef = ref<ElFormInstance>();
const dialog = reactive({ visible: false, title: '' });
const submitting = ref(false);
const emptyForm = (): PersonForm => ({
  personId: undefined,
  name: '',
  gender: 'M',
  generation: queryParams.generation ?? 1,
  siblingOrder: undefined,
  memberType: 'clan',
  birthLunarLeap: false,
  alive: true,
  birthdayHidden: false,
  pendingVerify: false
});
const form = ref<PersonForm>(emptyForm());
const rules: ElFormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  generation: [{ required: true, message: '请填写世代', trigger: 'change' }],
  memberType: [{ required: true, message: '请选择身份类型', trigger: 'change' }]
};

const parentOptions = ref<PersonVO[]>([]);
const spouseOptions = ref<PersonVO[]>([]);
const optionLabel = (p: PersonVO) => `${p.name}（${p.rankLabel || MEMBER_TYPES[p.memberType]}）`;

const loadRelativeOptions = async () => {
  const gen = form.value.generation ?? 1;
  const [parents, peers] = await Promise.all([gen > 1 ? listPersonOptions(gen - 1) : Promise.resolve({ data: [] as PersonVO[] }), listPersonOptions(gen)]);
  parentOptions.value = parents.data.filter((p) => p.memberType !== 'son_in_law');
  spouseOptions.value = peers.data.filter((p) => p.personId !== form.value.personId);
};

const handleAdd = async () => {
  form.value = emptyForm();
  dialog.title = '新增人物';
  dialog.visible = true;
  await loadRelativeOptions();
};

const handleUpdate = async (row?: PersonVO) => {
  const id = row?.personId ?? ids.value[0];
  const { data } = await getPerson(id);
  form.value = { ...data };
  dialog.title = `修改人物 · ${data.name}`;
  dialog.visible = true;
  await loadRelativeOptions();
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const data = { ...form.value };
    if (data.memberType !== 'clan') {
      data.fatherId = undefined;
      data.motherId = undefined;
      data.siblingOrder = undefined;
    }
    submitting.value = true;
    try {
      if (data.personId) {
        await updatePerson(data);
      } else {
        await addPerson(data);
      }
      proxy?.$modal.msgSuccess('保存成功');
      dialog.visible = false;
      refreshAll();
    } finally {
      submitting.value = false;
    }
  });
};

const handleDelete = async (row?: PersonVO) => {
  const targets = row ? [row.personId] : ids.value;
  const names = row ? row.name : personList.value.filter((p) => targets.includes(p.personId)).map((p) => p.name).join('、');
  await proxy?.$modal.confirm(`确定删除「${names}」吗？其父母、婚姻关系会一并移除。`);
  await delPerson(targets);
  proxy?.$modal.msgSuccess('已删除');
  refreshAll();
};

const handleExport = () => {
  proxy?.download('kinline/admin/person/export', clean({ ...queryParams, pageNum: undefined, pageSize: undefined } as any), `整谱名录_${new Date().toISOString().slice(0, 10)}.xlsx`);
};

// ---------- 详情 ----------
const detail = reactive<{ visible: boolean; row?: PersonVO }>({ visible: false });
const openDetail = (row: PersonVO) => {
  detail.row = row;
  detail.visible = true;
};

onMounted(() => {
  if (route.query.pendingVerify) {
    view.value = 'pending';
    queryParams.pendingVerify = true;
  }
  refreshAll();
});
</script>

<style lang="scss" scoped>
.kl-person {
  display: flex;
  gap: 18px;
  padding: 20px;
  min-height: calc(100vh - 84px);
}

.card {
  background: var(--kl-surface-card);
  border: 1px solid var(--kl-border);
  border-radius: 14px;
}

.tree {
  flex: 0 0 250px;
  align-self: flex-start;
  padding: 16px;

  .tree-root {
    margin: 18px 6px 8px;
    color: #4a403b;
  }

  .tree-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 10px 14px;
    margin-bottom: 4px;
    border-radius: 8px;
    cursor: pointer;
    color: #3a302c;

    b {
      font-weight: normal;
      color: #8f7d72;
    }

    &.sub {
      padding-left: 22px;
    }

    &:hover {
      background: var(--kl-surface-low);
    }

    &.active {
      background: #f8e4e0;
      color: var(--kl-primary);
      font-weight: 600;

      b {
        color: var(--kl-primary);
      }
    }

    &.check span {
      color: #9a6a1f;
    }

    .badge {
      padding: 0 8px;
      border-radius: 10px;
      background: var(--kl-gold-soft);
      color: #8a6420;
    }
  }

  .tree-divider {
    margin: 14px 6px 8px;
    padding-top: 14px;
    border-top: 1px solid var(--kl-border);
    font-size: 13px;
    color: #8f7d72;
  }
}

.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.search {
  padding: 16px 20px 0;

  .search-btns {
    float: right;
    margin-right: 0;
  }
}

.table-card {
  flex: 1;
  padding: 18px 20px;

  .toolbar {
    display: flex;
    align-items: center;
    gap: 4px;
    margin-bottom: 16px;

    .flex-1 {
      flex: 1;
    }
  }

  .btn-soft-red {
    --el-button-text-color: var(--kl-primary);
    --el-button-border-color: #ecc9c2;
    --el-button-bg-color: #fbeeea;
    --el-button-hover-text-color: var(--kl-primary);
    --el-button-hover-bg-color: #f6dfd9;
    --el-button-hover-border-color: #e2b2a8;
  }

  .name {
    font-size: 15px;
  }

  .owner-tag {
    margin-left: 6px;
    padding: 0 5px;
    border-radius: 3px;
    background: var(--kl-primary-container);
    color: #fff;
    font-size: 11px;
  }

  .female {
    color: var(--kl-primary-container);
  }

  .bound {
    color: var(--kl-success);
    font-weight: 600;
  }

  .muted {
    color: #9a8d85;
  }
}

.form-section {
  margin: 4px 0 14px;
  padding-left: 10px;
  border-left: 3px solid var(--kl-primary);
  font-weight: 600;
  color: var(--kl-ink);
}

.form-tip {
  margin: -8px 0 16px 96px;
  font-size: 12px;
  color: #8f7d72;
}

.lunar {
  display: flex;
  gap: 6px;

  .el-input-number {
    width: 28%;

    &:first-child {
      width: 44%;
    }
  }
}

@media (max-width: 1100px) {
  .kl-person {
    flex-direction: column;
  }

  .tree {
    flex: none;
    align-self: stretch;
  }
}
</style>
