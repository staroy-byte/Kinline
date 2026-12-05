import { request } from "./request";

export interface Person {
  personId: string;
  name: string;
  gender: "1" | "2";
  generation: number;
  siblingOrder: number;
  alive: boolean;
  memberType: "clan" | "spouse" | "son_in_law";
}

export interface TreeData {
  persons: Person[];
  unions: { unionId: string; personAId: string; personBId: string; seq: number }[];
  parentChildren: { parentId: string; childId: string; unionId: string }[];
}

/** 整谱数据（约 500 人，一次加载） */
export function fetchTree(genealogyId: string) {
  return request<TreeData>({ url: `/kinline/app/tree?genealogyId=${genealogyId}`, method: "GET" });
}
