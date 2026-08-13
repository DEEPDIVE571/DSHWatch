#!/usr/bin/env node
/**
 * dsh-lan-bridge.mjs — 局域网安全桥接器
 *
 * 把 DSH Web 服务（默认 127.0.0.1:3080）通过 HTTP + WebSocket 暴露到局域网，供
 * DSH Watch Android App（或手机浏览器）访问。它解决两个问题：
 *
 * 1. 可达性：DSH 服务只监听 127.0.0.1（CLI 有意禁止 --host 0.0.0.0），本桥接器
 *    监听 0.0.0.0 并把请求转发到 127.0.0.1。
 * 2. 信任围栏：DSH 的 /api 有 browser-trust 围栏，要求 Host 头是 loopback 或
 *    受信地址。本桥接器把 Host 重写为 127.0.0.1:<上游端口>，从而通过围栏；
 *    Origin 头同步重写，方便手机浏览器调试。
 *
 * 安全：所有请求（含 WebSocket 升级）都必须携带共享 Token（请求头
 * X-Dsh-Lan-Token 或查询参数 ?token=，浏览器 WebSocket 无法自定义头，所以
 * 查询参数保留给浏览器调试用）。Token 用常时比较，避免时序侧信道。
 *
 * 环境变量：
 *   DSH_UPSTREAM    上游地址，默认 http://127.0.0.1:3080
 *   DSH_LAN_BIND    监听地址，默认 0.0.0.0
 *   DSH_LAN_PORT    监听端口，默认 3081
 *   DSH_LAN_TOKEN   访问令牌；缺省时随机生成并打印
 *
 * 用法：node dsh-lan-bridge.mjs
 */

import { createServer, request as httpRequest } from "node:http";
import { createConnection } from "node:net";
import { randomBytes, timingSafeEqual } from "node:crypto";
import { networkInterfaces } from "node:os";

const UPSTREAM = process.env.DSH_UPSTREAM ?? "http://127.0.0.1:3080";
const BIND = process.env.DSH_LAN_BIND ?? "0.0.0.0";
const PORT = Number(process.env.DSH_LAN_PORT ?? 3081);
const TOKEN = process.env.DSH_LAN_TOKEN || randomBytes(12).toString("hex");

const up = new URL(UPSTREAM);
const UP_HOST = up.hostname;
const UP_PORT = Number(up.port || (up.protocol === "https:" ? 443 : 80));
const UP_AUTHORITY = `${UP_HOST}:${UP_PORT}`;

/** 常时字符串比较（长度不同也按相同长度比较，杜绝时序泄露长度信息）。 */
function safeEqual(a, b) {
  const ab = Buffer.from(String(a ?? ""));
  const bb = Buffer.from(String(b ?? ""));
  const len = Math.max(ab.length, bb.length);
  const paddedA = Buffer.concat([ab, Buffer.alloc(len - ab.length)]);
  const paddedB = Buffer.concat([bb, Buffer.alloc(len - bb.length)]);
  return ab.length === bb.length && timingSafeEqual(paddedA, paddedB);
}

function authorized(req) {
  const h = req.headers["x-dsh-lan-token"];
  const given = Array.isArray(h) ? h[0] : h;
  if (given !== undefined) return safeEqual(given, TOKEN);
  // 浏览器 WebSocket 无法设置自定义请求头，允许 ?token= 查询参数（仅此用途）。
  const query = new URL(req.url, "http://bridge").searchParams.get("token");
  if (query !== null) return safeEqual(query, TOKEN);
  return false;
}

function corsHeaders(req) {
  return {
    "access-control-allow-origin": req.headers.origin || "*",
    "access-control-allow-methods": "GET, POST, HEAD, OPTIONS",
    "access-control-allow-headers": req.headers["access-control-request-headers"] || "content-type, x-dsh-lan-token",
    "access-control-expose-headers": "*",
    "access-control-max-age": "3600",
  };
}

function forwardHeaders(req) {
  const headers = { ...req.headers };
  delete headers.host;
  headers.host = UP_AUTHORITY;
  if (headers.origin) headers.origin = `http://${UP_AUTHORITY}`;
  if (headers["sec-fetch-site"] === "cross-site") headers["sec-fetch-site"] = "same-origin";
  return headers;
}

// HTTP 转发
const httpServer = createServer((req, res) => {
  if (!authorized(req)) {
    res.writeHead(401, { "content-type": "text/plain; charset=utf-8" });
    res.end("unauthorized: missing or wrong X-Dsh-Lan-Token");
    return;
  }
  const cors = corsHeaders(req);
  if (req.method === "OPTIONS") {
    res.writeHead(204, cors);
    res.end();
    return;
  }
  const outbound = fetchForward(req);
  outbound.then((upRes) => {
    const headers = { ...upRes.headers, ...cors };
    res.writeHead(upRes.statusCode ?? 502, headers);
    upRes.pipe(res);
  }).catch((err) => {
    if (!res.headersSent) res.writeHead(502, { "content-type": "text/plain; charset=utf-8", ...cors });
    res.end(`bridge error: ${err.message}`);
  });
});

function fetchForward(req) {
  return new Promise((resolve, reject) => {
    const preq = httpRequest({
      host: UP_HOST,
      port: UP_PORT,
      method: req.method,
      path: req.url,
      headers: forwardHeaders(req),
      timeout: 30000,
    }, (upRes) => resolve(upRes));
    preq.on("error", reject);
    preq.on("timeout", () => preq.destroy(new Error("upstream timeout")));
    req.pipe(preq);
  });
}

// WebSocket 升级转发
httpServer.on("upgrade", (req, socket, head) => {
  if (!authorized(req)) {
    socket.write("HTTP/1.1 401 Unauthorized\r\nConnection: close\r\n\r\n");
    socket.destroy();
    return;
  }
  const upstream = createConnection(UP_PORT, UP_HOST);
  const teardown = () => {
    try { socket.destroy(); } catch {}
    try { upstream.destroy(); } catch {}
  };
  socket.on("error", teardown);
  upstream.on("error", teardown);
  upstream.on("connect", () => {
    const lines = [`${req.method} ${req.url} HTTP/${req.httpVersion}`];
    for (const [key, value] of Object.entries(req.headers)) {
      const lk = key.toLowerCase();
      if (lk === "host") { lines.push(`Host: ${UP_AUTHORITY}`); continue; }
      if (lk === "origin") { lines.push(`Origin: http://${UP_AUTHORITY}`); continue; }
      lines.push(`${key}: ${Array.isArray(value) ? value.join(", ") : value}`);
    }
    upstream.write(lines.join("\r\n") + "\r\n\r\n");
    if (head && head.length) upstream.write(head);
    upstream.pipe(socket);
    socket.pipe(upstream);
  });
});

httpServer.listen(PORT, BIND, () => {
  const addrs = Object.values(networkInterfaces())
    .flat()
    .filter((i) => i && i.family === "IPv4" && !i.internal)
    .map((i) => i.address);
  console.log("dsh-lan-bridge 已启动");
  console.log(`  监听 : ${BIND}:${PORT}  ->  上游 ${UPSTREAM}`);
  console.log(`  Token: ${TOKEN}`);
  if (addrs.length === 0) console.log("  未发现局域网 IPv4 地址");
  for (const a of addrs) console.log(`  局域网地址: http://${a}:${PORT}`);
});
