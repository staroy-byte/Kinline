/**
 * 统一请求封装。后端地址通过 VITE_API_BASE 配置（见 .env.example）。
 */
const BASE_URL = import.meta.env.VITE_API_BASE as string;

export interface ApiResult<T> {
  code: number;
  msg: string;
  data: T;
}

export function request<T>(options: UniApp.RequestOptions): Promise<T> {
  const token = uni.getStorageSync("kl_token");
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
        } else {
          reject(body);
        }
      },
      fail: reject,
    });
  });
}
