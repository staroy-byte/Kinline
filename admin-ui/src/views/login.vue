<template>
  <div class="kl-login">
    <i class="corner tl"></i><i class="corner tr"></i><i class="corner bl"></i><i class="corner br"></i>

    <div class="kl-login-card">
      <!-- 左侧品牌区 -->
      <section class="brand">
        <div class="brand-head">
          <span class="seal">脉</span>
          <div>
            <div class="brand-name kl-serif">承脉 KinLine</div>
            <div class="brand-sub">私有家谱数据与运维平台</div>
          </div>
        </div>
        <span class="watermark kl-serif">脉</span>

        <h2 class="slogan kl-serif">承续家族脉络<br />守护世系档案</h2>
        <p class="intro">面向单一家族私有化部署的管理后台，支持整谱人物世系维护、认领修改核验与农历生辰定时提醒运维。</p>
        <ul class="points">
          <li><span class="dot"><el-icon><Share /></el-icon></span>五代世系结构化建档与关系校验</li>
          <li><span class="dot"><el-icon><Lock /></el-icon></span>私有服务器独立存储，非族人不可见</li>
          <li><span class="dot"><el-icon><Bell /></el-icon></span>农历生日自动换算与订阅推送</li>
        </ul>

        <div class="brand-foot">
          <span class="kl-serif">宗枝千派同源水</span>
          <span>单谱私有部署版</span>
        </div>
      </section>

      <!-- 右侧登录表单 -->
      <section class="form-side">
        <h1 class="title kl-serif">{{ title }}</h1>
        <p class="subtitle">请使用系统管理员或运维账号登录后台</p>

        <el-form ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top" size="large" @submit.prevent>
          <el-form-item label="管理员账号" prop="username">
            <el-input v-model="loginForm.username" auto-complete="username" placeholder="请输入账号" :prefix-icon="User" />
          </el-form-item>
          <el-form-item label="登录密码" prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              show-password
              auto-complete="current-password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <el-form-item v-if="captchaEnabled" label="验证码" prop="code">
            <div class="code-row">
              <el-input v-model="loginForm.code" auto-complete="off" placeholder="计算结果" :prefix-icon="Key" @keyup.enter="handleLogin" />
              <img :src="codeUrl" class="code-img" title="点击刷新" @click="getCode" />
            </div>
          </el-form-item>

          <div class="row-between">
            <el-checkbox v-model="loginForm.rememberMe">记住密码</el-checkbox>
            <span class="hint">首次部署后请及时修改默认密码</span>
          </div>

          <el-button :loading="loading" type="primary" class="submit" @click.prevent="handleLogin">
            {{ loading ? '登 录 中...' : '登　录' }}
          </el-button>
        </el-form>
      </section>
    </div>

    <div class="kl-login-footer">承脉 KinLine · 私有家谱管理系统</div>
  </div>
</template>

<script setup lang="ts">
import { User, Lock, Key, Share, Bell } from '@element-plus/icons-vue';
import { getCodeImg } from '@/api/login';
import { useUserStore } from '@/store/modules/user';
import { LoginData } from '@/api/types';
import { to } from 'await-to-js';

const title = import.meta.env.VITE_APP_TITLE;
const userStore = useUserStore();
const router = useRouter();

// 承脉关闭了多租户，固定使用默认租户
const loginForm = ref<LoginData>({
  tenantId: '000000',
  username: '',
  password: '',
  rememberMe: false,
  code: '',
  uuid: ''
} as LoginData);

const loginRules: ElFormRules = {
  username: [{ required: true, trigger: 'blur', message: '请输入账号' }],
  password: [{ required: true, trigger: 'blur', message: '请输入密码' }],
  code: [{ required: true, trigger: 'change', message: '请输入验证码' }]
};

const codeUrl = ref('');
const loading = ref(false);
const captchaEnabled = ref(true);
const redirect = ref('/');
const loginRef = ref<ElFormInstance>();

watch(
  () => router.currentRoute.value,
  (newRoute: any) => {
    redirect.value = newRoute.query && newRoute.query.redirect && decodeURIComponent(newRoute.query.redirect);
  },
  { immediate: true }
);

const handleLogin = () => {
  loginRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    loading.value = true;
    if (loginForm.value.rememberMe) {
      localStorage.setItem('username', String(loginForm.value.username));
      localStorage.setItem('password', String(loginForm.value.password));
      localStorage.setItem('rememberMe', 'true');
    } else {
      localStorage.removeItem('username');
      localStorage.removeItem('password');
      localStorage.removeItem('rememberMe');
    }
    const [err] = await to(userStore.login(loginForm.value));
    loading.value = false;
    if (!err) {
      await router.push(redirect.value || '/');
    } else if (captchaEnabled.value) {
      await getCode();
    }
  });
};

const getCode = async () => {
  const { data } = await getCodeImg();
  captchaEnabled.value = data.captchaEnabled === undefined ? true : data.captchaEnabled;
  if (captchaEnabled.value) {
    loginForm.value.code = '';
    codeUrl.value = 'data:image/gif;base64,' + data.img;
    loginForm.value.uuid = data.uuid;
  }
};

