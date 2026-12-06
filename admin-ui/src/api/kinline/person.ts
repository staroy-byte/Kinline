import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export type MemberType = 'clan' | 'spouse' | 'son_in_law';

export interface PersonQuery extends PageQuery {
  name?: string;
  generation?: number;
  memberType?: MemberType | '';
  gender?: string;
  alive?: boolean | '';
  bound?: boolean | '';
  pendingVerify?: boolean;
}

export interface PersonForm {
  personId?: string;
  name: string;
  gender: 'M' | 'F' | '';
  generation?: number;
  siblingOrder?: number;
  memberType: MemberType;
  birthSolar?: string;
  birthLunarYear?: number;
  birthLunarMonth?: number;
  birthLunarDay?: number;
  birthLunarLeap?: boolean;
  birthText?: string;
  alive?: boolean;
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
  fatherId?: string;
  motherId?: string;
  spouseId?: string;
}

export interface PersonVO extends PersonForm {
  personId: string;
  rankLabel: string;
  lifeText: string;
  relationText: string;
  boundNickname?: string;
  owner?: boolean;
  updateTime?: string;
}

export interface PersonStats {
  genealogyName: string;
  total: number;
  generations: { generation: number; total: number; alive: number }[];
  pendingVerify: number;
  bound: number;
}

export function listPerson(query: PersonQuery): AxiosPromise<PersonVO[]> {
  return request({ url: '/kinline/admin/person/list', method: 'get', params: query });
}

export function getPersonStats(): AxiosPromise<PersonStats> {
  return request({ url: '/kinline/admin/person/stats', method: 'get' });
}

export function listPersonOptions(generation?: number): AxiosPromise<PersonVO[]> {
  return request({ url: '/kinline/admin/person/options', method: 'get', params: { generation } });
}

export function getPerson(personId: string): AxiosPromise<PersonVO> {
  return request({ url: '/kinline/admin/person/' + personId, method: 'get' });
}

export function addPerson(data: PersonForm) {
  return request({ url: '/kinline/admin/person', method: 'post', data });
}

export function updatePerson(data: PersonForm) {
  return request({ url: '/kinline/admin/person', method: 'put', data });
}

export function delPerson(personIds: string | string[]) {
  return request({ url: '/kinline/admin/person/' + personIds, method: 'delete' });
}
