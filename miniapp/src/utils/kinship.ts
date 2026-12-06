/**
 * 称谓计算：在族谱关系图上找两人之间的最短路径，再按规则表转成中文称呼。
 *
 * 路径由这些「步」组成：f 父、m 母、h 夫、w 妻、s 子、d 女，
 * 以及把「父母的另一个孩子」合并成的兄弟姐妹：ob 兄、lb 弟、os 姐、ls 妹（长幼不明时为 b 兄弟 / z 姐妹）。
 * 长幼优先按同父排行判断，其次按出生年；都不知道时用不分长幼的称呼。
 * 规则表覆盖五代以内的常见称谓；表里没有的关系，退回到「父亲的弟弟的儿子」这样的路径描述。
 */
import type { Id, TreeNode } from "@/api/app";

export type Step = "f" | "m" | "h" | "w" | "s" | "d" | "ob" | "lb" | "os" | "ls" | "b" | "z";

export interface KinshipResult {
  /** 我应如何称呼对方 */
  term: string;
  /** 是否为规则表中的标准称谓（否则是路径描述） */
  exact: boolean;
  /** 路径上的人（含两端） */
  pathIds: string[];
  steps: Step[];
  /** 路径上每个人相对于起点的称呼（第一个是「我」） */
  pathLabels: string[];
}

const STEP_WORD: Record<Step, string> = {
  f: "父亲", m: "母亲", h: "丈夫", w: "妻子", s: "儿子", d: "女儿",
  ob: "哥哥", lb: "弟弟", os: "姐姐", ls: "妹妹", b: "兄弟", z: "姐妹",
};

/** 规则表：{长|幼} 按对方与参照人（见 AGE_REF）的长幼替换 */
const TERMS: Record<string, string> = {
  f: "父亲", m: "母亲", h: "丈夫", w: "妻子", s: "儿子", d: "女儿",
  ob: "哥哥", lb: "弟弟", os: "姐姐", ls: "妹妹", b: "兄弟", z: "姐妹",
  "f,w": "继母", "m,h": "继父",
  "f,f": "祖父", "f,m": "祖母", "m,f": "外祖父", "m,m": "外祖母",
  "f,f,f": "曾祖父", "f,f,m": "曾祖母", "f,f,f,f": "高祖父", "f,f,f,m": "高祖母", "f,f,f,f,f": "天祖父",
  "s,s": "孙子", "s,d": "孙女", "d,s": "外孙", "d,d": "外孙女",
  "s,s,s": "曾孙", "s,s,d": "曾孙女", "s,s,s,s": "玄孙", "s,s,s,d": "玄孙女",
  "s,w": "儿媳", "d,h": "女婿", "s,s,w": "孙媳", "s,d,h": "孙女婿",
  "ob,w": "嫂子", "lb,w": "弟媳", "b,w": "兄弟媳", "os,h": "姐夫", "ls,h": "妹夫", "z,h": "姐妹夫",
  "b,s": "侄子", "b,d": "侄女", "z,s": "外甥", "z,d": "外甥女",
  "b,s,s": "侄孙", "b,s,d": "侄孙女", "b,s,w": "侄媳", "b,d,h": "侄女婿",
  "b,s,s,s": "曾侄孙", "b,s,s,d": "曾侄孙女", "z,s,s": "外甥孙", "z,s,d": "外甥孙女",
  "f,b,s,s,s": "堂侄孙", "f,b,s,s,d": "堂侄孙女",
  "f,ob": "伯父", "f,lb": "叔父", "f,b": "伯叔", "f,z": "姑母",
  "f,ob,w": "伯母", "f,lb,w": "婶母", "f,b,w": "伯叔母", "f,z,h": "姑父",
  "m,b": "舅父", "m,z": "姨母", "m,b,w": "舅母", "m,z,h": "姨父",
  "f,b,s": "堂{兄|弟}", "f,b,d": "堂{姐|妹}", "f,b,s,w": "堂{嫂|弟媳}", "f,b,d,h": "堂{姐夫|妹夫}",
  "f,b,s,s": "堂侄", "f,b,s,d": "堂侄女",
  "f,z,s": "表{兄|弟}", "f,z,d": "表{姐|妹}", "m,b,s": "表{兄|弟}", "m,b,d": "表{姐|妹}",
  "m,z,s": "表{兄|弟}", "m,z,d": "表{姐|妹}",
  "f,f,ob": "伯祖父", "f,f,lb": "叔祖父", "f,f,b": "伯叔祖父", "f,f,z": "姑祖母",
  "f,f,ob,w": "伯祖母", "f,f,lb,w": "叔祖母", "f,f,b,w": "伯叔祖母", "f,f,z,h": "姑祖父",
  "f,f,f,ob": "曾伯祖父", "f,f,f,lb": "曾叔祖父", "f,f,f,b": "曾伯叔祖父", "f,f,f,z": "曾祖姑母",
  "f,f,b,s": "堂{伯父|叔父}", "f,f,b,d": "堂姑", "f,f,b,s,w": "堂{伯母|婶母}", "f,f,b,d,h": "堂姑父",
  "f,f,b,s,s": "从堂{兄|弟}", "f,f,b,s,d": "从堂{姐|妹}",
  "f,f,z,s": "表{伯父|叔父}", "f,f,z,d": "表姑",
  "f,f,f,b,s": "堂伯叔祖父", "f,f,f,b,s,s": "族{伯父|叔父}",
  "h,f": "公公", "h,m": "婆婆", "w,f": "岳父", "w,m": "岳母",
  "h,ob": "大伯子", "h,lb": "小叔子", "h,b": "夫兄弟", "h,os": "大姑子", "h,ls": "小姑子", "h,z": "夫姐妹",
  "w,b": "内兄弟", "w,z": "妻姐妹",
};

