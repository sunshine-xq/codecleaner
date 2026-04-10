# Code Cleaner

A code cleaning plugin for IntelliJ IDEA.

## Features

- **Clean Commented Code** - Remove `// int x = 5;` style commented-out code
- **Clean Empty Lines** - Merge excessive blank lines
- **Clean Unused Imports** - Remove unused import statements
- **Clean Unused Variables** - Remove unreferenced local variables
- **Clean Comment Blocks** - Remove `/* ... */` comments (preserves Javadoc)
- **Comment Age Filter** - Only remove comments older than N days (via Git blame, non-Git projects skip this check)

## Installation

1. Open `File > Settings > Plugins`
2. Search `Code Cleaner`
3. Click `Install` and restart

## Usage

### Shortcuts

| Shortcut | Action |
|----------|--------|
| `Ctrl + Alt + K` | Clean Code (run all enabled cleanings) |

Shortcuts can be customized in `File > Settings > Keymap`, search for `Code Cleaner`.

### Clean All

Press `Ctrl + Alt + K` or go to `Edit > Code Cleaner > Clean Code`.

Runs all enabled cleanings at once and shows results in a notification.

### Clean Individual

Right-click in editor > `Code Cleaner`:

```
Code Cleaner
  ├── Clean Code              ← Clean all (Ctrl+Alt+K)
  ├── ─────────────
  ├── Clean Commented Code    ← Commented-out code only
  ├── Clean Empty Lines       ← Excessive blank lines only
  ├── Clean Unused Imports    ← Unused imports only
  ├── Clean Unused Variables  ← Unused variables only
  └── Clean Comment Blocks    ← Block comments only
```

## Settings

`File > Settings > Tools > Code Cleaner`

| Option | Description | Default |
|--------|-------------|---------|
| Clean commented-out code | Remove single-line commented code | On |
| Clean excessive empty lines | Merge consecutive blank lines | On |
| Clean unused imports | Remove unused imports | On |
| Clean unused local variables | Remove unreferenced variables | On |
| Clean block comments | Remove `/* ... */` (keeps Javadoc) | Off |
| Max consecutive empty lines | Max blank lines to keep | 1 |
| Comment age threshold | Only remove comments older than N days | No limit |

Age filter options: No limit / 1 day / 3 days / 5 days / 7 days / 14 days / 30 days / 90 days

Changes take effect immediately.

---

# Code Cleaner 使用说明

IntelliJ IDEA 代码清理插件。

## 功能

- **清理注释代码** - 删除 `// int x = 5;` 等被注释掉的代码
- **清理空行** - 合并多余空行
- **清理未使用 import** - 移除未使用的 import 语句
- **清理无用变量** - 删除未被引用的局部变量
- **清理注释代码块** - 删除 `/* ... */` 块注释（保留 Javadoc）
- **注释时间过滤** - 仅清理超过指定天数的注释（基于 Git blame，非 Git 项目不判断）

## 安装

1. 打开 `File > Settings > Plugins`
2. 搜索 `Code Cleaner`
3. 点击 `Install` 并重启

## 使用方式

### 快捷键

| 快捷键 | 功能 |
|--------|------|
| `Ctrl + Alt + K` | Clean Code（一键清理所有已启用项） |

快捷键可在 `File > Settings > Keymap` 中搜索 `Code Cleaner` 自定义。

### 一键清理

快捷键 `Ctrl + Alt + K`，或菜单 `Edit > Code Cleaner > Clean Code`

根据设置执行所有已启用的清理，右下角通知显示结果。

### 单项清理

编辑器右键 > `Code Cleaner`：

```
Code Cleaner
  ├── Clean Code              ← 一键清理 (Ctrl+Alt+K)
  ├── ─────────────
  ├── Clean Commented Code    ← 仅清理注释代码
  ├── Clean Empty Lines       ← 仅清理空行
  ├── Clean Unused Imports    ← 仅清理未使用 import
  ├── Clean Unused Variables  ← 仅清理无用变量
  └── Clean Comment Blocks    ← 仅清理注释代码块
```

## 配置

`File > Settings > Tools > Code Cleaner`

| 选项 | 说明 | 默认 |
|------|------|------|
| Clean commented-out code | 删除单行注释代码 | 开启 |
| Clean excessive empty lines | 合并连续空行 | 开启 |
| Clean unused imports | 移除未使用 import | 开启 |
| Clean unused local variables | 删除无引用变量 | 开启 |
| Clean block comments | 删除 `/* ... */`（保留 Javadoc） | 关闭 |
| Max consecutive empty lines | 最大保留空行数 | 1 |
| Comment age threshold | 仅清理超过 N 天的注释 | 不限制 |

时间过滤可选：不限制 / 1天 / 3天 / 5天 / 7天 / 14天 / 30天 / 90天

修改后立即生效。
