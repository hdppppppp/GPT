/** @type {import('next').NextConfig} */
const nextConfig = {
  // better-sqlite3 是原生模块，禁止 Next 打包，直接以 Node 模块加载
  serverExternalPackages: ["better-sqlite3"],
};

export default nextConfig;