/**
 * {长|幼} 模板的长幼参照：堂兄弟和我比；堂伯叔和父亲比（路径下标 1）。
 * 默认和起点（下标 0）比。
 */
const AGE_REF: Record<string, number> = {
  "f,f,b,s": 1, "f,f,b,s,w": 1, "f,f,z,s": 1, "f,f,f,b,s,s": 1,
};

type NodeMap = Map<string, TreeNode>;

function childrenIndex(nodes: TreeNode[]) {
  const idx = new Map<string, TreeNode[]>();
  for (const n of nodes) {
    for (const p of [n.fatherId, n.motherId]) {
      if (p == null) continue;
      const k = String(p);
      if (!idx.has(k)) idx.set(k, []);
      idx.get(k)!.push(n);
    }
  }
  return idx;
}

/** a 是否比 b 年长；不知道时返回 null */
function isOlder(a: TreeNode, b: TreeNode): boolean | null {
  const sameFather = a.fatherId != null && b.fatherId != null && String(a.fatherId) === String(b.fatherId);
  if (sameFather && a.siblingOrder != null && b.siblingOrder != null && a.siblingOrder !== b.siblingOrder) {
    return a.siblingOrder < b.siblingOrder;
  }
  if (a.birthYear != null && b.birthYear != null && a.birthYear !== b.birthYear) {
    return a.birthYear < b.birthYear;
  }
  return null;
}

/** 广度优先找最短路径，返回途经的人 */
function shortestPath(byId: NodeMap, kids: Map<string, TreeNode[]>, from: string, to: string): string[] | null {
  if (from === to) return [from];
  const prev = new Map<string, string>([[from, ""]]);
  const queue = [from];
  while (queue.length) {
    const cur = queue.shift()!;
    const n = byId.get(cur);
    if (!n) continue;
    const next: string[] = [];
    if (n.fatherId != null) next.push(String(n.fatherId));
    if (n.motherId != null) next.push(String(n.motherId));
    n.spouseIds.forEach((s) => next.push(String(s)));
    (kids.get(cur) ?? []).forEach((c) => next.push(String(c.id)));
    for (const nb of next) {
      if (prev.has(nb) || !byId.has(nb)) continue;
      prev.set(nb, cur);
      if (nb === to) {
        const path = [to];
        let p = cur;
        while (p) {
          path.unshift(p);
          p = prev.get(p)!;
        }
        return path;
      }
      queue.push(nb);
    }
  }
  return null;
}

