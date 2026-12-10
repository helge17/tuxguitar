# TuxGuitar 打印增强插件（tuxguitar-print-advanced）

给 TuxGuitar 2.x 增加“打印增强”：可配置页边距、页眉/页脚模板、页码、水印、每页多轨排版。
不新增菜单项，而是**替换内置的 `action.file.print` / `action.file.print-preview`**，所以原有的
「文件 → 打印」「文件 → 打印预览」、工具栏按钮和快捷键 Ctrl+P / Ctrl+Shift+P 会自动走增强实现。

## 已安装位置

- 插件 jar：`C:\Program Files\tuxguitar\lib\tuxguitar-print-advanced.jar`（已安装，55125 字节版本，含“始终打印当前文档”与“换谱恢复默认设置”修复）
- 生效方式：完全退出 TuxGuitar 后重新启动（单实例模式，必须全部退出）
- 卸载：删除上面那个 jar 即可，其他文件不受影响

## 使用

1. 启动 TuxGuitar，按 `Ctrl+P`（打印）或 `Ctrl+Shift+P`（打印预览）。
2. 第一个弹窗是增强设置：音轨/小节范围/缩放/显示项，右侧是“版面”和“页眉/页脚”。
3. 确定后，打印走系统打印机选择框；预览直接出“打印预览”窗口（含页码输入、上一页/下一页）。

## 增强项

| 设置 | 说明 |
| --- | --- |
| 上/下/左/右边距 | 单位约等于 1/100 英寸（与原版一致），默认 10 |
| 页码起始值 | 从第几页开始编号，默认 1 |
| 每轨另起一页 | 默认开；关闭后同页继续排下一轨（省纸） |
| 打印曲目信息 | 原版那块“曲名/作者/版权”信息块，默认开；排到页眉**下方**，不会与自定义页眉重叠 |
| 打印音轨名 | 是否在曲目信息块里打印 `音轨 xxx` 一行，默认开 |
| 打印调弦 | 是否打印 `调弦: EADGBe` 一行，默认开 |
| 页眉 | **自定义行数**（最多 5 行），每行独立：启用开关、文本、左/中/右对齐、字体、字号（4–40）、加粗 |
| 页眉设计… | 点这个按钮弹出“页眉逐行设计”表格，5 行一次性配好；确定后主对话框显示“当前页眉行数：N 行” |
| 页眉样式 | 只剩整体参数：水平偏移、垂直偏移、行距（逐行字体字号在“页眉设计”里） |
| 页脚 | 各一段模板（左/中/右），可留空 |
| 水印 | 文字、透明度 %（0 关闭）、字号；平铺在页面内容区 |
| 占位符 | `%{page}` `%{pages}` `%{title}` `%{artist}` `%{album}` `%{author}` `%{copyright}` `%{transcriber}` `%{track}`，页眉页脚水印都支持 |

页眉默认只有第 1 行启用：`%{title}` 居中 14pt 加粗；第 2 行左、第 3 行右留空待填。

注意：`UIPainter` 没有旋转 API，所以水印是**水平平铺**，不能斜排 45°。

## 配置持久化

`%APPDATA%\tuxguitar\config\plugins\tuxguitar-print-advanced.cfg`

键名以 `print.` 开头：

- 页眉逐行：`print.header.line.1..5.enabled` / `.text` / `.align`（0 左 1 中 2 右）/ `.font` / `.font.size` / `.font.bold`
- 页眉整体：`print.header.offset.x`、`print.header.offset.y`、`print.header.line.spacing`
- 其他：`print.margin.*`、`print.footer.*`、`print.title.block`、`print.title.track.name`、`print.title.tuning`、`print.page.*`、`print.watermark.*`
- 旧版键 `print.header.left/center/right`、`print.header.font*` 仅用于**旧配置自动迁移**（读到旧键且没有新行键时，自动生成第 1/2/3 行）

删除该文件即恢复默认值。

## 插件开关

`%APPDATA%\tuxguitar\config\tuxguitar-plugin-settings.cfg` 中的
`tuxguitar-print-advanced.enabled=false` 可关闭插件（关闭后回到原版打印）。

## 源码

`TuxGuitar-print-advanced-source/`（与上游 master 同级的 maven 模块，可直接放进 `desktop/` 参与构建）：

