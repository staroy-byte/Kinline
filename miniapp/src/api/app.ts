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
  fatherId?: Id;
  motherId?: Id;
  spouseId?: Id;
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
  /** 生日提醒订阅消息模板；服务器没配置时为空 */
  birthdayTemplateId?: string;
  /** 剩余可收到的提醒次数（每授权一次加一） */
  reminderRemaining: number;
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
export const subscribeReminder = () => request<number>({ url: "/kinline/app/me/reminder-sub", method: "POST" });
export const fetchHome = () => request<Home>({ url: "/kinline/app/home" });
export const fetchTree = () => request<Tree>({ url: "/kinline/app/tree" });
export const fetchPerson = (id: Id) => request<PersonDetail>({ url: `/kinline/app/person/${id}` });

// ================= 第二阶段：通知、追思、加入、修改、审核 =================

export interface Author {
  memberId: Id;
  personId?: Id;
  name: string;
  generation?: number;
  owner: boolean;
}

export interface NoticeItem {
  postId: Id;
  title: string;
  excerpt: string;
  author: Author;
  likeCount: number;
  commentCount: number;
  liked: boolean;
  createTime: string;
}

export interface CommentItem {
  commentId: Id;
  content: string;
  author: Author;
  createTime: string;
  mine: boolean;
}

export interface NoticeDetail {
  postId: Id;
  title: string;
  content: string;
  author: Author;
  likeCount: number;
  commentCount: number;
  liked: boolean;
  likerNames: string[];
  createTime: string;
  comments: CommentItem[];
  canComment: boolean;
  canManage: boolean;
}

export interface BlessingItem {
  blessingId: Id;
  type: "flower" | "lamp" | "message";
  message?: string;
  author: Author;
  createTime: string;
}

export interface Memorial {
  personId: Id;
  name: string;
  generation: number;
  rankLabel: string;
  lifeText: string;
  ageAtDeath?: number;
  flowers: number;
  lamps: number;
  messages: number;
  visitorsToday: number;
  flowerToday: boolean;
  lampToday: boolean;
  commentEnabled: boolean;
  recent: BlessingItem[];
}

export interface Candidate {
  personId: Id;
  name: string;
  generation: number;
  rankLabel: string;
  fatherName?: string;
}

export interface JoinStatus {
  joinStatus?: string;
  applyType?: string;
  nickname?: string;
  applicantName?: string;
  identityText?: string;
  submitTime?: string;
  ownerName?: string;
  genealogyName: string;
}

export type Relation = "spouse" | "son" | "daughter" | "father" | "mother";

export interface ChangeItem {
  op: "update" | "add";
  relation?: Relation;
  fields: Record<string, unknown>;
}

export interface DiffLine {
  label: string;
  before?: string;
  after: string;
}

export interface ChangeSummary {
  requestId: Id;
  anchorPersonId: Id;
  anchorText: string;
  submitterName?: string;
  title: string;
  lines: DiffLine[];
  note?: string;
  status: "pending" | "approved" | "rejected";
  reviewComment?: string;
  createTime: string;
}

export interface JoinRequest {
  memberId: Id;
  nickname: string;
  applyType: "claim" | "create";
  lines: DiffLine[];
  createTime: string;
}

export interface AuditOverview {
  pending: number;
  processedToday: number;
  joins: JoinRequest[];
  changes: ChangeSummary[];
}

export const fetchNotices = (pageNum = 1, pageSize = 10) => request<NoticeItem[]>({ url: `/kinline/app/notices?pageNum=${pageNum}&pageSize=${pageSize}` });
export const fetchNotice = (id: Id) => request<NoticeDetail>({ url: `/kinline/app/notices/${id}` });
export const publishNotice = (title: string, content: string) => request<Id>({ url: "/kinline/app/notices", method: "POST", data: { title, content } });
export const deleteNotice = (id: Id) => request<void>({ url: `/kinline/app/notices/${id}`, method: "DELETE" });
export const toggleLike = (id: Id) => request<number>({ url: `/kinline/app/notices/${id}/like`, method: "POST" });
export const addComment = (id: Id, content: string) => request<void>({ url: `/kinline/app/notices/${id}/comments`, method: "POST", data: { content } });
export const deleteComment = (id: Id) => request<void>({ url: `/kinline/app/comments/${id}`, method: "DELETE" });

export const fetchMemorial = (personId: Id, limit = 20) => request<Memorial>({ url: `/kinline/app/memorial/${personId}?limit=${limit}` });
export const bless = (personId: Id, type: BlessingItem["type"], message?: string) =>
  request<void>({ url: `/kinline/app/memorial/${personId}`, method: "POST", data: { type, message } });
export const deleteBlessing = (id: Id) => request<void>({ url: `/kinline/app/blessings/${id}`, method: "DELETE" });

export const searchCandidates = (keyword: string, byFather: boolean) =>
  request<Candidate[]>({ url: `/kinline/app/me/join/candidates?keyword=${encodeURIComponent(keyword)}&byFather=${byFather}` });
export const claimPerson = (personId: Id, nickname?: string) => request<void>({ url: "/kinline/app/me/join/claim", method: "POST", data: { personId, nickname } });
export const applyCreate = (data: Record<string, unknown>) => request<void>({ url: "/kinline/app/me/join/create", method: "POST", data });
export const fetchJoinStatus = () => request<JoinStatus>({ url: "/kinline/app/me/join" });

export const submitChange = (anchorPersonId: Id, items: ChangeItem[]) =>
  request<{ requestId: Id; applied: boolean }>({ url: "/kinline/app/changes", method: "POST", data: { anchorPersonId, items } });
export const fetchMyChanges = () => request<ChangeSummary[]>({ url: "/kinline/app/changes/mine" });

export const fetchAudit = () => request<AuditOverview>({ url: "/kinline/app/audit" });
export const reviewJoin = (memberId: Id, approve: boolean, comment?: string) =>
  request<void>({ url: `/kinline/app/audit/join/${memberId}`, method: "POST", data: { approve, comment } });
export const reviewChange = (requestId: Id, approve: boolean, comment?: string) =>
  request<void>({ url: `/kinline/app/audit/change/${requestId}`, method: "POST", data: { approve, comment } });
