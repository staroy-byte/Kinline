<template>
  <div v-loading="loading" class="kl-page">
    <div class="stats">
      <div class="card stat"><span class="muted">待审核</span><b class="kl-serif red">{{ data?.pending ?? 0 }}</b></div>
      <div class="card stat"><span class="muted">今日已处理</span><b class="kl-serif gold">{{ data?.processedToday ?? 0 }}</b></div>
      <div class="card stat tip">
        谱主也可以在小程序「我的 → 审核中心」处理。后台审核会记录审核人账号，通过后立即写入家谱并记入修订日志。
      </div>
    </div>

    <el-tabs v-model="tab" class="tabs">
      <el-tab-pane :label="`加入申请（${data?.joins.length ?? 0}）`" name="join">
        <div class="list">
          <div v-for="j in data?.joins ?? []" :key="j.memberId" class="card item">
            <div class="item-head">
              <span class="kl-serif title">{{ j.nickname }}</span>
              <span class="kl-tag" :class="j.applyType === 'claim' ? 'is-red' : 'is-gold'">{{ j.applyType === 'claim' ? '认领身份' : '申请建档' }}</span>
              <span class="muted time">{{ j.createTime }}</span>
            </div>
            <div class="lines">
              <div v-for="(l, i) in j.lines" :key="i" class="line"><span class="muted">{{ l.label }}</span><b>{{ l.after }}</b></div>
            </div>
            <div v-hasPermi="['kinline:audit:review']" class="ops">
              <el-button @click="decide('join', j.memberId, false)">拒绝</el-button>
              <el-button type="primary" @click="decide('join', j.memberId, true)">通过</el-button>
            </div>
          </div>
          <el-empty v-if="data && !data.joins.length" description="没有待审核的加入申请" :image-size="80" />
        </div>
      </el-tab-pane>

      <el-tab-pane :label="`信息修改（${data?.changes.length ?? 0}）`" name="change">
        <div class="list">
          <div v-for="c in data?.changes ?? []" :key="c.requestId" class="card item">
            <div class="item-head">
              <span class="kl-serif title">{{ c.title }}</span>
              <span class="muted time">{{ c.createTime }}</span>
            </div>
            <div class="meta">修改对象：<b class="red">{{ c.anchorText }}</b><span v-if="c.submitterName" class="muted"> · 提交人：{{ c.submitterName }}</span></div>
            <div v-for="(l, i) in c.lines" :key="i" class="diff">
              <div class="diff-label">{{ l.label }}</div>
              <div>
                <template v-if="l.before != null"><s class="muted">{{ l.before }}</s><span class="arrow">→</span></template>
                <span class="after">{{ l.after }}</span>
              </div>
            </div>
            <div v-if="c.note" class="muted note">信息来源：{{ c.note }}</div>
            <div v-hasPermi="['kinline:audit:review']" class="ops">
              <el-button @click="decide('change', c.requestId, false)">驳回</el-button>
              <el-button type="primary" @click="decide('change', c.requestId, true)">通过并写入家谱</el-button>
            </div>
          </div>
          <el-empty v-if="data && !data.changes.length" description="没有待审核的信息修改" :image-size="80" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts" name="KinlineAudit">
import { getAuditOverview, reviewChange, reviewJoin, AuditOverview } from '@/api/kinline/admin';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const loading = ref(true);
const data = ref<AuditOverview>();
const tab = ref<'join' | 'change'>('join');

const load = async () => {
  loading.value = true;
  try {
    data.value = (await getAuditOverview()).data;
    if (!data.value.joins.length && data.value.changes.length) tab.value = 'change';
  } finally {
    loading.value = false;
  }
};

const decide = async (kind: 'join' | 'change', id: string, approve: boolean) => {
  let comment = '';
  if (approve) {
    await proxy?.$modal.confirm(kind === 'join' ? '确认通过该族人的加入申请？' : '确认通过并写入家谱？');
  } else {
    const res: any = await ElMessageBox.prompt('驳回原因（可不填，会告知申请人）', kind === 'join' ? '拒绝加入' : '驳回修改', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: '如：身份信息与谱中记录不符'
    });
    comment = res.value || '';
  }
  if (kind === 'join') await reviewJoin(id, approve, comment);
  else await reviewChange(id, approve, comment);
  proxy?.$modal.msgSuccess(approve ? '已通过' : '已驳回');
  load();
};

onMounted(load);
</script>

<style lang="scss" scoped>
.kl-page {
  padding: 20px;
}

.card {
  background: var(--kl-surface-card);
  border: 1px solid var(--kl-border);
  border-radius: 14px;
}

.muted {
  color: #8f7d72;
}

.red {
  color: var(--kl-primary-container);
}

.gold {
  color: #8a6420;
}

.stats {
  display: grid;
  grid-template-columns: 180px 180px 1fr;
  gap: 16px;

  .stat {
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 16px 20px;

    b {
      font-size: 30px;
      font-weight: normal;
    }

    &.tip {
      justify-content: center;
      font-size: 13px;
      line-height: 1.7;
      color: #6f625b;
    }
  }
}

.tabs {
  margin-top: 16px;
}

.list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(420px, 1fr));
  gap: 16px;
}

.item {
  padding: 18px 20px;

  .item-head {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .title {
    font-size: 18px;
  }

  .time {
    margin-left: auto;
    font-size: 13px;
  }

  .meta {
    margin-top: 6px;
    font-size: 14px;
  }

  .lines {
    margin-top: 12px;
    padding: 8px 14px;
    border-radius: 8px;
    background: var(--kl-surface-low);
  }

  .line {
    display: flex;
    justify-content: space-between;
    gap: 16px;
    padding: 6px 0;
  }

  .diff {
    margin-top: 10px;
    padding: 10px 14px;
    border-radius: 8px;
    background: var(--kl-surface-low);

    .diff-label {
      margin-bottom: 4px;
      font-size: 13px;
      font-weight: 600;
      color: #6f625b;
    }

    .arrow {
      margin: 0 8px;
      color: var(--kl-primary-container);
    }

    .after {
      padding: 1px 8px;
      border-radius: 4px;
      background: #f6e3df;
      color: var(--kl-primary);
    }
  }

  .note {
    margin-top: 10px;
    font-size: 13px;
  }

  .ops {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 16px;
  }
}
</style>
