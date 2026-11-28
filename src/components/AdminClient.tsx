"use client";

// 管理控制台：API Key 多把轮询 + 用户管理 + 上游服务地址（仅管理员）
import { useCallback, useEffect, useState } from "react";
import { App, Button, Card, Form, Input, Popconfirm, Space, Switch, Table, Tag, Tooltip, Typography } from "antd";
import { ArrowLeftOutlined, LogoutOutlined, PlusOutlined } from "@ant-design/icons";
import ThemeProvider from "./ThemeProvider";
import type { ApiKeyRecord, UserRecord } from "@/lib/db";
import type { ColumnsType } from "antd/es/table";

const { Text } = Typography;

function logout() {
  void fetch("/api/auth/logout", { method: "POST" }).finally(() => {
    window.location.href = "/login";
  });
}

function maskKey(key: string): string {
  if (key.length <= 12) return key;
  return `${key.slice(0, 8)}…${key.slice(-4)}`;
}

function formatTime(value: string | null): string {
  if (!value) return "-";
  return new Date(value.includes("T") ? value : value.replace(" ", "T") + "Z").toLocaleString("zh-CN", { hour12: false });
}

interface SettingsValues {
  baseUrl: string;
  queryUrlTemplate?: string;
}

function AdminInner({ username }: { username: string }) {
  const { message } = App.useApp();
  const [keys, setKeys] = useState<ApiKeyRecord[]>([]);
  const [users, setUsers] = useState<UserRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [adding, setAdding] = useState(false);
  const [savingSettings, setSavingSettings] = useState(false);
  const [addForm] = Form.useForm<{ name?: string; apiKey: string }>();
  const [settingsForm] = Form.useForm<SettingsValues>();

  // 未登录回登录页；已登录但非管理员回首页
  const guard = (res: Response) => {
    if (res.status === 401) {
      window.location.href = "/login";
      return true;
    }
    if (res.status === 403) {
      window.location.href = "/";
      return true;
    }
    return false;
  };

  const loadKeys = useCallback(async () => {
    try {
      const res = await fetch("/api/keys", { cache: "no-store" });
      if (guard(res)) return;
      const json = await res.json();
      setKeys(json?.data?.keys ?? []);
    } catch {
      message.error("加载 Key 列表失败");
    } finally {
      setLoading(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const loadUsers = useCallback(async () => {
    try {
      const res = await fetch("/api/admin/users", { cache: "no-store" });
      if (guard(res)) return;
      const json = await res.json();
      setUsers(json?.data?.users ?? []);
    } catch {
      message.error("加载用户列表失败");
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const loadSettings = useCallback(async () => {
    try {
      const res = await fetch("/api/settings", { cache: "no-store" });
      if (guard(res)) return;
      const json = await res.json();
      settingsForm.setFieldsValue({
        baseUrl: json?.data?.baseUrl ?? "",
        queryUrlTemplate: json?.data?.queryUrlTemplate ?? "",
      });
    } catch {
      message.error("加载设置失败");
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    void loadKeys();
    void loadUsers();
    void loadSettings();
  }, [loadKeys, loadUsers, loadSettings]);

  async function handleAddKey(values: { name?: string; apiKey: string }) {
    if (adding) return;
    setAdding(true);
    try {
      const res = await fetch("/api/keys", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name: values.name?.trim() ?? "", apiKey: values.apiKey.trim() }),
      });
      if (guard(res)) return;
      const json = await res.json().catch(() => null);
      if (!res.ok) {
        message.error(json?.msg || "添加失败");
      } else {
        message.success("Key 已添加");
        addForm.resetFields();
        void loadKeys();
      }
    } finally {
      setAdding(false);
    }
  }

  async function toggleKey(id: number, enabled: boolean) {
    const res = await fetch(`/api/keys/${id}`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ enabled }),
    });
    if (guard(res)) return;
    if (!res.ok) {
      message.error("操作失败");
      void loadKeys();
      return;
    }
    message.success(enabled ? "已启用" : "已禁用");
    void loadKeys();
  }

  async function deleteKey(id: number) {
    const res = await fetch(`/api/keys/${id}`, { method: "DELETE" });
    if (guard(res)) return;
    if (!res.ok) {
      message.error("删除失败");
      return;
    }
    message.success("已删除");
    void loadKeys();
  }

  async function deleteUser(id: number) {
    const res = await fetch(`/api/admin/users/${id}`, { method: "DELETE" });
    if (guard(res)) return;
    const json = await res.json().catch(() => null);
    if (!res.ok) {
      message.error(json?.msg || "删除失败");
      return;
    }
    message.success("用户已删除（其任务已一并清理）");
    void loadUsers();
  }

  async function saveSettings(values: SettingsValues) {
    if (savingSettings) return;
    setSavingSettings(true);
    try {
      const res = await fetch("/api/settings", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          baseUrl: values.baseUrl.trim(),
          queryUrlTemplate: values.queryUrlTemplate?.trim() ?? "",
        }),
      });
      if (guard(res)) return;
      const json = await res.json().catch(() => null);
      if (!res.ok) {
        message.error(json?.msg || "保存失败");
      } else {
        message.success("设置已保存");
      }
    } finally {
      setSavingSettings(false);
    }
  }

  const keyColumns: ColumnsType<ApiKeyRecord> = [
    {
      title: "名称",
      dataIndex: "name",
      width: 120,
      render: (name: string) => (name ? <Text>{name}</Text> : <Text type="secondary">-</Text>),
    },
    {
      title: "API Key",
      dataIndex: "apiKey",
      render: (apiKey: string) => (
        <Text
          copyable={{ text: apiKey, tooltips: "复制完整 Key" }}
          style={{ fontFamily: "ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" }}
        >
          {maskKey(apiKey)}
        </Text>
      ),
    },
    {
      title: "状态",
      dataIndex: "enabled",
      width: 90,
      render: (enabled: boolean, record) => (
        <Switch size="small" checked={enabled} onChange={(v) => void toggleKey(record.id, v)} />
      ),
    },
    {
      title: "轮询顺序",
      dataIndex: "id",
      width: 90,
      render: (_: unknown, record) => <Tag>第 {record.id} 位</Tag>,
    },
    {
      title: "最近使用",
      dataIndex: "lastUsedAt",
      width: 160,
      render: (v: string | null) => <Text type="secondary">{formatTime(v)}</Text>,
    },
    {
      title: "最近错误",
      dataIndex: "lastError",
      ellipsis: { showTitle: true },
      render: (v: string | null) =>
        v ? (
          <Tooltip title={v}>
            <Text type="danger">{v}</Text>
          </Tooltip>
        ) : (
          <Text type="secondary">-</Text>
        ),
    },
    {
      title: "操作",
      width: 90,
      render: (_: unknown, record) => (
        <Popconfirm title="确定删除该 Key？" onConfirm={() => void deleteKey(record.id)}>
          <Button size="small" type="text" danger>
            删除
          </Button>
        </Popconfirm>
      ),
    },
  ];

  const userColumns: ColumnsType<UserRecord> = [
    {
      title: "用户名",
      dataIndex: "username",
      width: 180,
      render: (v: string, record) => (
        <Text>
          {v}
          {record.username === username && <Text type="secondary">（当前登录）</Text>}
        </Text>
      ),
    },
    {
      title: "角色",
      dataIndex: "role",
      width: 100,
      render: (role: string) =>
        role === "admin" ? <Tag color="gold">管理员</Tag> : <Tag color="blue">用户</Tag>,
    },
    {
      title: "注册时间",
      dataIndex: "createdAt",
      width: 180,
      render: (v: string) => <Text type="secondary">{formatTime(v)}</Text>,
    },
    {
      title: "操作",
      width: 90,
      render: (_: unknown, record) =>
        record.username === username ? (
          <Text type="secondary">-</Text>
        ) : (
          <Popconfirm title="确定删除该用户？其任务将一并删除" onConfirm={() => void deleteUser(record.id)}>
            <Button size="small" type="text" danger>
              删除
            </Button>
          </Popconfirm>
        ),
    },
  ];

  return (
    <main className="page">
      <header className="topbar topbar-row">
        <div>
          <h1>管理控制台</h1>
          <p className="subtitle">API Key 多把轮询 · 用户管理 · 上游服务地址</p>
        </div>
        <Space>
          <Button icon={<ArrowLeftOutlined />} onClick={() => (window.location.href = "/")}>
            返回创作
          </Button>
          <Button icon={<LogoutOutlined />} onClick={logout}>
            退出登录
          </Button>
        </Space>
      </header>

      <div className="settings-wrap">
        <Card title="API 密钥" style={{ marginBottom: 24 }}>
          <Text type="secondary" style={{ display: "block", marginBottom: 16 }}>
            可添加多把 Key，创建任务时按顺序轮询分配；进度查询优先使用创建任务时的那把 Key。
            禁用仅影响新任务分配，401 错误会记录到「最近错误」列。
          </Text>
          <Table
            rowKey="id"
            size="small"
            loading={loading}
            columns={keyColumns}
            dataSource={keys}
            pagination={false}
            scroll={{ x: 720 }}
            locale={{ emptyText: "还没有 Key，先在下方添加一把" }}
          />
          <Form
            form={addForm}
            layout="vertical"
            onFinish={handleAddKey}
            style={{ marginTop: 20, maxWidth: 640 }}
            requiredMark={false}
          >
            <Space align="end" wrap size={12} style={{ display: "flex" }}>
              <Form.Item name="name" label="名称（可选）" style={{ marginBottom: 0, width: 160 }}>
                <Input placeholder="例如：主账号" maxLength={50} />
              </Form.Item>
              <Form.Item
                name="apiKey"
                label="API Key"
                rules={[{ required: true, message: "请输入 API Key" }]}
                style={{ marginBottom: 0, flex: 1, minWidth: 300 }}
              >
                <Input
                  placeholder="sk-xxxxxxxxxxxxxxxx"
                  style={{ fontFamily: "ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" }}
                />
              </Form.Item>
              <Form.Item style={{ marginBottom: 0 }}>
                <Button type="primary" icon={<PlusOutlined />} htmlType="submit" loading={adding}>
                  添加
                </Button>
              </Form.Item>
            </Space>
          </Form>
        </Card>

        <Card title="用户管理" style={{ marginBottom: 24 }}>
          <Text type="secondary" style={{ display: "block", marginBottom: 16 }}>
            用户在 App 端自助注册；删除用户会同时删除其全部生成任务。
          </Text>
          <Table rowKey="id" size="small" columns={userColumns} dataSource={users} pagination={false} />
        </Card>

        <Card title="上游服务地址">
          <Form form={settingsForm} layout="vertical" onFinish={saveSettings} requiredMark={false} style={{ maxWidth: 640 }}>
            <Form.Item
              name="baseUrl"
              label="服务地址 base_url"
              rules={[
                { required: true, message: "请输入服务地址" },
                {
                  validator: (_rule, value: string | undefined) =>
                    !value || /^https?:\/\/.+/.test(value.trim())
                      ? Promise.resolve()
                      : Promise.reject(new Error("必须是合法的 http/https URL")),
                },
              ]}
            >
              <Input placeholder="https://apisweet.com" />
            </Form.Item>
            <Form.Item
              name="queryUrlTemplate"
              label="查询地址模板（可选）"
              extra="留空则按 服务地址 + /v1/draw/result/{taskId} 拼接；模板中需包含 {taskId} 占位符"
              rules={[
                {
                  validator: (_rule, value: string | undefined) =>
                    !value?.trim() || (/^https?:\/\/.+/.test(value.trim()) && value.includes("{taskId}"))
                      ? Promise.resolve()
                      : Promise.reject(new Error("必须是合法 URL 且包含 {taskId} 占位符")),
                },
              ]}
            >
              <Input
                placeholder="https://apisweet.com/v1/draw/result/{taskId}"
                style={{ fontFamily: "ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" }}
              />
            </Form.Item>
            <Button type="primary" htmlType="submit" loading={savingSettings}>
              保存设置
            </Button>
          </Form>
        </Card>
      </div>
    </main>
  );
}

export default function AdminClient({ username }: { username: string }) {
  return (
    <ThemeProvider>
      <AdminInner username={username} />
    </ThemeProvider>
  );
}
