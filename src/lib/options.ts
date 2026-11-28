// 前后端共用：gpt-image-2 系列接口的可选项配置（不含服务端敏感配置）

export const MODELS = [
  "gpt-image-2",
  "gpt-image-2.5-flare",
  "gpt-image-2.5-sunburst",
] as const;

export const ASPECT_RATIOS = [
  "1:1",
  "4:3",
  "3:4",
  "16:9",
  "9:16",
  "3:2",
  "2:3",
  "2:1",
  "1:2",
] as const;

export const IMAGE_SIZES = ["1K", "2K", "4K"] as const;

export const QUALITIES = ["low", "medium", "high"] as const;

export type ModelOption = (typeof MODELS)[number];
export type AspectRatioOption = (typeof ASPECT_RATIOS)[number];
export type ImageSizeOption = (typeof IMAGE_SIZES)[number];
export type QualityOption = (typeof QUALITIES)[number];
