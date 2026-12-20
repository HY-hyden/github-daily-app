# GitHubDaily

每天自动整理 GitHub 最近 30 天新出现的热门开源项目，并用普通人能看懂的中文解释每个软件是做什么的。

<img src="docs/screenshots/home.jpg" width="300" alt="GitHubDaily 首页">

[查看完整首页长截图](docs/screenshots/full/home-full.jpg)

## 下载

前往 [GitHub Releases](https://github.com/HY-hyden/github-daily-app/releases/latest) 下载最新 APK。

- 系统要求：Android 8.0 及以上
- 当前为侧载测试版，不通过应用商店分发
- 无需账号
- 收藏、笔记和设置只保存在本机
- 可以查看今日、新增、本周、本月榜，以及最近 30 天历史榜

## 功能

- **每日热榜**：每天展示 30 个近期热门 GitHub 开源项目
- **新增榜**：自动对比昨天，单独展示今天新上榜的项目
- **本周 / 本月榜**：分别展示最多 50 / 100 个项目
- **AI 大白话**：用生活化语言说明项目像什么、能做什么
- **AI 一句话**：快速判断项目最值得关注的价值
- **详细解读**：使用场景、前置条件、亮点和限制
- **历史榜**：按日期查看过去 30 天的每日榜单
- **收藏与笔记**：保存感兴趣的项目并记录自己的想法
- **批量选择**：选择多个项目并生成下载提示词
- **浅色 / 深色主题**：跟随系统或手动切换

## 界面预览

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/history.jpg" width="240" alt="历史榜"><br>
      <b>历史榜</b><br>
      最近 30 天每日快照，可搜索整个历史项目库
    </td>
    <td align="center" width="50%">
      <a href="docs/screenshots/full/detail-full.jpg">
        <img src="docs/screenshots/detail.jpg" width="240" alt="项目详情">
      </a><br>
      <b>项目详情</b><br>
      大白话、AI 一句话、GitHub 描述与完整解读
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/notes.jpg" width="240" alt="我的笔记"><br>
      <b>我的笔记</b><br>
      记录想法并关联到具体开源项目
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/batch-select.jpg" width="240" alt="批量选择"><br>
      <b>批量选择</b><br>
      勾选多个项目，一键生成下载提示词
    </td>
  </tr>
</table>

## 排名方式

当前榜单的候选范围是 GitHub 最近 30 天新建、Star 超过 100 的开源项目，并按当前总 Star 排序取前 30 个。

因此它代表“近期新建项目中总 Star 较高”，不是当天新增 Star 最多的项目。一个项目最多会在候选范围内出现约 30 天。历史回填快照会保留最多 50 个项目，用于计算本周榜和本月榜。

## 数据来源

- App 数据仓库：[HY-hyden/github-daily-data](https://github.com/HY-hyden/github-daily-data)
- 今日数据：[latest.json](https://cdn.jsdelivr.net/gh/HY-hyden/github-daily-data@main/latest.json)
- 历史索引：[history-v3/index.json](https://cdn.jsdelivr.net/gh/HY-hyden/github-daily-data@main/history-v3/index.json)

数据每天由 GitHub Actions 自动生成并通过 jsDelivr 分发。App 不要求用户自己部署数据库。

## 隐私

- 不需要注册或登录
- 不上传收藏和笔记
- 本地备份由用户主动导出
- App 只读取公开榜单数据

## 本地构建

需要 JDK 17 和 Android SDK 35。

```bash
git clone https://github.com/HY-hyden/github-daily-app.git
cd github-daily-app
./gradlew assembleDebug
```

Windows：

```powershell
.\gradlew.bat assembleDebug
```

## 技术栈

- Kotlin
- Jetpack Compose
- Room
- Hilt
- WorkManager
- OkHttp
- kotlinx.serialization

## 说明

榜单和 AI 解读仅用于帮助了解项目，不代表安全审计或安装建议。下载和运行第三方软件前，请查看项目的官方 Releases、许可证、Issue 和风险说明。
