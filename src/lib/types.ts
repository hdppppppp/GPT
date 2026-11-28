// 任务记录的统一数据结构（前后端共用）

export type TaskStatus = "IN_PROGRESS" | "SUCCESS" | "FAILED";

export interface TaskRecord {
  id: number;
  /** 上游返回的任务 ID（task_id） */
  taskId: string | null;
  /** 创建任务时使用的 API Key id（查询进度时优先用同一把 Key） */
  apiKeyId: number | null;
  /** 任务归属的用户 id（管理员可查看全部，普通用户只看自己的） */
  userId: number | null;
  model: string;
  prompt: string;
  /** 参考图 URL 数组 */
  images: string[];
  aspectRatio: string | null;
  imageSize: string | null;
  quality: string | null;
  status: TaskStatus;
  /** 生成进度 0-100（IN_PROGRESS 时随上游轮询更新，SUCCESS 为 100） */
  progress: number;
  /** 生成结果图片 URL 数组 */
  resultUrls: string[];
  errorMessage: string | null;
  createdAt: string;
  updatedAt: string;
}
