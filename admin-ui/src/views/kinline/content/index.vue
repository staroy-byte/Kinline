<template>
  <div class="kl-page">
    <el-tabs v-model="tab" @tab-change="refresh">
      <!-- 家族通知 -->
      <el-tab-pane label="家族通知" name="notice">
        <div class="toolbar">
          <el-button v-hasPermi="['kinline:content:edit']" type="primary" icon="Plus" @click="openPublish">发布通知</el-button>
          <span class="muted">后台发布的通知以「谱主」名义显示</span>
        </div>
        <el-table v-loading="loading" :data="notices">
          <el-table-column label="标题" min-width="200">
            <template #default="{ row }"><span class="kl-serif">{{ row.title }}</span></template>
          </el-table-column>
          <el-table-column label="内容" prop="content" min-width="260" show-overflow-tooltip />
          <el-table-column label="发布人" prop="authorName" width="100" />
          <el-table-column label="点赞" prop="likeCount" width="70" />
          <el-table-column label="评论" width="90">
            <template #default="{ row }">
              <el-button link type="primary" @click="openComments(row)">{{ row.commentCount }} 条</el-button>
            </template>
          </el-table-column>
          <el-table-column label="发布时间" prop="createTime" width="150" />
          <el-table-column label="操作" width="80" align="right">
            <template #default="{ row }">
              <el-button v-hasPermi="['kinline:content:remove']" link type="primary" @click="removeNotice(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="noticeTotal > 0" v-model:page="noticeQuery.pageNum" v-model:limit="noticeQuery.pageSize" :total="noticeTotal" @pagination="loadNotices" />
      </el-tab-pane>

      <!-- 追思 -->
      <el-tab-pane label="缅怀追思" name="blessing">
        <div class="toolbar">
          <el-radio-group v-model="blessingQuery.type" @change="loadBlessings">
            <el-radio-button value="">全部</el-radio-button>
            <el-radio-button value="message">寄语</el-radio-button>
            <el-radio-button value="flower">献花</el-radio-button>
            <el-radio-button value="lamp">点灯</el-radio-button>
          </el-radio-group>
        </div>
        <el-table v-loading="loading" :data="blessings">
          <el-table-column label="先人" width="110">
            <template #default="{ row }"><span class="kl-serif">{{ row.personName }}</span></template>
          </el-table-column>
          <el-table-column label="方式" width="90">
            <template #default="{ row }">
              <span class="kl-tag" :class="{ 'is-gold': row.type === 'flower', 'is-red': row.type === 'lamp' }">{{ TYPE[row.type] }}</span>
            </template>
          </el-table-column>
          <el-table-column label="寄语" prop="message" min-width="300" show-overflow-tooltip>
            <template #default="{ row }">{{ row.message || '—' }}</template>
          </el-table-column>
          <el-table-column label="族人" prop="authorName" width="110" />
          <el-table-column label="时间" prop="createTime" width="150" />
          <el-table-column label="操作" width="80" align="right">
            <template #default="{ row }">
              <el-button v-hasPermi="['kinline:content:remove']" link type="primary" @click="removeBlessing(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="blessingTotal > 0" v-model:page="blessingQuery.pageNum" v-model:limit="blessingQuery.pageSize" :total="blessingTotal" @pagination="loadBlessings" />
      </el-tab-pane>
    </el-tabs>

    <!-- 发布 -->
    <el-dialog v-model="publish.visible" title="发布家族通知" width="640px" append-to-body>
      <el-form label-width="60px">
        <el-form-item label="标题"><el-input v-model="publish.title" maxlength="60" show-word-limit placeholder="如：2027 年清明祭祖时间安排" /></el-form-item>
        <el-form-item label="正文"><el-input v-model="publish.content" type="textarea" :rows="10" maxlength="5000" show-word-limit /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="publish.visible = false">取 消</el-button>
        <el-button type="primary" :loading="publish.saving" @click="submitPublish">发 布</el-button>
      </template>
    </el-dialog>

    <!-- 评论 -->
    <el-drawer v-model="commentDrawer.visible" :title="`评论 · ${commentDrawer.title}`" size="460px" append-to-body>
      <div v-for="c in commentDrawer.list" :key="c.commentId" class="comment">
        <div class="comment-head">
          <b>{{ c.author.name }}</b><span class="muted">{{ c.createTime }}</span>
          <el-button v-hasPermi="['kinline:content:remove']" link type="primary" class="comment-del" @click="removeComment(c.commentId)">删除</el-button>
        </div>
        <div>{{ c.content }}</div>
      </div>
      <el-empty v-if="!commentDrawer.list.length" description="还没有评论" :image-size="70" />
    </el-drawer>
  </div>
