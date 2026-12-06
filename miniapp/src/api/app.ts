import { request } from "./request";

/** 后端的 Long 在超过 JS 安全整数时会序列化成字符串，前端一律按字符串比较 */
export type Id = string | number;
export const sameId = (a?: Id | null, b?: Id | null) => a != null && b != null && String(a) === String(b);

export type MemberType = "clan" | "spouse" | "son_in_law";

export interface GenealogyBrief {
  genealogyId: Id;
  name: string;
  hallName?: string;
  ancestralHome?: string;
  totalPersons: number;
  generationCount: number;
  aliveCount: number;
}

export interface PersonVO {
  personId: Id;
  name: string;
  gender: "M" | "F";
  generation: number;
  siblingOrder?: number;
  memberType: MemberType;
  birthSolar?: string;
  birthLunarYear?: number;
  birthLunarMonth?: number;
  birthLunarDay?: number;
  birthLunarLeap?: boolean;
  birthText?: string;
  alive: boolean;
  deathSolar?: string;
  deathText?: string;
  maidenFatherName?: string;
  maidenNativePlace?: string;
  childrenNote?: string;
  residence?: string;
  biography?: string;
  birthdayHidden?: boolean;
  sourceNote?: string;
  pendingVerify?: boolean;
  rankLabel: string;
  lifeText: string;
  relationText: string;
  boundNickname?: string;
  owner?: boolean;
}

export interface LoginResult {
  token: string;
  memberId: Id;
  joinStatus?: string;
}

export interface DevPerson {
  personId: Id;
  name: string;
  generation: number;
  rankLabel: string;
  alive: boolean;
}

export interface Me {
  memberId: Id;
  joinStatus?: string;
  role?: string;
  owner: boolean;
  genealogy: GenealogyBrief;
  person?: PersonVO;
  pendingAudit: number;
}

export interface UpcomingBirthday {
  personId: Id;
  name: string;
  generation: number;
  lunarText: string;
  solarDate: string;
  daysLeft: number;
  age?: number;
  milestone?: string;
}

export interface NoticeBrief {
  postId: Id;
  title: string;
  excerpt: string;
  authorName: string;
  likeCount: number;
  commentCount: number;
  createTime?: string;
}

export interface Home {
  genealogy: GenealogyBrief;
  birthdays: UpcomingBirthday[];
  notices: NoticeBrief[];
}

export interface TreeNode {
  id: Id;
  name: string;
  gender: "M" | "F";
  generation: number;
  siblingOrder?: number;
  memberType: MemberType;
  alive: boolean;
  rankLabel: string;
  fatherId?: Id;
  motherId?: Id;
  spouseIds: Id[];
  pendingVerify: boolean;
  /** 农历出生年；隐藏生日的人为空 */
  birthYear?: number;
}

export interface Tree {
  genealogy: GenealogyBrief;
  founderId?: Id;
  meId?: Id;
  nodes: TreeNode[];
}

export interface Relative {
  id: Id;
  name: string;
  rankLabel: string;
  alive: boolean;
  lifeText?: string;
}

export interface PersonDetail {
  person: PersonVO;
  isMe: boolean;
  canEdit: boolean;
  birthdayVisible: boolean;
  birthGanZhi?: string;
  deathGanZhi?: string;
  ageAtDeath?: number;
  parents: Relative[];
  spouses: Relative[];
  children: Relative[];
  blessings?: { flowers: number; lamps: number; messages: number };
}

export const wxLogin = (code: string) => request<LoginResult>({ url: "/kinline/app/auth/wx-login", method: "POST", data: { code } });
export const fetchDevPersons = () => request<DevPerson[]>({ url: "/kinline/app/auth/dev-persons", silent: true });
export const devLogin = (personId: Id, owner: boolean) =>
  request<LoginResult>({ url: "/kinline/app/auth/dev-login", method: "POST", data: { personId, owner } });
export const logout = () => request<void>({ url: "/kinline/app/auth/logout", method: "POST", silent: true });

export const fetchMe = () => request<Me>({ url: "/kinline/app/me" });
export const setBirthdayHidden = (hidden: boolean) =>
  request<void>({ url: `/kinline/app/me/birthday-hidden?hidden=${hidden}`, method: "PUT" });
export const fetchHome = () => request<Home>({ url: "/kinline/app/home" });
export const fetchTree = () => request<Tree>({ url: "/kinline/app/tree" });
export const fetchPerson = (id: Id) => request<PersonDetail>({ url: `/kinline/app/person/${id}` });
