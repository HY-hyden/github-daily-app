# GitHubDaily 设计文档

日期：2026-12-13  
项目路径：`D:\AndroidProjects\GitHubDaily`  
包名：`com.hongyang.githubdaily`

## 1. 目标

做一个独立于 DailyHot 的 Android 应用，用来每天浏览 GitHub 热门开源软件。

核心目标：

- 每天自动获取 15 个 GitHub 热门项目
- 用“大白话”和“AI 一句话”让普通人快速理解软件用途
- 项目卡片点击后进入独立详情页
- 支持今日、本周、本月榜单
- 支持语言、类型筛选
- 支持历史快照、搜索、收藏、笔记和标签
- 支持跨页面批量选择项目，并生成可直接发给 AI 的下载提示词
- AI 内容在云端预生成，手机端不保存 DeepSeek API Key
- 数据优先保存在本地，断网时可看缓存

## 2. 非目标

第一版不做：

- 不做 GitHub 登录和写操作
- 不在 App 内直接下载或安装软件
- 不做商业订阅和付费墙
- 不修改现有 DailyHot 项目
- 不把用户收藏、笔记和备份上传到服务器
- 不保证 GitHub Search 结果与现实中的 GitHub Trending 页面完全一致

## 3. 产品结构

底部导航：

1. 热榜
2. 历史
3. 收藏
4. 我的

热榜和详情页负责发现与阅读；历史、收藏、笔记负责沉淀；我的页面负责设置、备份和同步状态。

## 4. 数据架构

### 4.1 云端生成

继续扩展现有的私有仓库 `HY-hyden/github-daily-report`：

- 每天 09:00（Asia/Shanghai）运行 GitHub Actions
- 获取 GitHub Search 近 30 天新建高星项目
- 排除用户已经下载过的仓库
- 使用 DeepSeek 生成 15 个项目的结构化中文内容
- 生成邮件并发送 QQ 邮箱
- 同时生成 JSON 快照

### 4.2 公共数据仓库

新建公共仓库：

`HY-hyden/github-daily-data`

目录结构：

```text
latest.json
history/2026-12-13.json
history/2026-12-14.json
```

私有 Actions 仓库通过 `DATA_REPO_TOKEN` 将 JSON 推送到公共数据仓库。公共仓库只包含公开 GitHub 数据和 AI 文案，不包含 QQ 授权码、DeepSeek Key 或用户个人数据。

App 默认从以下地址读取：

```text
https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/latest.json
```

历史快照按日期读取：

```text
https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/history/YYYY-MM-DD.json
```

### 4.3 JSON 模型

```json
{
  "schema_version": 1,
  "date": "2026-12-13",
  "generated_at": "2026-12-13T09:00:00+08:00",
  "source_note": "GitHub Search 近 30 天新建高星项目（备用搜索源）",
  "items": [
    {
      "id": "wrong-nebula/sculta",
      "rank": 1,
      "owner": "wrong-nebula",
      "repo": "sculta",
      "full_name": "wrong-nebula/sculta",
      "url": "https://github.com/wrong-nebula/sculta",
      "stars": 22095,
      "stars_growth": null,
      "language": "Rust",
      "category": "AI工具",
      "plain_summary": "给 AI 助手使用的小型 3D 建模引擎，可以理解成简化版 Blender。",
      "ai_one_liner": "适合研究 AI 自动建模的人，但普通用户不能直接上手。",
      "what_it_is": "面向 AI Agent 的纯 Rust 3D 建模引擎。",
      "problem": "让 AI 能通过命令行和 MCP 接口操作 3D 建模能力。",
      "use_cases": ["AI 自动生成产品模型", "游戏道具草模", "自动化建模流程"],
      "audience": "AI 工具开发者、3D 自动化开发者",
      "ordinary_user_usage": "不适合普通用户直接使用，需要开发环境。",
      "platforms": ["Windows", "macOS", "Linux"],
      "prerequisites": ["命令行", "开发环境", "可选 MCP 客户端"],
      "difficulty": "困难",
      "highlights": ["体积小", "支持 B-rep 建模", "支持 CLI 和 MCP Server"],
      "risks": ["项目较新", "生态和教程可能不完善", "结果需要专业人员检查"],
      "readme_excerpt": "README 摘要，最多 2000 字符"
    }
  ]
}
```

`stars_growth` 第一版允许为 `null`。当数据库已有前一快照时，App 使用两次快照的 Star 差值计算今日或本周增长。

## 5. 页面设计

### 5.1 热榜首页

顶部：

- 标题“GitHub 日报”
- 当前日期
- 搜索按钮
- 设置按钮