</template>

<script setup lang="ts" name="KinlineContent">
import {
  deleteBlessing,
  deleteComment,
  deleteNotice,
  listBlessings,
  listComments,
  listNotices,
  publishNotice,
  AdminBlessing,
  AdminNotice,
  CommentItem
} from '@/api/kinline/admin';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const TYPE: Record<string, string> = { flower: '献花', lamp: '点灯', message: '寄语' };

const tab = ref<'notice' | 'blessing'>('notice');
const loading = ref(false);

const notices = ref<AdminNotice[]>([]);
const noticeTotal = ref(0);
const noticeQuery = reactive({ pageNum: 1, pageSize: 10 });

const blessings = ref<AdminBlessing[]>([]);
const blessingTotal = ref(0);
const blessingQuery = reactive({ pageNum: 1, pageSize: 10, type: 'message' });

const loadNotices = async () => {
  loading.value = true;
  try {
    const res: any = await listNotices(noticeQuery);
    notices.value = res.rows;
    noticeTotal.value = res.total;
  } finally {
    loading.value = false;
  }
};

const loadBlessings = async () => {
  loading.value = true;
  try {
    const res: any = await listBlessings({ ...blessingQuery, type: blessingQuery.type || undefined });
    blessings.value = res.rows;
    blessingTotal.value = res.total;
  } finally {
    loading.value = false;
  }
};

const refresh = () => (tab.value === 'notice' ? loadNotices() : loadBlessings());

const publish = reactive({ visible: false, title: '', content: '', saving: false });
const openPublish = () => Object.assign(publish, { visible: true, title: '', content: '' });
const submitPublish = async () => {
  if (!publish.title.trim() || !publish.content.trim()) {
    proxy?.$modal.msgWarning('标题和正文都不能为空');
    return;
  }
  publish.saving = true;
  try {
    await publishNotice(publish.title.trim(), publish.content.trim());
    proxy?.$modal.msgSuccess('已发布');
    publish.visible = false;
    loadNotices();
  } finally {
    publish.saving = false;
  }
};

const removeNotice = async (row: AdminNotice) => {
  await proxy?.$modal.confirm(`删除通知「${row.title}」？族人将看不到它和它的评论。`);
  await deleteNotice(row.postId);
  proxy?.$modal.msgSuccess('已删除');
  loadNotices();
};

const commentDrawer = reactive<{ visible: boolean; title: string; postId: string; list: CommentItem[] }>({ visible: false, title: '', postId: '', list: [] });
const openComments = async (row: AdminNotice) => {
  Object.assign(commentDrawer, { visible: true, title: row.title, postId: row.postId, list: [] });
  commentDrawer.list = (await listComments(row.postId)).data;
};
const removeComment = async (id: string) => {
  await proxy?.$modal.confirm('删除这条评论？');
  await deleteComment(id);
  commentDrawer.list = (await listComments(commentDrawer.postId)).data;
  loadNotices();
};

const removeBlessing = async (row: AdminBlessing) => {
  await proxy?.$modal.confirm(`删除 ${row.authorName} 的这条${TYPE[row.type]}记录？`);
  await deleteBlessing(row.blessingId);
  proxy?.$modal.msgSuccess('已删除');
  loadBlessings();
};

onMounted(loadNotices);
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
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.muted {
  font-size: 13px;
  color: #8f7d72;
}

.comment {
  padding: 12px 0;
  border-bottom: 1px solid var(--kl-border);

  .comment-head {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 4px;
  }

  .comment-del {
    margin-left: auto;
  }
}
</style>
