"use client";

import { Alert, App, Badge, Button, Card, Image, Progress, Space, Tag, Typography } from "antd";
import { CopyOutlined, ReloadOutlined } from "@ant-design/icons";
import type { TaskRecord } from "@/lib/types";

const { Text, Paragraph } = Typography;

const STATUS: Record<TaskRecord["status"], { status: "processing" | "success" | "error"; label: string }> = {
  IN_PROGRESS: { status: "processing", label: "生成中" },
  SUCCESS: { status: "success", label: "已完成" },
  FAILED: { status: "error", label: "失败" },
};

const MONO_FONT = { fontFamily: "ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" };

interface Props {
  task: TaskRecord;
  onRefresh: () => void;
}

export default function TaskCard({ task, onRefresh }: Props) {
  const { message } = App.useApp();

  async function copyLinks() {
    try {
      await navigator.clipboard.writeText(task.resultUrls.join("\n"));
      message.success("图片链接已复制");
    } catch {
      message.error("复制失败，请手动复制");
    }
  }

  const params = [
    task.aspectRatio && `比例 ${task.aspectRatio}`,
    task.imageSize && `分辨率 ${task.imageSize}`,
    task.quality && `质量 ${task.quality}`,
    task.images.length > 0 && `参考图 ${task.images.length} 张`,
  ].filter(Boolean) as string[];

  const statusInfo = STATUS[task.status];
  const statusText =
    task.status === "IN_PROGRESS" && task.progress > 0
      ? `${statusInfo.label} ${task.progress}%`
      : statusInfo.label;

  return (
    <Card
      title={
        <Space wrap size={8}>
          <Badge status={statusInfo.status} text={statusText} />
          <Tag color="geekblue" style={{ ...MONO_FONT, marginInlineEnd: 0 }}>
            {task.model}
          </Tag>
        </Space>
      }
      extra={
        <Space size={4}>
          {task.status === "IN_PROGRESS" && (
            <Button size="small" type="text" icon={<ReloadOutlined />} onClick={onRefresh}>
              刷新
            </Button>
          )}
          {task.status === "SUCCESS" && task.resultUrls.length > 0 && (
            <Button size="small" type="text" icon={<CopyOutlined />} onClick={copyLinks}>
              复制链接
            </Button>
          )}
        </Space>
      }
    >
      <Paragraph style={{ marginBottom: 12 }} ellipsis={{ rows: 3, expandable: true }}>
        {task.prompt}
      </Paragraph>

      {params.length > 0 && (
        <div style={{ marginBottom: 12 }}>
          {params.map((p) => (
            <Tag key={p}>{p}</Tag>
          ))}
        </div>
      )}

      {task.status === "IN_PROGRESS" && task.progress > 0 && (
        <Progress percent={task.progress} status="active" size="small" style={{ maxWidth: 320, marginBottom: 12 }} />
      )}

      {task.images.length > 0 && (
        <div style={{ marginBottom: 12 }}>
          <Text type="secondary" style={{ fontSize: 12, marginRight: 8 }}>
            参考图
          </Text>
          <Space wrap size={8}>
            {task.images.map((url) => (
              <Image
                key={url}
                src={url}
                alt="参考图"
                width={40}
                height={40}
                style={{ objectFit: "cover", borderRadius: 8 }}
              />
            ))}
          </Space>
        </div>
      )}

      {task.status === "SUCCESS" && task.resultUrls.length > 0 && (
        <div className="img-grid" style={{ marginBottom: 12 }}>
          {task.resultUrls.map((url) => (
            <div key={url} className="img-cell">
              <Image
                src={url}
                alt="生成结果"
                width="100%"
                height="100%"
                wrapperStyle={{ width: "100%", height: "100%" }}
                style={{ objectFit: "cover", width: "100%", height: "100%" }}
              />
            </div>
          ))}
        </div>
      )}

      {task.status === "FAILED" && (
        <Alert
          type="error"
          showIcon
          style={{ marginBottom: 12 }}
          message={task.errorMessage || "生成失败，请稍后重试"}
        />
      )}

      <div className="task-foot">
        <Text
          type="secondary"
          style={{ ...MONO_FONT, fontSize: 12 }}
          copyable={task.taskId ? { text: task.taskId, tooltips: "复制任务 ID" } : false}
        >
          任务 {task.taskId ?? "-"}
        </Text>
        <Text type="secondary" style={{ fontSize: 12 }}>
          {new Date(task.createdAt).toLocaleString("zh-CN", { hour12: false })}
        </Text>
      </div>
    </Card>
  );
}
