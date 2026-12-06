import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface GenealogyVO {
  genealogyId: string;
  surname: string;
  name: string;
  hallName?: string;
  ancestralHome?: string;
  founderPersonId?: string;
  commentEnabled?: boolean;
}

export interface DashboardVO {
  genealogy: {
    genealogyId: string;
    name: string;
    hallName?: string;
    ancestralHome?: string;
    founderName?: string;
    ownerName?: string;
    ownerGeneration?: number;
    commentEnabled: boolean;
  };
  totalPersons: number;
  generationCount: number;
  aliveCount: number;
  deceasedCount: number;
  boundMembers: number;
  boundRatio: number;
  pendingJoin: number;
  pendingChange: number;
  upcomingBirthdays: { personId: string; name: string; generation: number; lunarText: string; solarDate: string; daysLeft: number }[];
  generations: { generation: number; total: number; alive: number }[];
  bloodMale: number;
  daughters: number;
  spouses: number;
  pendingVerify: number;
  recentRequests: { requestId: string; submitter: string; summary: string; status: string; createTime: string }[];
  birthdayCron: string;
  wechatConfigured: boolean;
  birthdayTemplateConfigured: boolean;
}

/** 当前家谱 */
export function getCurrentGenealogy(): AxiosPromise<GenealogyVO | null> {
  return request({ url: '/kinline/admin/genealogy/current', method: 'get' });
}

/** 首页概览 */
export function getDashboard(): AxiosPromise<DashboardVO> {
  return request({ url: '/kinline/admin/genealogy/dashboard', method: 'get' });
}

/** 全局评论开关 */
export function setCommentEnabled(enabled: boolean) {
  return request({ url: '/kinline/admin/genealogy/comment', method: 'put', params: { enabled } });
}
