/**
 * 族谱树排布：本宗人物与其配偶排成一组，子女排在下一世，父母居中于子女之上。
 * 女儿入一代：女儿的丈夫与她同组，但她的子女不在谱中（只在详情页以文字记录）。
 */
import type { TreeNode } from "@/api/app";

export const CARD_W = 210; // rpx
export const CARD_H = 112;
export const SPOUSE_GAP = 24;
export const SIBLING_GAP = 36;
export const ROW_H = 210;
export const LABEL_W = 110; // 左侧「第几世」列
export const PAD = 30;

export interface PlacedNode {
  node: TreeNode;
  x: number;
  y: number;
}

export interface Line {
  x: number;
  y: number;
  w: number;
  h: number;
}

export interface Layout {
  placed: PlacedNode[];
  lines: Line[];
  width: number;
  height: number;
  minGen: number;
  maxGen: number;
}

interface Unit {
  person: TreeNode;
  spouses: TreeNode[];
  children: Unit[];
  width: number; // 子树总宽
  unitWidth: number; // 本人 + 配偶
}

const byOrder = (a: TreeNode, b: TreeNode) =>
  (a.siblingOrder ?? 99) - (b.siblingOrder ?? 99) || String(a.id).localeCompare(String(b.id));

export function layoutTree(nodes: TreeNode[], founderId?: string | number): Layout {
  const byId = new Map(nodes.map((n) => [String(n.id), n]));
  const clan = nodes.filter((n) => n.memberType === "clan");
  const kids = new Map<string, TreeNode[]>();
  for (const n of clan) {
    const p = n.fatherId ?? n.motherId;
    if (p == null || !byId.has(String(p))) continue;
    const parent = byId.get(String(p))!;
    // 母亲是嫁入配偶时，挂到她丈夫（本宗）名下
    const anchor = parent.memberType === "clan" ? parent : (parent.spouseIds.map((s) => byId.get(String(s))).find((s) => s?.memberType === "clan") ?? parent);
    const key = String(anchor.id);
    if (!kids.has(key)) kids.set(key, []);
    kids.get(key)!.push(n);
  }

  const build = (person: TreeNode, seen: Set<string>): Unit => {
    seen.add(String(person.id));
    const spouses = person.spouseIds.map((s) => byId.get(String(s))).filter((s): s is TreeNode => !!s && s.memberType !== "clan");
    spouses.forEach((s) => seen.add(String(s.id)));
    // 女儿的子女不入谱
    const isDaughter = person.gender === "F";
    const children = isDaughter ? [] : (kids.get(String(person.id)) ?? []).filter((c) => !seen.has(String(c.id))).sort(byOrder).map((c) => build(c, seen));
    const unitWidth = CARD_W * (1 + spouses.length) + SPOUSE_GAP * spouses.length;
    const childWidth = children.reduce((sum, c) => sum + c.width, 0) + SIBLING_GAP * Math.max(0, children.length - 1);
    return { person, spouses, children, unitWidth, width: Math.max(unitWidth, childWidth) };
  };

  const seen = new Set<string>();
  const roots: Unit[] = [];
  const founder = founderId != null ? byId.get(String(founderId)) : undefined;
  if (founder) roots.push(build(founder, seen));
  // 与始祖不相连的本宗人物（资料还没补齐的支系）也单独成树
  clan
    .filter((n) => !seen.has(String(n.id)) && (n.fatherId == null || !byId.has(String(n.fatherId))) && (n.motherId == null || !byId.has(String(n.motherId))))
    .sort((a, b) => a.generation - b.generation || byOrder(a, b))
    .forEach((n) => !seen.has(String(n.id)) && roots.push(build(n, seen)));

  const gens = nodes.map((n) => n.generation).filter((g) => g != null);
  const minGen = gens.length ? Math.min(...gens) : 1;
  const maxGen = gens.length ? Math.max(...gens) : 1;
  const rowY = (g: number) => PAD + (g - minGen) * ROW_H;

  const placed: PlacedNode[] = [];
  const lines: Line[] = [];
  const LINE = 3;

  const place = (u: Unit, left: number) => {
    const y = rowY(u.person.generation);
    const unitLeft = left + (u.width - u.unitWidth) / 2;
    placed.push({ node: u.person, x: unitLeft, y });
    u.spouses.forEach((s, i) => {
      const sx = unitLeft + (CARD_W + SPOUSE_GAP) * (i + 1);
      placed.push({ node: s, x: sx, y });
      // 夫妻之间的短横线
      lines.push({ x: sx - SPOUSE_GAP, y: y + CARD_H / 2, w: SPOUSE_GAP, h: LINE });
    });
    if (!u.children.length) return;
    const parentX = unitLeft + CARD_W / 2;
    const busY = y + CARD_H + (ROW_H - CARD_H) / 2;
    lines.push({ x: parentX, y: y + CARD_H, w: LINE, h: busY - y - CARD_H });
    let cl = left + (u.width - (u.children.reduce((s, c) => s + c.width, 0) + SIBLING_GAP * (u.children.length - 1))) / 2;
    const centers: number[] = [];
    for (const c of u.children) {
      place(c, cl);
      const childX = cl + (c.width - c.unitWidth) / 2 + CARD_W / 2;
      centers.push(childX);
      lines.push({ x: childX, y: busY, w: LINE, h: rowY(c.person.generation) - busY });
      cl += c.width + SIBLING_GAP;
    }
    const minX = Math.min(parentX, ...centers);
    const maxX = Math.max(parentX, ...centers);
    lines.push({ x: minX, y: busY, w: maxX - minX + LINE, h: LINE });
  };

  let left = LABEL_W + PAD;
  for (const r of roots) {
    place(r, left);
    left += r.width + SIBLING_GAP * 2;
  }

  return {
    placed,
    lines,
    width: left + PAD,
    height: rowY(maxGen) + CARD_H + PAD,
    minGen,
    maxGen,
  };
}
