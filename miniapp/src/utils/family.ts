import { fetchTree, sameId, type Id, type Tree, type TreeNode } from "@/api/app";

/**
 * 整谱数据在一次会话里缓存起来，族谱树、人物详情、称谓计算共用。
 */
let cache: { tree: Tree; byId: Map<string, TreeNode>; at: number } | null = null;
const TTL = 5 * 60 * 1000;

export async function loadFamily(force = false) {
  if (!force && cache && Date.now() - cache.at < TTL) return cache;
  const tree = await fetchTree();
  const byId = new Map<string, TreeNode>();
  tree.nodes.forEach((n) => byId.set(String(n.id), n));
  cache = { tree, byId, at: Date.now() };
  return cache;
}

export function clearFamilyCache() {
  cache = null;
}

export const isMe = (tree: Tree, id: Id) => sameId(tree.meId, id);

const CN = ["零", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十"];
export function cnNum(n?: number | null) {
  if (n == null) return "";
  if (n <= 10) return CN[n];
  if (n < 20) return "十" + CN[n - 10];
  if (n < 100) return CN[Math.floor(n / 10)] + "十" + (n % 10 ? CN[n % 10] : "");
  return String(n);
}

export const genLabel = (g?: number | null) => (g ? `第${cnNum(g)}世` : "");
