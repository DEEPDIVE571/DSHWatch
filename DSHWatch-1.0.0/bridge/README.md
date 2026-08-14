# dsh-lan-bridge — DSH 局域网桥接器

把 DSH Web 服务（默认 `127.0.0.1:3080`）通过 HTTP + WebSocket 安全地暴露到局域网，
供 **DSH Watch** Android App（或手机浏览器）访问。

## 为什么需要它

- DSH 官方**有意禁止** `--host 0.0.0.0`（会把远程代码执行能力暴露给整个网络）。
- DSH 的 `/api` 有 browser-trust 围栏：要求 `Host` 头是 loopback（或显式受信地址）。
  普通非浏览器客户端不携带 `Origin`，只要 `Host` 通过即可放行。
- 因此：桥接器监听 `0.0.0.0:3081`，把请求转发到 `127.0.0.1:3080`，并把
  `Host`/`Origin` 重写为回环地址，从而既实现局域网可达，又通过信任围栏。

## 安全模型

- **Token 门禁**：每个请求（含 WebSocket 升级）必须携带 `X-Dsh-Lan-Token` 请求头，
  或 `?token=` 查询参数（浏览器 WebSocket 无法自定义请求头，查询参数仅供浏览器调试）。
  令牌比较使用常时比较（`crypto.timingSafeEqual`），防止时序侧信道。
- DSH 服务本身仍只监听回环地址，未暴露到网络。
- 若对安全要求更高：先用 Tailscale/WireGuard 建虚拟局域网再桥接。

## 用法

```bash
node dsh-lan-bridge.mjs
```

环境变量：

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `DSH_UPSTREAM` | `http://127.0.0.1:3080` | DSH 服务地址 |
| `DSH_LAN_BIND` | `0.0.0.0` | 监听地址 |
| `DSH_LAN_PORT` | `3081` | 监听端口 |
| `DSH_LAN_TOKEN` | 随机生成并打印 | 访问令牌 |

示例：

```bash
DSH_LAN_TOKEN=my-secret DSH_LAN_PORT=3081 node dsh-lan-bridge.mjs
```

启动后打印局域网地址与 Token，把它们填进 App 的设置页即可。

## Windows 防火墙

首次监听时 Windows 会弹窗询问是否允许，请勾选「专用网络」并允许；
若没弹窗，手动放行：

```powershell
New-NetFirewallRule -DisplayName "dsh-lan-bridge" -Direction Inbound -LocalPort 3081 -Protocol TCP -Action Allow
```

## 验证

```bash
# 无令牌 → 401
curl http://<PC-IP>:3081/api/session.list -X POST -H "Content-Type: application/json" \
  -d '{"type":"client-request","rpcId":"t","method":"session.list","payload":{}}'

# 带令牌 → 200
curl http://<PC-IP>:3081/api/session.list -X POST -H "Content-Type: application/json" \
  -H "X-Dsh-Lan-Token: <TOKEN>" \
  -d '{"type":"client-request","rpcId":"t","method":"session.list","payload":{}}'
```

## 浏览器访问（可选）

手机浏览器直接打开 `http://<PC-IP>:3081` 也能访问 DSH Web UI：
- 首次请求带 `?token=` 或自定义头才能通过门禁；浏览器里可用
  `http://<PC-IP>:3081/?token=<TOKEN>`（页面加载本身无需令牌，只有 /api 需要）。
- 桥接器会把 `Origin` 重写为回环地址，因此浏览器端的同源检查也能通过。