/** 把路径上相邻两人的关系转成步，并把「父母 → 另一个孩子」合并为兄弟姐妹 */
function toSteps(byId: NodeMap, path: string[]): { steps: Step[]; nodes: TreeNode[] } {
  const raw: { step: Step; node: TreeNode }[] = [];
  for (let i = 1; i < path.length; i++) {
    const a = byId.get(path[i - 1])!;
    const b = byId.get(path[i])!;
    let step: Step;
    if (String(a.fatherId) === path[i] || String(a.motherId) === path[i]) {
      step = b.gender === "M" ? "f" : "m";
    } else if (String(b.fatherId) === path[i - 1] || String(b.motherId) === path[i - 1]) {
      step = b.gender === "M" ? "s" : "d";
    } else {
      step = b.gender === "M" ? "h" : "w";
    }
    raw.push({ step, node: b });
  }
  const steps: Step[] = [];
  const nodes: TreeNode[] = [byId.get(path[0])!];
  for (let i = 0; i < raw.length; i++) {
    const cur = raw[i];
    const nxt = raw[i + 1];
    if ((cur.step === "f" || cur.step === "m") && nxt && (nxt.step === "s" || nxt.step === "d")) {
      const self = nodes[nodes.length - 1];
      const sib = nxt.node;
      const older = isOlder(sib, self);
      const male = sib.gender === "M";
      steps.push(older == null ? (male ? "b" : "z") : male ? (older ? "ob" : "lb") : older ? "os" : "ls");
      nodes.push(sib);
      i++;
      continue;
    }
    steps.push(cur.step);
    nodes.push(cur.node);
  }
  return { steps, nodes };
}

const generalize = (s: Step): Step => (s === "ob" || s === "lb" ? "b" : s === "os" || s === "ls" ? "z" : s);

function lookup(steps: Step[], nodes: TreeNode[]): string | null {
  const exactKey = steps.join(",");
  const genKey = steps.map(generalize).join(",");
  const key = TERMS[exactKey] ? exactKey : TERMS[genKey] ? genKey : null;
  if (!key) return null;
  const tpl = TERMS[key];
  const m = tpl.match(/\{(.+?)\|(.+?)\}/);
  if (!m) return tpl;
  const target = nodes[nodes.length - 1];
  const ref = nodes[AGE_REF[key] ?? 0];
  const older = isOlder(target, ref);
  if (older == null) {
    // 长幼不明时用合称：兄|弟 → 兄弟，伯父|叔父 → 伯叔父，嫂|弟媳 → 嫂/弟媳
    const [a, b] = [m[1], m[2]];
    const merged =
      a.length === 1 && b.length === 1 ? a + b : a.slice(1) === b.slice(1) ? a[0] + b[0] + a.slice(1) : `${a}/${b}`;
    return tpl.replace(m[0], merged);
  }
  return tpl.replace(m[0], older ? m[1] : m[2]);
}

function describe(steps: Step[], nodes: TreeNode[]): { term: string; exact: boolean } {
  const direct = lookup(steps, nodes);
  if (direct) return { term: direct, exact: true };
  // 嫁入的配偶随丈夫称呼
  if (steps[0] === "h" && steps.length > 1) {
    const viaHusband = lookup(steps.slice(1), nodes.slice(1));
    if (viaHusband) return { term: viaHusband, exact: true };
  }
  // 某位亲属的配偶
  const last = steps[steps.length - 1];
  if ((last === "h" || last === "w") && steps.length > 1) {
    const prefix = lookup(steps.slice(0, -1), nodes.slice(0, -1));
    if (prefix) return { term: `${prefix}的${last === "h" ? "丈夫" : "妻子"}`, exact: false };
  }
  return { term: steps.map((s) => STEP_WORD[s]).join("的"), exact: false };
}

export function kinship(nodes: TreeNode[], fromId: Id, toId: Id): KinshipResult | null {
  const byId: NodeMap = new Map(nodes.map((n) => [String(n.id), n]));
  const from = String(fromId);
  const to = String(toId);
  if (!byId.has(from) || !byId.has(to)) return null;
  if (from === to) return { term: "本人", exact: true, pathIds: [from], steps: [], pathLabels: ["我"] };
  const path = shortestPath(byId, childrenIndex(nodes), from, to);
  if (!path) return null;
  const { steps, nodes: pathNodes } = toSteps(byId, path);
  const { term, exact } = describe(steps, pathNodes);
  const pathLabels = pathNodes.map((_, i) => (i === 0 ? "我" : describe(steps.slice(0, i), pathNodes.slice(0, i + 1)).term));
  return { term, exact, pathIds: pathNodes.map((n) => String(n.id)), steps, pathLabels };
}

/** 辈分差：对方比我高几辈（正数为长辈） */
export function generationGap(a: TreeNode, b: TreeNode) {
  return a.generation - b.generation;
}

export function gapText(meGen: number, otherGen: number) {
  const d = meGen - otherGen;
  if (d === 0) return "平辈";
  const cn = ["", "一", "两", "三", "四", "五", "六"];
  return d > 0 ? `长你${cn[d] ?? d}辈` : `晚你${cn[-d] ?? -d}辈`;
}
