/**
 * 统一请求封装。后端地址通过 VITE_API_BASE 配置（见 .env.example）。
 * - 401：登录失效，清掉 token 回到登录页
 * - 4030：还未通过谱主审核，跳到「等待审核」页
 */
const BASE_URL = import.meta.env.VITE_API_BASE as string;

export const TOKEN_KEY = "kl_token";
const NOT_APPROVED = 4030;

export interface ApiResult<T> {
  code: number;
  msg: string;
  data: T;
}

export class ApiError extends Error {
  constructor(public code: number, message: string) {
    super(message);
  }
}

let redirecting = false;
function redirectOnce(url: string) {
  if (redirecting) return;
  redirecting = true;
  uni.reLaunch({ url, complete: () => setTimeout(() => (redirecting = false), 500) });
}

export function request<T>(options: UniApp.RequestOptions & { silent?: boolean }): Promise<T> {
  const token = uni.getStorageSync(TOKEN_KEY);
  return new Promise((resolve, reject) => {
    uni.request({
      ...options,
      url: BASE_URL + options.url,
      header: {
        ...(options.header || {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      success: (res) => {
        const body = res.data as ApiResult<T>;
        if (res.statusCode === 200 && body.code === 200) {
          resolve(body.data);
          return;
        }
        const code = body?.code ?? res.statusCode;
        const msg = body?.msg || "网络异常，请稍后重试";
        if (code === 401) {
          uni.removeStorageSync(TOKEN_KEY);
          redirectOnce("/pages/login/index");
        } else if (code === NOT_APPROVED) {
          redirectOnce("/pages/join/pending");
        } else if (!options.silent) {
          uni.showToast({ title: msg, icon: "none" });
        }
        reject(new ApiError(code, msg));
      },
      fail: (err) => {
        if (!options.silent) uni.showToast({ title: "网络连接失败", icon: "none" });
        reject(err);
      },
    });
  });
}
