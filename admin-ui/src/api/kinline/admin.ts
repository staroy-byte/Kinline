import request from '@/utils/request';
import { AxiosPromise } from 'axios';

// ---------------- 家谱基础信息 ----------------

export interface GenealogyInfo {
  genealogyId?: string;
  surname: string;
  name: string;
  hallName?: string;
  ancestralHome?: string;
  founderPersonId?: string;
  preface?: string;
  familyMotto?: string;
  commentEnabled?: boolean;
}

export function updateGenealogyInfo(data: GenealogyInfo) {
  return request({ url: '/kinline/admin/genealogy/info', method: 'put', data });
}

export interface ReminderRecipient {
  memberId: string;
  personId: string;
  name: string;
  relation: string;
  remaining: number;
}

export interface Reminder {
  personId: string;
  name: string;
  lunarText: string;
  solarDate: string;
  daysBefore: number;
  recipients: ReminderRecipient[];
}

export interface ReminderRunResult {
  reminders: number;
  sent: number;
  skippedNoQuota: number;
  skippedDuplicate: number;
  dryRun: boolean;
}

export function getBirthdayPlan(date?: string): AxiosPromise<Reminder[]> {
  return request({ url: '/kinline/admin/genealogy/birthday-plan', method: 'get', params: { date } });
}

export function runBirthdayReminder(): AxiosPromise<ReminderRunResult> {
  return request({ url: '/kinline/admin/genealogy/birthday-run', method: 'post' });
}

// ---------------- 审核 ----------------

export interface DiffLine {
  label: string;
  before?: string;
  after: string;
}

export interface JoinRequest {
  memberId: string;
  nickname: string;
  applyType: 'claim' | 'create';
  lines: DiffLine[];
  createTime: string;
}

export interface ChangeSummary {
  requestId: string;
  anchorPersonId: string;
  anchorText: string;
  submitterName?: string;
  title: string;
  lines: DiffLine[];
  note?: string;
  status: string;
  createTime: string;
}

export interface AuditOverview {
  pending: number;
  processedToday: number;
  joins: JoinRequest[];
  changes: ChangeSummary[];
}

export function getAuditOverview(): AxiosPromise<AuditOverview> {
  return request({ url: '/kinline/admin/audit', method: 'get' });
}

export function reviewJoin(memberId: string, approve: boolean, comment?: string) {
  return request({ url: `/kinline/admin/audit/join/${memberId}`, method: 'post', data: { approve, comment } });
}

export function reviewChange(requestId: string, approve: boolean, comment?: string) {
  return request({ url: `/kinline/admin/audit/change/${requestId}`, method: 'post', data: { approve, comment } });
}

// ---------------- 修订日志 ----------------

export interface AuditLogItem {
  logId: string;
  time: string;
  operator: string;
  targetName: string;
  action: string;
  actionText: string;
  lines: DiffLine[];
  canRollback: boolean;
  rolledBack: boolean;
  changeRequestId?: string;
}

export function listAuditLogs(query: PageQuery & { action?: string }): AxiosPromise<AuditLogItem[]> {
  return request({ url: '/kinline/admin/logs', method: 'get', params: query });
}

export function rollbackLog(logId: string) {
  return request({ url: `/kinline/admin/logs/${logId}/rollback`, method: 'post' });
}

// ---------------- 通知与追思 ----------------

export interface AdminNotice {
  postId: string;
  title: string;
  content: string;
  authorName: string;
  likeCount: number;
  commentCount: number;
  createTime: string;
}

export interface CommentItem {
  commentId: string;
  content: string;
  author: { name: string };
  createTime: string;
}

export interface AdminBlessing {
  blessingId: string;
  personId: string;
  personName: string;
  type: 'flower' | 'lamp' | 'message';
  message?: string;
  authorName: string;
  createTime: string;
}

export function listNotices(query: PageQuery): AxiosPromise<AdminNotice[]> {
  return request({ url: '/kinline/admin/content/notices', method: 'get', params: query });
}

export function publishNotice(title: string, content: string) {
  return request({ url: '/kinline/admin/content/notices', method: 'post', data: { title, content } });
}

export function deleteNotice(postId: string) {
  return request({ url: `/kinline/admin/content/notices/${postId}`, method: 'delete' });
}

export function listComments(postId: string): AxiosPromise<CommentItem[]> {
  return request({ url: `/kinline/admin/content/notices/${postId}/comments`, method: 'get' });
}

export function deleteComment(commentId: string) {
  return request({ url: `/kinline/admin/content/comments/${commentId}`, method: 'delete' });
}

export function listBlessings(query: PageQuery & { type?: string }): AxiosPromise<AdminBlessing[]> {
  return request({ url: '/kinline/admin/content/blessings', method: 'get', params: query });
}

export function deleteBlessing(blessingId: string) {
  return request({ url: `/kinline/admin/content/blessings/${blessingId}`, method: 'delete' });
}
