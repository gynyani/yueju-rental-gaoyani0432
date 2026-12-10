# 悦居租房 SVG 图标（Symbol 方案）

本目录是项目图标的唯一来源，采用阿里巴巴 iconfont 推荐的第三种方案：**SVG Symbol（雪碧图 + `<use>` 引用）**。

## 文件说明

| 文件 | 作用 |
| --- | --- |
| `iconfont.js` | 47 个图标打包成的 `<symbol>` 雪碧图，引入后自动注入页面 |
| `*.svg`（47 个） | 每个图标一个独立文件，方便单独预览、复用或换色 |
| `manifest.json` | 图标名、来源图标库、viewBox、文件校验值 |
| `README.md` | 本说明 |

## 用法

页面在 `<body>` 第一行引入雪碧图：

```html
<script src="assets/icons/iconfont.js"></script>
```

之后任意位置写：

```html
<svg class="yj-icon"><use href="#icon-home"></use></svg>
```

项目内的统一入口是 `web/js/ui.js` 的 `icon(name, extra)`，页面这样调用：

```js
YJ.ui.icon('home')            // 基础用法
YJ.ui.icon('heart', 'is-on')  // 追加 class，用于单独调色或调尺寸
```

## 雪碧图组成

- 47 个阿里 iconfont 图标：`logo`、`search`、`heart`、`bed`、`area` 等
- 23 个页面手绘线性图标：品牌标识（`brand` 系列）、`search-line`、`shield-check`、`warn-line`、`user-line`、`lock-line` 以及后台的 `admin-*` 系列

两类图形都放在同一个 `iconfont.js` 雪碧图里，页面统一用 `<use>` 引用。

## 样式控制

`.yj-icon` 在 `web/css/base.css` 中定义：宽高都是 `1em`，`fill: currentColor`。

- 改大小：设置 `font-size`
- 改颜色：设置 `color`
- 组件内部需要特殊尺寸时，用更具体的选择器覆盖（如 `.yj-card svg { width: 20px }`）

## 为什么用 Symbol 而不是字体图标

- 支持多色，不受单色字体限制
- 可离线，不需要额外下载 ttf/woff 字体
- 任意缩放不失真，颜色跟随 CSS
- 兼容 IE9+ 及现代浏览器

## 来源与授权

图标取自 [iconfont](https://www.iconfont.cn/)：

- Ant Design 官方图标库（cid=9402）：通用图标
- SDICS 通用图标库-单色（cid=54209）：高铁
- 公寓配套设施小图标（cid=21410）：浴缸、空调、洗衣机、燃气灶、电梯
- 单图标搜索：树叶、阳台、引号

图标权利归对应作者与图标库所有，课程项目仅保留来源信息；再分发或商用请遵循源图标库授权说明。