# Landing 参考站分析（Attio / incident.io / Wix）

采集时间：2026-11-03。方式：无头 Chrome 1440px 截图 + 页面文本提取。
截图：`attio-hero.png` / `attio-full.png` / `incident-hero.png` / `incident-full.png` / `wix-hero.png` / `wix-full.png`。
Attio 长图中段留白是懒加载未触发，其段落结构以文本提取为准。

## 1. 三站首屏的同一个公式

三站首屏结构几乎一致，只是气质不同：

```
[可选] 顶部公告条（Attio 黑底 / incident 米底 / Wix 无）
导航：左 logo · 中 5-7 个链接 · 右「登录」+ 一个实心胶囊主按钮
Hero 居中：
  eyebrow 小字（Attio 用一条带 › 的小链接）
  超大标题，1-2 行，居中，字距略紧
  副标题，灰色，限宽 520-620px，两行以内
  CTA：主按钮实心胶囊 + 次按钮描边/浅底胶囊
  CTA 下一行小字（Wix：Start for free. No credit card required.）
产品主视觉：居中的界面截图，宽度约为内容区的 75%，下缘被折线截断
```

| 维度 | Attio | incident.io | Wix |
|---|---|---|---|
| Hero 标题 | 无衬线，约 64px，weight 500-600，单行 | **衬线**，约 72px，weight 400，两行 | 无衬线，约 64px，weight 400-500，两行 |
| 底色 | 纯白，产品图后极淡紫青光晕 | 暖白，橙红小点装饰 | 白底 + 中央青蓝径向渐变 |
| 主按钮 | 黑底胶囊 | 橙红实心胶囊 + 米底次按钮 | 黑底胶囊，导航用蓝色 |
| 产品视觉 | 单个浏览器窗，三点 + 侧栏 + 表格 | **多窗叠加**（左 Slack 卡 / 中主窗 / 右黑终端），外套暖橙渐变大圆角容器 | 主窗 + 左右浮动小卡（AI 对话框、事件卡），两侧模糊色块造景深 |
| 气质 | 克制、工程感、黑白灰 | 编辑感、暖色、衬线 | 营销感、色彩多、动效多 |

## 2. 中段节奏

**Attio**：5 个能力锚点（Build pipeline / Convert leads / Run sales motions / Forecast revenue / Retain and expand）→ 每段一句大标题 + 产品界面 + 两张小特性卡 → Universal Context → SDK/API/MCP → **真实指标带**（30M MCP calls/month、2.6B API requests/month、15M emails synced/day）→ 客户故事 → Changelog → 收尾大标题。

**incident.io**：产品视觉 → **logo 墙两行**（Netflix / Etsy / Linear / Vercel / Zendesk…）→ 客户案例左文右视频卡 → 大标题 + 流程截图 → **同心圆产品架构图** → 整段橙色渐变分块 → 四个产品各一段（标题 + 界面 + 客户引言）。

**Wix**：Hero → **两枚大数字**（300M+ / 90K+）→ 每个功能段「左大标题两行 + 右小段说明 + Get Started」+ 大截图（衬淡黄/淡绿容器）→ **大字号列表手风琴**（eCommerce 展开，Scheduling / Lead management / Portfolio / Blog… 为 32px 浅灰列表项）→ 模板横向轮播 + 分类 pill → 收尾「This is what ready feels like.」+ 单按钮。

## 3. 可迁移的 8 条手法

1. 居中对称 Hero，标题占满视觉宽度，副标题限宽。
2. 产品界面即主视觉，浏览器窗框包裹，下缘被折线截断。
3. 产品视觉外套浅色大圆角容器，与纯白页面拉开层次。
4. 大数字 + 小标签的指标带，用真实数据。
5. 交替图文的大段落，每段只讲一件事，配图是大界面而非小卡片。
6. 大字号列表手风琴，选中项展开说明，其余项保持大标题。
7. 社证带（logo 墙 / 引言）建立信任。
8. 收尾 CTA：一句大标题 + 一个按钮，不再解释。

## 4. 本项目不能照搬的部分

依据 `DESIGN.md` §3.7 / §10 / §11.3：

- **禁止虚构社证**：客户 logo、用户量、好评、媒体报道、认证标识一律不得出现。第 4、7 条只能用**真实系统参数**（6 级结论 / 8 个品类 / 65% 阈值 / 3 步）与**支持品类带**替代。
- **禁止营销光效与夸张动效**：不引入紫蓝渐变、大面积 blur 入场、视差、鼠标跟随、循环漂浮、数字滚动、打字机。Wix 的浮动小卡与模糊色块不采用。
- **禁止 Web Font**：incident.io 的衬线标题需要加载字体，不引入；用系统无衬线 + 字号字重获得同样的标题张力。
- **禁止假链接**：页脚与导航只放真实路由与锚点。
