"use client";

// 登录页：首次使用自动切换为「初始化管理员账号」，之后为账号密码登录
import { useEffect, useState } from "react";
import { App, Button, Card, Form, Input, Spin, Typography } from "antd";
import { LockOutlined, UserOutlined } from "@ant-design/icons";
import ThemeProvider from "@/components/ThemeProvider";

const { Text, Title } = Typography;

interface AuthFormValues {
  username: string;
  password: string;
  confirm?: string;
}

function LoginInner() {
  const { message } = App.useApp();
  const [needsSetup, setNeedsSetup] = useState<boolean | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<AuthFormValues>();

  useEffect(() => {
    fetch("/api/auth/status")
      .then((r) => r.json())
      .then((j) => setNeedsSetup(!!j?.data?.needsSetup))
      .catch(() => setNeedsSetup(false));
  }, []);

  async function handleSubmit(values: AuthFormValues) {
    if (submitting) return;
    setSubmitting(true);
    try {
      const res = await fetch(needsSetup ? "/api/auth/setup" : "/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username: values.username.trim(), password: values.password }),
      });
      const json = await res.json().catch(() => null);
      if (!res.ok) {
        message.error(json?.msg || `操作失败（HTTP ${res.status}）`);
      } else {
        message.success(needsSetup ? "管理员账号已创建" : "登录成功");
        window.location.href = "/";
      }
    } catch {
      message.error("网络请求失败，请检查服务是否在运行");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="login-wrap">
      <Card className="login-card">
        <div style={{ textAlign: "center", marginBottom: 20 }}>
          <Title level={3} style={{ marginBottom: 4, background: "linear-gradient(120deg, #4f46e5, #9333ea)", WebkitBackgroundClip: "text", backgroundClip: "text", color: "transparent" }}>
            GPT Image Studio
          </Title>
          <Text type="secondary">
            {needsSetup ? "首次使用，请创建管理员账号" : "请登录后使用图片生成工作台"}
          </Text>
        </div>

        {needsSetup === null ? (
          <div style={{ textAlign: "center", padding: "32px 0" }}>
            <Spin />
          </div>
        ) : (
          <Form
            form={form}
            layout="vertical"
            onFinish={handleSubmit}
            requiredMark={false}
            autoComplete="off"
          >
            <Form.Item
              name="username"
              label="用户名"
              rules={[
                { required: true, message: "请输入用户名" },
                ...(needsSetup ? [{ min: 2, max: 32, message: "用户名长度需在 2-32 位之间" }] : []),
              ]}
            >
              <Input prefix={<UserOutlined />} placeholder="用户名" maxLength={32} />
            </Form.Item>

            <Form.Item
              name="password"
              label="密码"
              rules={[
                { required: true, message: "请输入密码" },
                ...(needsSetup ? [{ min: 6, message: "密码至少 6 位" }] : []),
              ]}
            >
              <Input.Password prefix={<LockOutlined />} placeholder="密码" />
            </Form.Item>

            {needsSetup && (
              <Form.Item
                name="confirm"
                label="确认密码"
                dependencies={["password"]}
                rules={[
                  { required: true, message: "请再次输入密码" },
                  ({ getFieldValue }) => ({
                    validator: (_rule, value: string | undefined) =>
                      !value || value === getFieldValue("password")
                        ? Promise.resolve()
                        : Promise.reject(new Error("两次输入的密码不一致")),
                  }),
                ]}
              >
                <Input.Password prefix={<LockOutlined />} placeholder="再次输入密码" />
              </Form.Item>
            )}

            <Button type="primary" htmlType="submit" block size="large" loading={submitting}>
              {needsSetup ? "创建账号并进入" : "登录"}
            </Button>
          </Form>
        )}
      </Card>
    </main>
  );
}

export default function LoginPage() {
  return (
    <ThemeProvider>
      <LoginInner />
    </ThemeProvider>
  );
}