榜单切换：

- 今日
- 本周
- 本月

筛选：

- 类型：全部、AI、开发、系统、手机、影音、效率
- 语言下拉框

项目卡片：

```text
#5  Wireless-Device-Battery-Monitor    ★7.3k  +382
【大白话】Windows 任务栏查看无线外设电量。
【AI一句话】不想装厂商全家桶的人，这个很实用。
[普通可用] [简单]                      收藏   详情 >
```

卡片要求：

- 固定四行结构
- 大白话最多两行
- AI 一句话最多一行
- 只显示两个标签：普通可用性和上手难度
- 卡片点击进入详情页
- 长按进入多选模式
- 返回热榜时保留滚动位置

### 5.2 项目详情页

顶部：

- 返回
- 仓库名
- 收藏
- 分享

项目头部：

- 排名
- 当前 Star
- 语言
- 平台
- 普通可用性
- 上手难度

正文区块：

1. 大白话
2. AI 一句话
3. 它是干什么的
4. 解决什么问题
5. 普通人什么时候会用到
6. 普通人能不能直接用
7. 前置条件
8. 核心亮点
9. 限制和风险
10. README 摘要

底部操作：

- 收藏
- 写笔记
- 复制链接
- 打开 GitHub

详情内容从 Room 读取，不等待 AI 实时生成。

### 5.3 历史页

- 按日期倒序展示快照
- 点击日期查看当天 15 个项目
- 跨历史搜索项目名称、描述和大白话
- 相同仓库在多个日期出现时合并展示上榜次数、最近日期和最高排名

### 5.4 收藏页

- 展示已收藏项目
- 按语言、类型、标签筛选
- 点击进入详情
- 支持取消收藏

### 5.5 笔记页

- 每个项目一条可编辑感想
- 支持标签、标签筛选、随机回顾
- 支持 Markdown 导出
- 笔记进入本地 ZIP 备份

### 5.6 我的

- 关注关键词
- 主题：跟随系统 / 浅色 / 深色
- 数据同步状态和最近更新时间
- 手动刷新
- ZIP 备份与恢复
- 可选备份密码

## 6. 批量选择与下载提示词

### 6.1 选择模式

- 长按任意卡片进入多选
- 卡片左侧出现复选框
- 可以跨热榜、历史、收藏累计选择
- 选中状态在当前批次内保持
- 底部固定栏显示“已选 N 项”
- 支持全选当前列表、清空选择、退出多选

### 6.2 操作

- 复制 GitHub 地址
- 生成下载提示词
- 导出 Markdown
- 取消选择

### 6.3 提示词预览页

每个已选项目显示：

- 软件名称
- GitHub 地址
- 软件作用
- 软件类型
- 下载偏好
- 删除按钮

默认下载偏好：

- Windows 项目：Windows x64 安装版优先
- Android 项目：Android arm64 APK 优先
- 没有 Release：下载源码
- 可手动切换安装版、便携版、源码

### 6.4 提示词模板

```text
请帮我下载以下 GitHub 开源软件，并保存到 E:\工具。

下载列表：

1. 软件名称
   地址：GitHub 链接
   作用：该软件是干什么的
   类型：AI工具 / 系统工具 / 影音下载 / 手机工具
   下载偏好：Windows x64 安装版 / Android arm64 APK / 源码

下载要求：
- 优先官方 GitHub Releases
- 已下载且 SHA256 一致的工具跳过
- 不执行安装包
- 每个软件建立独立目录
- 每个目录写入说明.txt，包含软件作用、版本、来源链接
- 按现有分类整理
- 完成后更新 00_索引
```

## 7. 本地数据库

Room 表：

- `snapshots`：快照日期、生成时间、来源说明、原始 JSON
- `projects`：项目基础信息和 AI 文案
- `snapshot_items`：快照与项目的排序、Star、增长
- `favorites`：收藏时间
- `notes`：感想、标签、更新时间
- `tags`：标签定义
- `settings`：主题、关注关键词、上次同步时间

约束：

- 项目以 `full_name` 作为稳定唯一键
- 同一天重复同步时执行 upsert
- Room schema 必须提供迁移策略
- 删除旧快照不自动删除收藏和笔记

## 8. 同步与错误处理

- 每天启动时尝试同步 `latest.json`
- 支持手动刷新
- 网络失败时显示缓存数据和上次更新时间
- JSON 格式错误时不覆盖旧数据
- 数据超过 48 小时未更新时显示“数据可能过期”
- 新快照到达后发送本地通知
- 同步任务使用 WorkManager，失败时按指数退避重试

## 9. 隐私与安全

