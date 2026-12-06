/** 「2026-12-06 14:30」→「3 小时前 / 昨天 / 3 天前 / 2026-11-02」 */
export function relTime(s?: string | null) {
  if (!s) return "";
  const t = new Date(s.replace(/-/g, "/")).getTime();
  if (Number.isNaN(t)) return s;
  const diff = Date.now() - t;
  const min = 60 * 1000;
  const hour = 60 * min;
  const day = 24 * hour;
  if (diff < min) return "刚刚";
  if (diff < hour) return `${Math.floor(diff / min)} 分钟前`;
  if (diff < day) return `${Math.floor(diff / hour)} 小时前`;
  if (diff < 2 * day) return "昨天";
  if (diff < 7 * day) return `${Math.floor(diff / day)} 天前`;
  return s.slice(0, 10);
}