const getLoginData = () => {
  const username = localStorage.getItem('username');
  const password = localStorage.getItem('password');
  const rememberMe = localStorage.getItem('rememberMe');
  loginForm.value.username = username ?? '';
  loginForm.value.password = password ?? '';
  loginForm.value.rememberMe = rememberMe === 'true';
};

onMounted(() => {
  getCode();
  getLoginData();
});
</script>

<style lang="scss" scoped>
.kl-login {
  position: relative;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(ellipse at 50% 110%, #e9dfcc 0%, transparent 60%),
    linear-gradient(180deg, #fbf6ec 0%, #f5eedf 100%);
  overflow: hidden;
}

.corner {
  position: absolute;
  width: 90px;
  height: 90px;
  border-color: #e3d6bf;
  border-style: solid;
  border-width: 0;

  &.tl { top: 40px; left: 46px; border-top-width: 2px; border-left-width: 2px; }
  &.tr { top: 40px; right: 46px; border-top-width: 2px; border-right-width: 2px; }
  &.bl { bottom: 40px; left: 46px; border-bottom-width: 2px; border-left-width: 2px; }
  &.br { bottom: 40px; right: 46px; border-bottom-width: 2px; border-right-width: 2px; }
}

.kl-login-card {
  display: flex;
  width: 1080px;
  max-width: calc(100vw - 48px);
  min-height: 620px;
  border-radius: 18px;
  overflow: hidden;
  background: #fffcf7;
  border: 1px solid #efe4d2;
  box-shadow: 0 24px 60px rgba(90, 60, 30, 0.12);
}

.brand {
  position: relative;
  flex: 0 0 42%;
  display: flex;
  flex-direction: column;
  padding: 48px 46px 36px;
  color: #f3e8dc;
  background: linear-gradient(160deg, #2a1d1a 0%, #3d1d18 55%, #6a3424 100%);
  overflow: hidden;

  .brand-head {
    display: flex;
    align-items: center;
    gap: 14px;
  }

  .seal {
    width: 46px;
    height: 46px;
    line-height: 46px;
    text-align: center;
    border-radius: 8px;
    background: #a23b2c;
    color: #fff;
    font-size: 24px;
    font-family: 'Noto Serif SC', 'Songti SC', serif;
    box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.3);
  }

  .brand-name {
    font-size: 22px;
    color: #fff;
  }

  .brand-sub {
    margin-top: 2px;
    font-size: 13px;
    letter-spacing: 2px;
    color: #d6ad72;
  }

  .watermark {
    position: absolute;
    top: 30px;
    right: 30px;
    font-size: 150px;
    line-height: 1;
    color: rgba(255, 255, 255, 0.05);
    pointer-events: none;
  }

  .slogan {
    margin: 56px 0 18px;
    font-size: 34px;
    line-height: 1.5;
    font-weight: 600;
    color: #fff;
  }

  .intro {
    margin: 0;
    font-size: 14px;
    line-height: 1.9;
    color: #d8c8ba;
  }

  .points {
    margin: 30px 0 0;
    padding: 0;
    list-style: none;

    li {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-bottom: 16px;
      font-size: 14px;
      color: #efe3d6;
    }

    .dot {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 24px;
      height: 24px;
      border-radius: 50%;
      background: rgba(214, 173, 114, 0.18);
      color: #e2b878;
      font-size: 13px;
    }
  }

  .brand-foot {
    display: flex;
    justify-content: space-between;
    margin-top: auto;
    padding-top: 20px;
    border-top: 1px solid rgba(255, 255, 255, 0.1);
    font-size: 13px;
    color: #c9a067;
  }
}

.form-side {
  flex: 1;
  padding: 64px 64px 48px;

  .title {
    margin: 0;
    font-size: 32px;
    font-weight: 600;
    color: #2b2b2b;
  }

  .subtitle {
    margin: 8px 0 30px;
    font-size: 14px;
    color: #7a6a62;
  }

  :deep(.el-form-item__label) {
    font-weight: 600;
    color: #3a302c;
  }

  :deep(.el-input__wrapper) {
    background: #f7f3ea;
    box-shadow: 0 0 0 1px #e6dccb inset;
  }

  .code-row {
    display: flex;
    gap: 14px;
    width: 100%;

    .el-input {
      flex: 1;
    }
  }

  .code-img {
    width: 130px;
    height: 40px;
    border-radius: 8px;
    border: 1px solid #e6dccb;
    background: #f7f3ea;
    cursor: pointer;
    object-fit: cover;
  }

  .row-between {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin: 4px 0 24px;

    .hint {
      font-size: 13px;
      color: #8f7d72;
    }
  }

  .submit {
    width: 100%;
    height: 48px;
    font-size: 17px;
    letter-spacing: 4px;
    border-radius: 8px;
    box-shadow: 0 8px 18px rgba(130, 36, 23, 0.25);
  }
}

.kl-login-footer {
  margin-top: 28px;
  font-size: 14px;
  letter-spacing: 1px;
  color: #8a6c47;
}
</style>
