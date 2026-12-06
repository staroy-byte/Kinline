<template>
  <div class="kl-page">
    <div class="grid">
      <!-- 基础信息 -->
      <section class="card">
        <div class="kl-section-title kl-serif">家谱基础信息</div>
        <el-form ref="formRef" v-loading="loading" :model="form" :rules="rules" label-width="96px" class="form">
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="姓氏" prop="surname"><el-input v-model="form.surname" maxlength="4" /></el-form-item>
            </el-col>
            <el-col :span="16">
              <el-form-item label="谱名" prop="name"><el-input v-model="form.name" maxlength="30" placeholder="如：李氏家谱" /></el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="堂号"><el-input v-model="form.hallName" maxlength="20" placeholder="如：陇西堂" /></el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="祖籍"><el-input v-model="form.ancestralHome" maxlength="60" placeholder="如：福建泉州" /></el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="第一世始祖">
                <el-select v-model="form.founderPersonId" filterable clearable placeholder="从第一世人物中选择" style="width: 100%">
                  <el-option v-for="p in founderOptions" :key="p.personId" :label="`${p.name}（${p.rankLabel || '第一世'}）`" :value="p.personId" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="家训"><el-input v-model="form.familyMotto" type="textarea" :rows="2" maxlength="500" show-word-limit /></el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="谱序"><el-input v-model="form.preface" type="textarea" :rows="6" maxlength="5000" show-word-limit /></el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="评论与寄语">
                <el-switch v-model="form.commentEnabled" active-text="开启" inactive-text="关闭" inline-prompt />
                <span class="hint">小程序提审期可暂时关闭，族人将不能评论和写寄语</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item>
            <el-button v-hasPermi="['kinline:genealogy:edit']" type="primary" :loading="saving" @click="save">保存</el-button>
          </el-form-item>
        </el-form>
      </section>

      <!-- 生日提醒 -->
      <section class="card">
        <div class="head">
          <span class="kl-section-title kl-serif">生日提醒预览</span>
          <div class="head-actions">
            <el-date-picker v-model="planDate" type="date" value-format="YYYY-MM-DD" :clearable="false" style="width: 150px" @change="loadPlan" />
            <el-button v-hasPermi="['kinline:genealogy:edit']" :loading="running" @click="runNow">立即执行一次</el-button>
          </div>
        </div>
        <p class="hint block">
          每天定时检查：寿星农历生日前 1 天和当天，提醒其父母、祖父母、子女、孙辈中已加入家谱的族人。族人需在小程序「我的」里开启生日提醒（每授权一次可收到一条）。
        </p>
        <el-table v-loading="planLoading" :data="plan" empty-text="这一天没有需要提醒的生日">
          <el-table-column label="寿星" width="90">
            <template #default="{ row }"><span class="kl-serif name">{{ row.name }}</span></template>
          </el-table-column>
          <el-table-column label="生日" width="150">
            <template #default="{ row }">农历{{ row.lunarText }}<br /><span class="muted">公历 {{ row.solarDate }}</span></template>
          </el-table-column>
          <el-table-column label="提醒" width="90">
            <template #default="{ row }">
              <span class="kl-tag" :class="row.daysBefore === 0 ? 'is-red' : 'is-gold'">{{ row.daysBefore === 0 ? '当天' : `提前 ${row.daysBefore} 天` }}</span>
            </template>
          </el-table-column>
          <el-table-column label="收件人（剩余提醒次数）" min-width="260">
            <template #default="{ row }">
              <span v-if="!row.recipients.length" class="muted">直系亲属中还没有人加入家谱</span>
              <div v-for="r in row.recipients" :key="r.memberId" class="recipient">
                {{ r.name }}<span class="muted">（寿星是他的{{ r.relation }}）</span>
                <span class="kl-tag" :class="r.remaining > 0 ? 'is-green' : ''">{{ r.remaining > 0 ? `${r.remaining} 次` : '未订阅' }}</span>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts" name="KinlineGenealogy">
import { getCurrentGenealogy } from '@/api/kinline/genealogy';
import { listPersonOptions, PersonVO } from '@/api/kinline/person';
import { getBirthdayPlan, runBirthdayReminder, updateGenealogyInfo, GenealogyInfo, Reminder } from '@/api/kinline/admin';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const formRef = ref<ElFormInstance>();
const loading = ref(true);
const saving = ref(false);
const form = ref<GenealogyInfo>({ surname: '', name: '', commentEnabled: true });
const founderOptions = ref<PersonVO[]>([]);
const rules: ElFormRules = {
  surname: [{ required: true, message: '请填写姓氏', trigger: 'blur' }],
  name: [{ required: true, message: '请填写谱名', trigger: 'blur' }]
};

const today = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
};
const planDate = ref(today());
const plan = ref<Reminder[]>([]);
const planLoading = ref(false);
const running = ref(false);

const load = async () => {
  loading.value = true;
  try {
    const [g, founders] = await Promise.all([getCurrentGenealogy(), listPersonOptions(1)]);
    if (g.data) {
      const d = g.data as any;
      form.value = {
        surname: d.surname,
        name: d.name,
        hallName: d.hallName,
        ancestralHome: d.ancestralHome,
        founderPersonId: d.founderPersonId,
        preface: d.preface,
        familyMotto: d.familyMotto,
        commentEnabled: d.commentEnabled !== false
      };
    }
    founderOptions.value = founders.data.filter((p) => p.memberType === 'clan');
  } finally {
    loading.value = false;
  }
};

const save = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    saving.value = true;
    try {
      await updateGenealogyInfo(form.value);
      proxy?.$modal.msgSuccess('已保存');
    } finally {
      saving.value = false;
    }
  });
};

const loadPlan = async () => {
  planLoading.value = true;
  try {
    plan.value = (await getBirthdayPlan(planDate.value)).data;
  } finally {
    planLoading.value = false;
  }
};

const runNow = async () => {
  await proxy?.$modal.confirm('立即执行今天的生日提醒？同一天已发过的不会重复发送。');
  running.value = true;
  try {
    const r = (await runBirthdayReminder()).data;
    const msg = r.dryRun
      ? `服务器未配置微信或提醒模板，本次只记录日志：共 ${r.reminders} 位寿星`
      : `共 ${r.reminders} 位寿星，已发送 ${r.sent} 条；未订阅 ${r.skippedNoQuota}，今日已发过 ${r.skippedDuplicate}`;
    proxy?.$modal.alert(msg, '执行结果');
    loadPlan();
  } finally {
    running.value = false;
  }
};

onMounted(() => {
  load();
  loadPlan();
});
</script>

<style lang="scss" scoped>
.kl-page {
  padding: 20px;
}

.grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

@media (max-width: 1200px) {
  .grid {
    grid-template-columns: 1fr;
  }
}

.card {
  padding: 22px 24px;
  background: var(--kl-surface-card);
  border: 1px solid var(--kl-border);
  border-radius: 14px;
}

.form {
  margin-top: 18px;
}

.head {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  justify-content: space-between;

  .head-actions {
    display: flex;
    gap: 10px;
  }
}

.hint {
  margin-left: 12px;
  font-size: 13px;
  color: #8f7d72;

  &.block {
    margin: 12px 0 14px;
    line-height: 1.7;
  }
}

.name {
  font-size: 15px;
}

.muted {
  color: #8f7d72;
}

.recipient {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  padding: 2px 0;
  white-space: nowrap;
}
</style>