```
src/app/tuxguitar/print/advanced/
  PrintAdvancedPlugin.java         TGPlugin 入口，connect 时覆盖两个打印 action，disconnect 时还原
  PrintAdvancedAction.java         打印/预览 action，两段式重入（先设置对话框，再打印机选择/预览）
  PrintAdvancedDialog.java         增强设置对话框（含“页眉设计…”按钮、音轨名/调弦开关）
  PrintAdvancedHeaderDialog.java   页眉逐行设计子对话框（5 行表格）
  PrintAdvancedHandler.java        对话框回调
  PrintAdvancedSettings.java       配置键读写 + HeaderLine 行模型 + 旧配置迁移
  PrintAdvancedLayout.java         增强排版：两遍渲染（先数页数再画）、逐行页眉（每行独立字体/字号/对齐）、页脚、页码、水印、多轨同页
share/
  META-INF/tuxguitar-print-advanced.info
  META-INF/services/app.tuxguitar.util.plugin.TGPlugin
  lang/messages.properties, lang/messages_zh_CN.properties
pom.xml
```

重新编译（Windows，需 JDK 21）：

```
javac -encoding UTF-8 -d target\classes -cp "C:\Program Files\tuxguitar\lib\tuxguitar.jar;C:\Program Files\tuxguitar\lib\tuxguitar-lib.jar;C:\Program Files\tuxguitar\lib\tuxguitar-ui-toolkit.jar;C:\Program Files\tuxguitar\lib\tuxguitar-editor-utils.jar" src\app\tuxguitar\print\advanced\*.java
```

然后把 `target\classes` + `share` 里的 `META-INF`、`lang` 打包成 jar，替换 Program Files 里那个（需管理员权限，且 TuxGuitar 必须已退出）。

## 修复记录：换谱后打印设置沿用上一次

2026-12-04 第二版（55125 字节）：**打印设置改为“跟谱子走”**。

- 新增配置键 `print.last.song`，保存上一次确定打印时那张谱子的标识：
  已保存的文件用 `uri:<文件 URI>`，未保存的新谱用 `song:<曲名>#<对象哈希>`（所以每次新建的空白谱都算不同谱）。
- 新增 `PrintAdvancedSettings.loadForCurrentDocument(context)`：打开打印设置窗口时，**只有当前谱子与 `print.last.song` 一致才回读上次的值；不一致就整屏恢复内置默认值**（边距 10、页眉只剩第 1 行 `%{title}` 居中 14pt 加粗、页脚 `%{page} / %{pages}`、无水印、页码从 1、每轨另起一页、打印曲目信息/音轨名/调弦 全开、缩放 100）。
- 点“确定”时把当前谱子标识写回 `print.last.song`，所以同一张谱子反复打印仍会记住上次的设置；换一张谱子就自动回到默认值。
- 想彻底回到出厂默认：删掉 cfg 里的 `print.last.song` 一行，或直接删整个 cfg。

调试开关打开时，控制台会多一行 `[print-advanced] settings reset to defaults: current='...' stored='...'` 来确认这次是否触发了重置。

## 修复记录：打开新乐谱却打印上一张

2026-12-04 版（54146 字节）针对“切换乐谱后打印仍出上一张”做了四处结构性修正，全部在 `PrintAdvancedAction.java`：

1. **每次执行都重新解析当前文档**：新增 `refreshDocument(context)`，在动作入口从 `TGDocumentManager.getInstance()` 读取**实时**的 `getSong()`，覆盖掉 action context 里可能残留的 `ATTRIBUTE_SONG` 快照，并把文档自己的 `getSongManager()` 写回 `ATTRIBUTE_SONG_MANAGER`。
2. **打印/预览改用当前 song 与文档的 songManager**：`processPrint` / `processPreview` 一律 `refreshDocument(...)` 取歌，songManager 优先用文档的（取不到才 new），不再用新建的 `TGSongManager`。
3. **设置对话框确定后换一个全新 action context**：新增 `createNextContext(previous)`，用 `TGActionManager.createActionContext()` 造干净上下文再执行第二阶段，避免沿用上一张乐谱的上下文快照（原实现是同一个 context 跨三个阶段复用）。
4. **打印机句柄失效自动重选**：若 `ATTRIBUTE_PRINTER` 已被 dispose（上一单打印结束会释放），置空并重新走打印机选择。

调试观察：`-Dtuxguitar.print.advanced.debug=true` 启动后，每次打印会打印一行
`[print-advanced] song: current='<当前曲名>'#<id> context='<上下文曲名>'#<id>`；
若 `current` 与 `context` 不一致，说明确实取到了陈旧上下文（本修复会强制纠正）。

## 已知限制

- 只在 **SWT**（Windows 版）上验证过。JavaFX 版理论上可用，Qt 版本身 `getBounds()` 未实现，打印不可用（原版同样不可用）。
- “打印机选择”这一步复用原版 `TGPrinterChooserDialogController`，未改动。
- 页眉行数上限固定为 5 行（布局与配置键都已按 5 行预留）。
- 调试开关：`-Dtuxguitar.print.advanced.debug=true` 启动时，插件连接成功会在控制台打印一行日志。
