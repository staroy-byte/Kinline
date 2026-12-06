<template>
  <div v-loading="loading" class="kl-dashboard">
    <template v-if="data">
      <!-- 家谱信息 -->
      <section class="card head">
        <div class="hall kl-serif">{{ g.hallName || g.name.slice(0, 1) }}</div>
        <div class="head-main">
          <div class="title-row">
            <span class="title kl-serif">{{ g.name }}</span>
            <span class="kl-tag is-gold">单谱私有库</span>
          </div>
          <div class="meta">
            <span v-if="g.ancestralHome">祖籍：{{ g.ancestralHome }}</span>
            <span v-if="g.founderName">第一世始祖：{{ g.founderName }}</span>
            <span>谱主：{{ g.ownerName ? `${g.ownerName}（第${cn(g.ownerGeneration)}世）` : '尚未认领' }}</span>
          </div>
        </div>
        <div class="head-actions">
          <div class="switch-box">
            <div>
              <div class="switch-title">全局评论开关</div>
              <div class="switch-sub">小程序提审期可一键关闭</div>
            </div>
            <el-switch v-model="commentEnabled" :disabled="!canEditGenealogy" :loading="switching" @change="onCommentChange" />
          </div>
          <el-button v-hasPermi="['kinline:person:export']" type="primary" size="large" icon="Download" @click="exportAll">导出整谱名录</el-button>
        </div>
      </section>

      <!-- 统计卡 -->
      <section class="stats">
        <div class="card stat">
          <div class="stat-label">收录族人总数</div>
          <div class="stat-value kl-serif">{{ data.totalPersons }}<small>人</small></div>
          <div class="stat-sub gold">共 {{ data.generationCount }} 代 · 在世 {{ data.aliveCount }} / 已故 {{ data.deceasedCount }}</div>
          <span class="stat-icon red"><el-icon><User /></el-icon></span>
        </div>
        <div class="card stat">
          <div class="stat-label">已绑定微信族人</div>
          <div class="stat-value kl-serif">{{ data.boundMembers }}<small>人</small></div>
          <div class="stat-sub gold">占在世族人 {{ data.boundRatio }}%</div>
          <span class="stat-icon gold"><el-icon><Iphone /></el-icon></span>
        </div>
        <div class="card stat">
          <div class="stat-label">待处理审核事项</div>
          <div class="stat-value kl-serif" :class="{ red: pendingTotal > 0 }">{{ pendingTotal }}<small>条</small></div>
          <div class="stat-sub">加入申请 {{ data.pendingJoin }} · 资料修改 {{ data.pendingChange }}</div>
          <span class="stat-icon pink"><el-icon><Finished /></el-icon></span>
        </div>
        <div class="card stat">
          <div class="stat-label">近 7 日农历生日</div>
          <div class="stat-value kl-serif">{{ data.upcomingBirthdays.length }}<small>位亲属</small></div>
          <div class="stat-sub ellipsis" :title="birthdayNames">{{ birthdayNames || '近 7 日没有亲属过生日' }}</div>
          <span class="stat-icon olive"><el-icon><Present /></el-icon></span>
        </div>
      </section>

      <section class="grid">
        <!-- 世代分布 -->
        <div class="card gens">
          <div class="section-head">
            <span class="kl-section-title kl-serif">各世代人数分布</span>
            <span class="hint">按父系世代自动计算</span>
          </div>
          <div class="bars">
            <div v-for="(row, i) in data.generations" :key="row.generation" class="bar-row" :class="{ last: i === data.generations.length - 1 }">
              <span class="bar-label">第{{ cn(row.generation) }}世</span>
              <div class="bar-track">
                <div class="bar-fill" :style="{ width: barWidth(row.total), background: barColor(i) }"></div>
              </div>
              <span class="bar-value">{{ row.total }} 人<em v-if="row.alive === 0">（已故）</em></span>
            </div>
            <el-empty v-if="data.generations.length === 0" description="还没有录入人物" :image-size="80" />
          </div>
          <div class="types">
            <div class="type"><span class="dot ink"></span>本宗男性<b class="kl-serif">{{ data.bloodMale }} 人</b></div>
            <div class="type"><span class="dot red"></span>女儿（入一代）<b class="kl-serif">{{ data.daughters }} 人</b></div>
            <div class="type"><span class="dot gold"></span>嫁入配偶 / 女婿<b class="kl-serif">{{ data.spouses }} 人</b></div>
            <div class="type warn" @click="goPending"><span class="dot red"></span>口述待核实人物<b class="kl-serif">{{ data.pendingVerify }} 人</b></div>
          </div>
        </div>

        <div class="side">
          <!-- 最近申请 -->
          <div class="card recent">
            <div class="section-head">
              <span class="kl-section-title kl-serif">最近认领与修改记录</span>
              <router-link to="/genealogy/audit" class="more">去审核 →</router-link>
            </div>
            <div v-for="r in data.recentRequests" :key="r.requestId" class="recent-row">
              <b>{{ r.submitter }}</b>
              <span class="ellipsis">{{ r.summary }}</span>
              <span class="kl-tag" :class="statusClass(r.status)">{{ statusText(r.status) }}</span>
            </div>
            <el-empty v-if="data.recentRequests.length === 0" description="暂无认领与修改申请" :image-size="70" />
          </div>

          <!-- 系统状态 -->
          <div class="card status">
            <div class="section-head">
              <span class="kl-section-title kl-serif">系统与定时任务状态</span>
            </div>
            <div class="status-row">
              <span>农历生日换算与订阅推送（{{ cronText }}）</span>
              <span :class="data.birthdayTemplateConfigured ? 'ok' : 'warn'">● {{ data.birthdayTemplateConfigured ? '已配置' : '未配置模板' }}</span>
            </div>
            <div class="status-row">
              <span>微信小程序接口（登录 / 内容安全）</span>
              <span :class="data.wechatConfigured ? 'ok' : 'warn'">● {{ data.wechatConfigured ? '已配置' : '未配置' }}</span>
            </div>
            <div class="status-row">
              <span>评论与寄语</span>
              <span :class="commentEnabled ? 'ok' : 'warn'">● {{ commentEnabled ? '已开启' : '已关闭' }}</span>
            </div>
          </div>
        </div>
      </section>
    </template>

    <el-empty v-else-if="!loading" class="card" :description="errorText" />
  </div>
