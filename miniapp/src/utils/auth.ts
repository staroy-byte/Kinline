import { TOKEN_KEY } from "@/api/request";
import { wxLogin } from "@/api/app";

let readyResolve: () => void;
/** App 启动时的登录尝试完成后 resolve；页面先 await 它再请求数据 */
export const appReady = new Promise<void>((resolve) => (readyResolve = resolve));

export const hasToken = () => !!uni.getStorageSync(TOKEN_KEY);

export function saveToken(token: string) {
  uni.setStorageSync(TOKEN_KEY, token);
}

export function clearToken() {
  uni.removeStorageSync(TOKEN_KEY);
}

/**
 * 启动时登录：已有 token 直接用；在微信里用 wx.login 静默登录；
 * H5 预览或服务器没配置微信参数时，进入开发登录页选人。
 */
export async function bootstrapLogin() {
  try {
    if (hasToken()) return;
    // #ifdef MP-WEIXIN
    try {
      const { code } = await uni.login({ provider: "weixin" });
      const res = await wxLogin(code);
      saveToken(res.token);
      if (res.joinStatus === "pending") {
        uni.reLaunch({ url: "/pages/join/pending" });
      } else if (res.joinStatus !== "approved") {
        // 第一次来或申请被驳回：去认领身份
        uni.reLaunch({ url: "/pages/join/index" });
      }
      return;
    } catch {
      // 服务器未配置 AppID 等情况，退回开发登录
    }
    // #endif
    uni.reLaunch({ url: "/pages/login/index" });
  } finally {
    readyResolve();
  }
}
