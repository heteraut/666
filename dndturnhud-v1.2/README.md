# DnD Turn Banner

给 VTT MineRPG（D&D Sheets）加一个「回合大字提示」的小客户端 mod。

## 它做什么

监听聊天栏里的回合播报，然后在屏幕正中弹字：

| 聊天里出现的 | 屏幕上显示的 |
|---|---|
| `第 3 轮 —— 正在行动：阿拉贡` | 金色大字 **第 3 轮** + 下方白字 **阿拉贡 的回合** |
| `轮到你了！` | 绿色大字 **轮到你了！** |

英文播报（`Round 3 — turn of ...` / `It's your turn!`）也能识别。

## 配置

编译出来之后，第一次启动游戏会在 `.minecraft/config/` 下生成 `dndturnhud-client.toml`：

```toml
enabled = true            # 总开关
showTurnSubtitle = true   # 大字下面那行「某某 的回合」
announceYourTurn = true   # 轮到自己时弹字
roundFadeIn = 4           # 新的一轮：淡入（tick，20 = 1 秒）
roundStay = 30            # 停留
roundFadeOut = 12         # 淡出
turnFadeIn = 2            # 轮到你自己：淡入
turnStay = 20
turnFadeOut = 10
```

改完存盘，**重启游戏**生效。改错了删掉这个文件会重新生成。

## 编译（用 GitHub，不用装任何东西）

1. 打开 <https://github.com/new>，建一个 **Public** 仓库，名字随便（比如 `dndturnhud`），**不要**勾选任何初始化文件。
2. 进入新仓库，点 **uploading an existing file**（或 `Add file → Upload files`）。
3. 把本项目**文件夹里的所有内容**（包括 `.github` 文件夹）拖进去，点 **Commit changes**。
4. 点上方 **Actions** 标签 → 左侧 **Build Mod** → 等 3~6 分钟变绿。
5. 点进那次运行，页面底部 **Artifacts** → 下载 `dndturnhud-jar.zip`，解压出 `dndturnhud-1.0.0.jar`。
6. 把 jar 丢进 `E:\mc\.minecraft\versions\1.20.1-Forge_47.4.29\mods\`，重启游戏。

> 第一次跑失败的话，点进失败的那一步看红字，把报错发给我。

## 已知局限

- 只对**聊天栏里出现那行播报**才有效。如果模组只在"新的一轮"时播报、换人不播报，那「某某的回合」也只在轮开始时出现。
- 纯客户端 mod，服务器不需要装，也不影响别人。
- 只在 Forge 1.20.1 上验证过（Forge 47.x）。

## 许可

MIT