</template>

<script setup lang="ts" name="Index">
import { User, Iphone, Finished, Present } from '@element-plus/icons-vue';
import { getDashboard, setCommentEnabled, DashboardVO } from '@/api/kinline/genealogy';
import { checkPermi } from '@/utils/permission';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const router = useRouter();

const loading = ref(true);
const data = ref<DashboardVO>();
const errorText = ref('还没有建立家谱');
const commentEnabled = ref(true);
const switching = ref(false);
const canEditGenealogy = checkPermi(['kinline:genealogy:edit']);

const g = computed(() => data.value!.genealogy);
const pendingTotal = computed(() => (data.value ? data.value.pendingJoin + data.value.pendingChange : 0));
const birthdayNames = computed(() =>
  (data.value?.upcomingBirthdays ?? []).map((b) => `${b.name}${b.daysLeft === 0 ? '（今天）' : `（${b.daysLeft} 天后）`}`).join('、')
);
const maxGen = computed(() => Math.max(1, ...(data.value?.generations ?? []).map((r) => r.total)));

const CN = ['零', '一', '二', '三', '四', '五', '六', '七', '八', '九', '十'];
const cn = (n?: number) => (n == null ? '' : n <= 10 ? CN[n] : n < 20 ? '十' + CN[n - 10] : String(n));

const barWidth = (total: number) => `${Math.max(3, (total / maxGen.value) * 100)}%`;
const BAR_COLORS = ['#4b4630', '#645d46', '#b8935a', '#a23b2c', '#822417'];
const barColor = (i: number) => BAR_COLORS[Math.min(i, BAR_COLORS.length - 1)];

/** 「0 30 8 * * ?」→「每日 08:30」 */
const cronText = computed(() => {
  const parts = (data.value?.birthdayCron ?? '').split(/\s+/);
  if (parts.length >= 3 && /^\d+$/.test(parts[1]) && /^\d+$/.test(parts[2])) {
    return `每日 ${parts[2].padStart(2, '0')}:${parts[1].padStart(2, '0')}`;
  }
  return data.value?.birthdayCron ?? '';
});

const statusText = (s: string) => ({ pending: '待审核', approved: '已通过', rejected: '已驳回' })[s] ?? s;
const statusClass = (s: string) => ({ pending: 'is-red', approved: 'is-green', rejected: '' })[s] ?? '';

const load = async () => {
  loading.value = true;
  try {
    const res = await getDashboard();
    data.value = res.data;
    commentEnabled.value = res.data.genealogy.commentEnabled;
  } catch (e: any) {
    errorText.value = e?.message || '还没有建立家谱';
  } finally {
    loading.value = false;
  }
};

const onCommentChange = async (val: string | number | boolean) => {
  switching.value = true;
  try {
    await setCommentEnabled(Boolean(val));
    proxy?.$modal.msgSuccess(val ? '已开启评论' : '已关闭评论');
  } catch {
    commentEnabled.value = !val;
  } finally {
    switching.value = false;
  }
};

const exportAll = () => {
  proxy?.download('kinline/admin/person/export', {}, `整谱名录_${new Date().toISOString().slice(0, 10)}.xlsx`);
};

const goPending = () => router.push({ path: '/genealogy/person', query: { pendingVerify: '1' } });

onMounted(load);
</script>

<style lang="scss" scoped>
.kl-dashboard {
  padding: 20px;
  min-height: calc(100vh - 84px);
}

.card {
  background: var(--kl-surface-card);
  border: 1px solid var(--kl-border);
  border-radius: 14px;
}

