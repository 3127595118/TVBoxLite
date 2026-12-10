# TVBox Lite

极简 TVBox 客户端。走 **TVBox 标准内容协议**，暗色卡片式 UI，带 VIP 云端验证。

## 功能

| 模块 | 内容 |
|---|---|
| 源列表 | 自动过滤 Spider 源，只显示可用的 API 源 |
| 首页 | 分类胶囊 + 海报网格 + 分页加载 |
| 详情 | 信息 / 多线路切换 / 选集 / 收藏 |
| 播放 | ExoPlayer，支持 m3u8/mp4、画面比例、倍速、跳过片头 |
| 搜索 | 跨源并发搜索（VIP 全源，免费版单源） |
| 收藏 | 本地收藏 + 观看记录 |
| 设置 | 多配置管理、播放器偏好 |
| VIP | 卡密兑换、云端状态校验、权益解锁 |

## 站点支持

| 类型 | 说明 | 支持 |
|---|---|---|
| 0 / 1 / 4 | 纯 HTTP API（`?ac=videolist`） | ✅ |
| 3 | Spider，需执行 JAR | ❌ 自动隐藏 |

## VIP 机制

服务端接口（已部署在 `bus.fddei.eu.cc`）：

```text
GET /api/vip/redeem?key=VK-xxx   -> {ok, token, expire, days}
GET /api/vip/status?token=xxx    -> {ok, vip, expire, daysLeft}
```

管理员生成卡密：

```text
GET /api/admin/vip/gen?n=5&days=30
GET /api/admin/vip/list
```

免费 vs VIP：

| 能力 | 免费 | VIP |
|---|---|---|
| 搜索范围 | 第一个源 | 全部源 |
| 配置数量 | 1 个 | 20 个 |
| 收藏/记录 | 本地 | 本地 |
| 播放 | 完整 | 完整 |

## 构建

推送代码后 GitHub Actions 自动构建：**Actions → Artifacts → TVBoxLite-debug**。

打 tag 自动发 Release：

```bash
git tag v1.0.0
git push origin v1.0.0
```

## 协议参考

```text
首页   {api}?filter=true          -> class[] / filters{}
分类   {api}?ac=videolist&t=&pg=  -> list[] / page / pagecount
详情   {api}?ac=videolist&ids=    -> list[]
搜索   {api}?wd=                  -> list[]
```

`vod_play_from` 用 `$$$` 分线路，`vod_play_url` 用 `#` 分集、`$` 分名称与地址。
