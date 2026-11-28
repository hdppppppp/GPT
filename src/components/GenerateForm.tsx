"use client";

// 生成表单：提示词 + 模型/比例/分辨率/质量 + 参考图 URL（Form.List 动态行）
import { useState } from "react";
import { App, Button, Card, Col, Form, Input, Radio, Row, Select, Space, Typography } from "antd";
import { MinusCircleOutlined, PlusOutlined, ThunderboltOutlined } from "@ant-design/icons";
import { ASPECT_RATIOS, IMAGE_SIZES, MODELS, QUALITIES } from "@/lib/options";
import type { TaskRecord } from "@/lib/types";

const MAX_REFERENCE_IMAGES = 10;

interface Props {
  onCreated: (task: TaskRecord) => void;
}

interface FormValues {
  prompt: string;
  model: string;
  aspectRatio: string;
  imageSize: string;
  quality: string;
  images?: (string | undefined)[];
}

const URL_PATTERN = /^https?:\/\/.+/i;

export default function GenerateForm({ onCreated }: Props) {
  const { message } = App.useApp();
  const [form] = Form.useForm<FormValues>();
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(values: FormValues) {
    if (submitting) return;
    // 校验已由表单规则完成，这里过滤空行后提交
    const images = (values.images ?? [])
      .map((url) => (url ?? "").trim())
      .filter((url) => URL_PATTERN.test(url));

    setSubmitting(true);
    try {
      const res = await fetch("/api/generate", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          model: values.model,
          prompt: values.prompt.trim(),
          images,
          aspectRatio: values.aspectRatio,
          imageSize: values.imageSize,
          quality: values.quality,
        }),
      });
      const json = await res.json().catch(() => null);
      if (!res.ok) {
        message.error(json?.msg || `创建任务失败（HTTP ${res.status}）`);
      } else {
        onCreated(json.data as TaskRecord);
        message.success("任务已创建，正在生成…");
        form.setFieldsValue({ prompt: "", images: [] });
      }
    } catch {
      message.error("网络请求失败，请检查服务是否在运行");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Card title="创建生成任务">
      <Form
        form={form}
        layout="vertical"
        onFinish={handleSubmit}
        requiredMark={false}
        initialValues={{ model: MODELS[0], aspectRatio: "1:1", imageSize: "1K", quality: "high", images: [] }}
      >
        <Form.Item
          name="prompt"
          label="提示词 prompt"
          rules={[
            { required: true, whitespace: true, message: "请输入图片描述（prompt）" },
            { max: 4000, message: "prompt 最长 4000 字" },
          ]}
        >
          <Input.TextArea
            rows={4}
            placeholder="描述你想生成的图片，例如：一只可爱的猫咪在草地上玩耍"
            allowClear
          />
        </Form.Item>

        <Form.Item name="model" label="模型 model">
          <Select options={MODELS.map((m) => ({ value: m, label: m }))} />
        </Form.Item>

        <Form.Item name="aspectRatio" label="比例 aspectRatio">
          <Radio.Group
            optionType="button"
            buttonStyle="solid"
            options={ASPECT_RATIOS.map((r) => ({ label: r, value: r }))}
          />
        </Form.Item>

        <Row gutter={12}>
          <Col xs={24} sm={12}>
            <Form.Item name="imageSize" label="分辨率 imageSize" extra="不同分辨率与质量档位计费不同">
              <Radio.Group
                size="small"
                optionType="button"
                buttonStyle="solid"
                options={IMAGE_SIZES.map((s) => ({ label: s, value: s }))}
              />
            </Form.Item>
          </Col>
          <Col xs={24} sm={12}>
            <Form.Item name="quality" label="质量 quality">
              <Radio.Group
                size="small"
                optionType="button"
                buttonStyle="solid"
                options={QUALITIES.map((q) => ({ label: q, value: q }))}
              />
            </Form.Item>
          </Col>
        </Row>

        <Form.Item label="参考图（可选，最多 10 张）" style={{ marginBottom: 16 }}>
          <Form.List name="images">
            {(fields, { add, remove }) => (
              <div style={{ width: "100%" }}>
                <div style={{ display: "flex", flexDirection: "column", gap: 8, marginBottom: 8 }}>
                  {fields.map((field) => (
                    <Space key={field.key} align="center" style={{ display: "flex", width: "100%" }}>
                      <Form.Item
                        name={[field.name]}
                        rules={[
                          {
                            validator: (_rule, value: string | undefined) =>
                              !value || URL_PATTERN.test(value.trim())
                                ? Promise.resolve()
                                : Promise.reject(new Error("仅支持 http/https 链接")),
                          },
                        ]}
                        style={{ flex: 1, marginBottom: 0 }}
                      >
                        <Input placeholder="https://example.com/image-1.png" allowClear />
                      </Form.Item>
                      <Button
                        type="text"
                        icon={<MinusCircleOutlined />}
                        onClick={() => remove(field.name)}
                        aria-label="删除参考图"
                      />
                    </Space>
                  ))}
                </div>
                <Button
                  type="dashed"
                  block
                  icon={<PlusOutlined />}
                  onClick={() => add()}
                  disabled={fields.length >= MAX_REFERENCE_IMAGES}
                >
                  添加参考图 URL
                </Button>
                <Typography.Text type="secondary" style={{ fontSize: 12, display: "inline-block", marginTop: 6 }}>
                  仅接受 http/https URL，不接受 base64
                </Typography.Text>
              </div>
            )}
          </Form.List>
        </Form.Item>

        <Button
          type="primary"
          htmlType="submit"
          block
          size="large"
          loading={submitting}
          icon={<ThunderboltOutlined />}
        >
          生成图片
        </Button>
      </Form>
    </Card>
  );
}
