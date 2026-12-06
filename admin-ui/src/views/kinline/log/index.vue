<template>
  <div class="kl-page">
    <div class="toolbar">
      <el-radio-group v-model="query.action" @change="handleQuery">
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button value="update">修改资料</el-radio-button>
        <el-radio-button value="insert">新增人物</el-radio-button>
        <el-radio-button value="delete">删除人物</el-radio-button>
        <el-radio-button value="approve">通过加入</el-radio-button>
        <el-radio-button value="rollback">回滚</el-radio-button>
      </el-radio-group>
      <span class="muted">记录小程序审核通过的修改、谱主直接修改，以及后台的增删改。「修改资料」可改回原值，「新增人物」可撤销（有子女或已被认领时不行）。</span>
    </div>

    <el-table v-loading="loading" :data="rows">
      <el-table-column label="时间" prop="time" width="150" />
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <span class="kl-tag" :class="tagClass(row.action)">{{ row.actionText }}</span>
        </template>
      </el-table-column>
      <el-table-column label="对象" width="120">
        <template #default="{ row }"><span class="kl-serif">{{ row.targetName }}</span></template>
      </el-table-column>
      <el-table-column label="内容" min-width="320">
        <template #default="{ row }">
          <div v-for="(l, i) in row.lines" :key="i" class="line">
            <span class="label">{{ l.label }}</span>
            <template v-if="l.before != null"><s class="muted">{{ l.before }}</s><span class="arrow">→</span></template>
            <span>{{ l.after }}</span>
          </div>
          <span v-if="!row.lines.length" class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="操作人" prop="operator" width="120" />
      <el-table-column label="" width="100" align="right">
        <template #default="{ row }">
          <span v-if="row.rolledBack" class="muted">已回滚</span>
          <el-button v-else-if="row.canRollback" v-hasPermi="['kinline:log:rollback']" link type="primary" @click="rollback(row)">回滚</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" v-model:page="query.pageNum" v-model:limit="query.pageSize" :total="total" @pagination="getList" />
  </div>
</template>

<script setup lang="ts" name="KinlineLog">
import { listAuditLogs, rollbackLog, AuditLogItem } from '@/api/kinline/admin';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const loading = ref(false);
const rows = ref<AuditLogItem[]>([]);
const total = ref(0);
const query = reactive({ pageNum: 1, pageSize: 20, action: '' });

const tagClass = (action: string) =>
  ({ update: 'is-gold', insert: 'is-green', delete: 'is-red', rollback: 'is-red', approve: 'is-green' })[action] ?? '';

const getList = async () => {
  loading.value = true;
  try {
    const res: any = await listAuditLogs({ ...query, action: query.action || undefined });
    rows.value = res.rows;
    total.value = res.total;
  } finally {
    loading.value = false;
  }
};

const handleQuery = () => {
  query.pageNum = 1;
  getList();
};

const rollback = async (row: AuditLogItem) => {
  const what = row.action === 'insert' ? `撤销新增，删除「${row.targetName}」` : `把「${row.targetName}」的这次修改改回原值`;
  await proxy?.$modal.confirm(`确定${what}吗？回滚本身也会记入修订日志。`);
  await rollbackLog(row.logId);
  proxy?.$modal.msgSuccess('已回滚');
  getList();
};

onMounted(getList);
</script>

<style lang="scss" scoped>
.kl-page {
  padding: 20px;
  margin: 20px;
  background: var(--kl-surface-card);
  border: 1px solid var(--kl-border);
  border-radius: 14px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  margin-bottom: 14px;
}

.muted {
  font-size: 13px;
  color: #8f7d72;
}

.line {
  padding: 2px 0;

  .label {
    display: inline-block;
    min-width: 70px;
    margin-right: 6px;
    color: #6f625b;
  }

  .arrow {
    margin: 0 6px;
    color: var(--kl-primary-container);
  }
}
</style>