.ellipsis {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 20px;
  padding: 22px 26px;

  .hall {
    padding: 8px 16px;
    border: 1px solid #e5bfb7;
    border-radius: 8px;
    background: #f8e8e4;
    color: var(--kl-primary);
    font-size: 20px;
    letter-spacing: 2px;
  }

  .head-main {
    flex: 1;
    min-width: 260px;
  }

  .title-row {
    display: flex;
    align-items: center;
    gap: 12px;

    .title {
      font-size: 26px;
      font-weight: 600;
    }
  }

  .meta {
    margin-top: 6px;
    color: #6f625b;
    font-size: 14px;

    span + span::before {
      content: ' · ';
      margin: 0 2px;
    }
  }

  .head-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 14px;
  }

  .switch-box {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 10px 16px;
    border: 1px solid var(--kl-border);
    border-radius: 10px;
    background: var(--kl-surface-low);

    .switch-title {
      font-weight: 600;
      text-align: right;
    }

    .switch-sub {
      font-size: 12px;
      color: #8f7d72;
    }
  }
}

.stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 18px;
  margin: 18px 0;
}

.stat {
  position: relative;
  padding: 20px 22px;

  .stat-label {
    color: #6f625b;
  }

  .stat-value {
    margin: 8px 0 6px;
    font-size: 36px;
    line-height: 1.2;

    small {
      margin-left: 6px;
      font-size: 15px;
    }

    &.red {
      color: var(--kl-primary-container);
    }
  }

  .stat-sub {
    font-size: 13px;
    color: #6f625b;

    &.gold {
      color: #8a6420;
    }
  }

  .stat-icon {
    position: absolute;
    top: 20px;
    right: 20px;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 46px;
    height: 46px;
    border-radius: 10px;
    font-size: 22px;

    &.red { background: #f6e3df; color: var(--kl-primary-container); }
    &.gold { background: #fbecd2; color: #a8782f; }
    &.pink { background: #f9e1e1; color: var(--kl-primary-container); }
    &.olive { background: #efe9da; color: #645d46; }
  }
}

.grid {
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  gap: 18px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;

  .hint {
    font-size: 13px;
    color: #8f7d72;
  }

  .more {
    font-size: 13px;
    color: var(--kl-primary);
  }
}

.gens {
  display: flex;
  flex-direction: column;
  padding: 22px 26px;

  .bars {
    flex: 1;
  }

  .bar-row {
    display: flex;
    align-items: center;
    gap: 20px;
    margin-bottom: 22px;

    &.last {
      color: var(--kl-primary-container);
      font-weight: 600;
    }
  }

  .bar-label {
    width: 64px;
  }

  .bar-track {
    flex: 1;
    height: 16px;
    border-radius: 8px;
    background: #f0ebe1;
    overflow: hidden;
  }

  .bar-fill {
    height: 100%;
    border-radius: 8px;
    transition: width 0.4s;
  }

  .bar-value {
    width: 110px;
    text-align: right;

    em {
      font-style: normal;
      color: #8f7d72;
      font-weight: normal;
    }
  }

  .types {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
    gap: 14px;
    padding-top: 18px;
    border-top: 1px solid var(--kl-border);
  }

  .type {
    padding: 12px 16px;
    border-radius: 10px;
    background: var(--kl-surface-low);
    font-size: 13px;
    color: #6f625b;

    b {
      display: block;
      margin-top: 6px;
      font-size: 20px;
      font-weight: normal;
      color: var(--kl-ink);
    }

    &.warn {
      cursor: pointer;
      border: 1px solid #ecc9c2;
      background: #fbeeea;
      color: var(--kl-primary);

      b {
        color: var(--kl-primary);
      }
    }
  }

  .dot {
    display: inline-block;
    width: 8px;
    height: 8px;
    margin-right: 6px;
    border-radius: 50%;

    &.ink { background: #4b4630; }
    &.red { background: var(--kl-primary-container); }
    &.gold { background: #a8782f; }
  }
}

.side {
  display: flex;
  flex-direction: column;
  gap: 18px;

  .recent {
    flex: 1;
    padding: 22px 24px;
  }

  .recent-row {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 10px;
    padding: 12px 14px;
    border-radius: 8px;
    background: var(--kl-surface-low);

    .ellipsis {
      flex: 1;
      color: #5c504a;
    }
  }

  .status {
    padding: 22px 24px;
  }

  .status-row {
    display: flex;
    justify-content: space-between;
    padding: 10px 0;
    border-bottom: 1px solid var(--kl-border);
    font-size: 14px;

    &:last-child {
      border-bottom: none;
    }

    .ok {
      color: var(--kl-success);
      font-weight: 600;
    }

    .warn {
      color: #b8792a;
      font-weight: 600;
    }
  }
}

@media (max-width: 1200px) {
  .grid {
    grid-template-columns: 1fr;
  }
}
</style>