- App 不保存 DeepSeek 或 GitHub Token
- App 不上传收藏、笔记和标签
- 公共数据仓库不包含任何用户私密信息
- 备份默认保存在本地
- 可选密码加密使用成熟加密库，不自定义密码算法

## 10. 测试策略

单元测试：

- JSON 解析和 schema 校验
- Star 增长计算
- 多选状态
- 提示词生成器
- 历史合并和搜索
- 备份序列化

Compose UI 测试：

- 热榜切换
- 卡片进入详情
- 返回保留滚动位置
- 长按进入多选
- 跨页面累计选择
- 提示词预览和复制

手动测试：

- 断网启动
- 数据过期提示
- 新快照通知
- 收藏和笔记在重启后保留
- ZIP 备份和恢复

## 11. 实施阶段

1. 创建 Android 项目和基础导航
2. 完成云端 JSON 生成和公共数据仓库
3. 完成 Room 数据层和同步
4. 完成热榜首页和详情页
5. 完成历史、收藏、笔记
6. 完成批量选择和提示词生成
7. 完成备份、设置和通知
8. 运行测试并生成 Release APK

## 12. 验收标准

- 每天能获取并展示 15 个项目
- 每张卡片具有排名、Star、增长、大白话、AI 一句话、可用性和难度
- 卡片进入独立详情页，返回后恢复原滚动位置
- 跨热榜、历史、收藏累计选择至少 20 个项目
- 生成的提示词包含每个软件的作用、地址、类型和下载偏好
- 提示词可以复制和导出
- 断网时仍可浏览已缓存内容
- 收藏、笔记和标签进入备份并可恢复
- App 不包含任何 AI 或 GitHub 私密密钥

## 13. 云端数据发布与网站统一

### 13.1 唯一数据源

云端日报生成一份 `latest.json`，QQ 邮箱、网站和 Android App 都以这份 JSON 为唯一数据源，避免出现三份不同的榜单。

私有仓库 `HY-hyden/github-daily-report` 负责：

- 获取 GitHub 数据
- 调用 DeepSeek 生成中文解释
- 生成 HTML 邮件
- 生成 `latest.json`
- 生成 `history/YYYY-MM-DD.json`

公开仓库 `HY-hyden/github-daily-data` 只保存公开数据：

```text
latest.json
history/2026-12-13.json
history/2026-12-14.json
```

公开仓库不包含：

- QQ 邮箱授权码
- DeepSeek API Key
- 用户笔记、收藏和标签
- 任何个人隐私数据

### 13.2 发布方式

私有仓库的 GitHub Actions 通过只写部署密钥把 JSON 推送到公开数据仓库。部署密钥只允许写入 `github-daily-data`，不能访问其他仓库。

### 13.3 网站日报页

本地网站新增“日报”页面，读取：

```text
https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/latest.json
```

日报页展示与 QQ 邮件完全相同的 15 个项目。原有 GitHub Trending 看板继续保留，用于自主筛选和探索。

### 13.4 刷新规则

- 每天 09:00 生成一份新快照
- 当天多次刷新只读取同一份快照，不随机换榜
- 第二天生成新快照后才更新 15 个项目
- 历史快照按日期保留
- 第一版不提供“换一批”功能，避免 AI 成本和榜单不稳定
- 断网或接口失败时显示缓存数据和上次更新时间
- 新 JSON 格式错误时不覆盖旧缓存

### 13.5 App 同步

Android App 使用 WorkManager 每天检查 `latest.json`：

- 有新日期则写入 Room
- 没有新日期则保留当前 15 个项目
- 同步失败不清空旧数据
- 超过 48 小时未更新时显示“数据可能过期”
- 新快照到达后发送本地通知

### 13.6 验收补充

- 同一天的 QQ 邮件、网站日报页和 App 显示同一批 15 个项目
- 网站和 App 都能看到相同的日期和来源说明
- 电脑关机时 QQ 邮件仍由 GitHub Actions 发送
- 公开数据仓库中不存在任何密钥或个人数据

## 14. 最终交付范围更新（2026-12-13）

最终交付只保留 Android App `GitHubDaily`。

- 网站日报页不再是交付目标。
- QQ 邮箱日报不再是最终交付目标。
- GitHub Actions 云端任务继续保留，只负责生成并发布公开的 `latest.json` 和历史快照。
- Android App 读取 `latest.json`，在本地 Room 中缓存。
- AI 总结继续在云端生成，手机端不保存 DeepSeek API Key。
- 在 Android App 完成并通过测试前，QQ 邮件可以临时保留作为备用；App 发布后停用。
- 现有网站看板作为过渡工具保留，不再继续开发日报页面。
