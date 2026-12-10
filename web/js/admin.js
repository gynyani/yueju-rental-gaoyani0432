/*
 * 【文件说明】admin.js
 * 职责：后台全部模块：总览、房源、用户、订单、预约、评论、小区、经纪人、资讯、求租、轮播、AI 记录
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：admin.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * admin.js：后台仪表盘、Canvas 图表、房源/租客/分类 CRUD、订单/预约/评价/需求管理与 服务记录
 */
(function () {
  if (!YJ.api.requireRole('admin')) return;
  const $ = selector => document.querySelector(selector);
  const esc = YJ.ui.escapeHtml;
  const money = YJ.ui.money;
  const PAGE_SIZE = 10;
  // 无封面时按 id 轮换兜底图，避免后台列表整列同一张占位图。
  const FALLBACK_COVERS = Array.from({ length: 8 }, (_, i) => 'assets/images/house-0' + (i + 1) + '.jpg');
  const fallbackCover = id => FALLBACK_COVERS[(Number(id) || 0) % FALLBACK_COVERS.length];

  const state = {
    panel: 'dashboard',
    seen: {},
    types: [],
    districts: [],
    topHouses: [],
    houseList: [],
    userList: [],
    aiHouses: [],
    typePage: 1,
    typeKeyword: '',
    pages: { houses: 1, orders: 1, viewings: 1, comments: 1, users: 1, demands: 1, communities: 1, agents: 1, articles: 1 }
  };

  const PANEL_META = {
    dashboard: ['运营概览', '运营仪表盘'],
    houses: ['房源', '房源管理'],
    orders: ['订单', '租房订单'],
    viewings: ['预约', '看房预约'],
    comments: ['评价', '评价审核'],
    users: ['账号', '租客账号'],
    demands: ['需求', '求租需求'],
    ai: ['审计', '服务记录'],
    communities: ['小区', '小区库管理'],
    agents: ['经纪人', '经纪人管理'],
    articles: ['内容', '内容管理'],
    banners: ['轮播图', '首页轮播图管理']
  };

  const ORDER_STATUS = { 1: ['待确认', 'warning'], 2: ['已确认', 'success'], 3: ['已签约', 'teal'], 4: ['已完成', 'sand'], 5: ['已取消', 'danger'] };
  const VIEW_STATUS = { 1: ['待确认', 'warning'], 2: ['已确认', 'success'], 3: ['已完成', 'sand'], 4: ['已取消', 'danger'] };
  const DEMAND_STATUS = { 1: ['待匹配', 'warning'], 2: ['已匹配', 'success'], 3: ['已关闭', 'sand'] };
  const FEATURE_NAME = { advisor: '选房顾问', contract: '合同检查', insight: '口碑洞察', copy: '房源文案' };

  // 取值（object, key, fallback）
  function pick(object, key, fallback) {
    if (!object) return fallback;
    if (object[key] !== undefined && object[key] !== null) return object[key];
    if (object[key.toUpperCase()] !== undefined && object[key.toUpperCase()] !== null) return object[key.toUpperCase()];
    if (object[key.toLowerCase()] !== undefined && object[key.toLowerCase()] !== null) return object[key.toLowerCase()];
    const matched = Object.keys(object).find(k => k.toLowerCase() === String(key).toLowerCase());
    if (matched && object[matched] !== undefined && object[matched] !== null) return object[matched];
    return fallback;
  }

  // 数字（value）
  function num(value) {
    return Number(value || 0);
  }

  // 参数（object）
  function params(object) {
    const search = new URLSearchParams();
    Object.keys(object).forEach(key => {
      const value = object[key];
      if (value !== undefined && value !== null && String(value) !== '') {
        search.set(key, String(value));
      }
    });
    return search.toString();
  }

  // 表格（headers, rows, emptyText）
  function table(headers, rows, emptyText) {
    return '<table class="yj-table"><thead><tr>' + headers.map(header => '<th>' + header + '</th>').join('') +
      '</tr></thead><tbody>' +
      (rows.length ? rows.join('') : '<tr><td colspan="' + headers.length + '" style="padding:30px;text-align:center;color:var(--moss)">' + esc(emptyText || '暂无数据') + '</td></tr>') +
      '</tbody></table>';
  }

  // 徽标（text, type）
  function badge(text, type) {
    return '<span class="yj-badge yj-badge--' + type + '">' + esc(text) + '</span>';
  }

  // 分页控件（container, total, page, loader, size）
  function pager(container, total, page, loader, size) {
    const el = typeof container === 'string' ? $(container) : container;
    if (!el) return;
    el.innerHTML = YJ.ui.pagination(total, page, size || PAGE_SIZE);
    el.onclick = event => {
      const btn = event.target.closest('button[data-page]');
      if (!btn || btn.disabled) return;
      const target = Number(btn.dataset.page);
      if (target > 0) loader(target);
    };
  }

  // 设置导航数量（total）
  function setNavCount(total) {
    const badgeEl = document.querySelector('[data-nav-count="houses"]');
    if (badgeEl) badgeEl.textContent = String(total || 0);
  }

  // 显示面板（name）
  function showPanel(name) {
    state.panel = name;
    const meta = PANEL_META[name] || PANEL_META.dashboard;
    $('#adminEyebrow').textContent = meta[0];
    $('#adminTitle').textContent = meta[1];
    document.querySelectorAll('[data-admin-nav]').forEach(button => {
      button.classList.toggle('is-active', button.dataset.adminNav === name);
    });
    document.querySelectorAll('[data-admin-panel]').forEach(panel => {
      panel.classList.toggle('is-active', panel.dataset.adminPanel === name);
    });
    if (name === 'dashboard') {
      loadDashboard();
      return;
    }
    if (!state.seen[name]) {
      state.seen[name] = true;
      const loader = LOADERS[name];
      if (loader) loader(1);
    }
  }

  document.querySelectorAll('[data-admin-nav]').forEach(button => {
    button.addEventListener('click', () => showPanel(button.dataset.adminNav));
  });

  // ==================== 仪表盘 ====================
  function drawTrend(points) {
    const canvas = $('#trendCanvas');
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    if (!rect.width) return;
    const ratio = window.devicePixelRatio || 1;
    canvas.width = Math.round(rect.width * ratio);
    canvas.height = Math.round(rect.height * ratio);
    const ctx = canvas.getContext('2d');
    ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
    const w = rect.width;
    const h = rect.height;
    const pad = { left: 34, right: 10, top: 14, bottom: 26 };
    const plotW = w - pad.left - pad.right;
    const plotH = h - pad.top - pad.bottom;
    const orders = points.map(point => num(pick(point, 'orders')));
    const viewings = points.map(point => num(pick(point, 'viewings')));
    const max = Math.max(2, ...orders, ...viewings);
    ctx.clearRect(0, 0, w, h);

    ctx.strokeStyle = '#DED5C4';
    ctx.lineWidth = 1;
    ctx.font = '9px "Segoe UI", sans-serif';
    ctx.fillStyle = '#7C8F86';
    for (let i = 0; i <= 4; i++) {
      const y = pad.top + plotH * i / 4;
      ctx.beginPath();
      ctx.moveTo(pad.left, y);
      ctx.lineTo(w - pad.right, y);
      ctx.stroke();
      ctx.fillText(String(Math.round(max * (4 - i) / 4)), 4, y + 3);
    }

    const x = index => pad.left + (points.length <= 1 ? plotW / 2 : plotW * index / (points.length - 1));
    const y = value => pad.top + plotH - plotH * value / max;

    // 序列（values, color, fill）
    function series(values, color, fill) {
      if (!values.length) return;
      ctx.beginPath();
      values.forEach((value, index) => {
        const px = x(index);
        const py = y(value);
        if (index === 0) ctx.moveTo(px, py);
        else ctx.lineTo(px, py);
      });
      ctx.strokeStyle = color;
      ctx.lineWidth = 1.8;
      ctx.lineJoin = 'round';
      ctx.stroke();
      if (fill) {
        ctx.beginPath();
        values.forEach((value, index) => {
          const px = x(index);
          const py = y(value);
          if (index === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        });
        ctx.lineTo(x(values.length - 1), pad.top + plotH);
        ctx.lineTo(x(0), pad.top + plotH);
        ctx.closePath();
        ctx.fillStyle = fill;
        ctx.fill();
      }
      ctx.fillStyle = color;
      values.forEach((value, index) => {
        ctx.beginPath();
        ctx.arc(x(index), y(value), 2.6, 0, Math.PI * 2);
        ctx.fill();
      });
    }

    series(viewings, '#7C8F86', 'rgba(124,143,134,.08)');
    series(orders, '#C75B39', 'rgba(199,91,57,.07)');

    ctx.fillStyle = '#7C8F86';
    ctx.font = '9px "Segoe UI", sans-serif';
    points.forEach((point, index) => {
      const label = String(pick(point, 'date', '')).slice(5);
      const px = x(index);
      if (points.length > 1 && index % (points.length > 8 ? 2 : 1) !== 0) return;
      const textW = ctx.measureText(label).width;
      ctx.fillText(label, Math.min(w - pad.right - textW, Math.max(pad.left, px - textW / 2)), h - 8);
    });
  }

  // 绘制环形图（items）
  function drawDonut(items) {
    const canvas = $('#statusCanvas');
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    if (!rect.width) return;
    const ratio = window.devicePixelRatio || 1;
    canvas.width = Math.round(rect.width * ratio);
    canvas.height = Math.round(rect.height * ratio);
    const ctx = canvas.getContext('2d');
    ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
    const w = rect.width;
    const h = rect.height;
    const total = items.reduce((sum, item) => sum + num(item.value), 0);
    const cx = w / 2;
    const cy = h / 2;
    const radius = Math.min(w, h) / 2 - 16;
    const colors = ['#C75B39', '#7C8F86', '#0E3B36', '#2F6D5F', '#D9C9A8'];
    ctx.clearRect(0, 0, w, h);
    if (!total) {
      ctx.beginPath();
      ctx.arc(cx, cy, radius, 0, Math.PI * 2);
      ctx.fillStyle = '#EDE5D6';
      ctx.fill();
      return;
    }
    let start = -Math.PI / 2;
    items.forEach((item, index) => {
      const sweep = Math.PI * 2 * num(item.value) / total;
      ctx.beginPath();
      ctx.arc(cx, cy, radius, start, start + sweep - 0.02);
      ctx.strokeStyle = colors[index % colors.length];
      ctx.lineWidth = 18;
      ctx.stroke();
      start += sweep;
    });
    ctx.fillStyle = '#16211E';
    ctx.font = '600 23px Georgia, serif';
    ctx.textAlign = 'center';
    ctx.fillText(String(total), cx, cy + 4);
    ctx.fillStyle = '#7C8F86';
    ctx.font = '9px "Segoe UI", sans-serif';
    ctx.fillText('订单', cx, cy + 21);
    ctx.textAlign = 'left';
  }

  // 渲染仪表盘（data）
  function renderDashboard(data) {
    const kpi = data.kpi || {};
    const stats = [
      ['房源总数', num(kpi.houseTotal), '套'],
      ['在线房源', num(kpi.houseOnline), '套'],
      ['租客总数', num(kpi.userTotal), '人'],
      ['订单总数', num(kpi.orderTotal), '单'],
      ['签约金额', money(num(kpi.signedAmount)), '元'],
      ['待确认预约', num(kpi.pendingViewings), '条'],
      ['平均月租', money(num(kpi.avgRent)), '元'],
      ['评价总数', num(kpi.commentTotal), '条'],
      ['收藏总数', num(kpi.favoriteTotal), '次'],
      ['分析次数', num(kpi.aiRuns), '次'],
      ['小区样本', num(kpi.communityTotal), '个'],
      ['经纪人', num(kpi.agentTotal), '人'],
      ['资讯文章', num(kpi.articleTotal), '篇']
    ];
    const trends = data.orderTrend || [];
    const statuses = data.statusDistribution || [];
    const districts = data.districtDistribution || [];
    const usage = data.aiUsage || [];
    const topHouses = data.topHouses || [];
    const districtMarket = data.districtMarket || [];
    state.districts = districts.map(item => ({
      name: String(pick(item, 'name', pick(item, 'district', ''))),
      count: num(pick(item, 'count')),
      avgRent: num(pick(item, 'avgrent', 0))
    })).filter(item => item.name);
    state.topHouses = topHouses;

    const maxDistrict = Math.max(1, ...state.districts.map(item => item.count));
    $('#dashboardBody').innerHTML =
      '<div class="gao_admin-kpi">' + stats.map(item =>
        '<div class="yj-stat"><div class="yj-stat__label">' + item[0] + '</div><div class="yj-stat__value">' + item[1] +
        '<small style="font-size:10px;color:var(--moss);margin-left:3px">' + item[2] + '</small></div></div>'
      ).join('') + '</div>' +
      '<div class="gao_admin-charts" style="margin-top:14px">' +
        '<div class="gao_chart-card"><div class="gao_chart-card__head"><div><h3>近 14 天订单与预约</h3><p>数据来自数据库聚合，不使用静态假数据</p></div>' +
        '<div class="gao_chart-card__legend"><span><i style="background:#C75B39"></i>订单</span><span><i style="background:#7C8F86"></i>预约</span></div></div>' +
        '<canvas class="gao_chart-canvas" id="trendCanvas"></canvas></div>' +
        '<div class="gao_chart-card gao_chart-card--side"><div class="gao_chart-card__head"><div><h3>订单状态分布</h3><p>状态流转实时统计</p></div></div>' +
        '<canvas class="gao_chart-canvas" id="statusCanvas"></canvas><div class="gao_chart-card__legend" id="statusLegend" style="justify-content:center;margin-top:4px"></div></div>' +
      '</div>' +
      '<div class="gao_admin-charts gao_admin-charts--balance" style="margin-top:14px">' +
        '<div class="gao_chart-card"><div class="gao_chart-card__head"><div><h3>区域房源分布</h3><p>按区域统计在线房源数量</p></div></div>' +
        '<div class="gao_chart-districts">' + (state.districts.length ? state.districts.map(item =>
          '<div class="gao_chart-districts__row"><span>' + esc(item.name) + '</span><div class="gao_chart-districts__bar"><i style="width:' + Math.max(4, item.count / maxDistrict * 100) + '%"></i></div><span>' + item.count + ' 套</span></div>'
        ).join('') : '<p style="font-size:11px;color:var(--moss)">暂无区域数据</p>') + '</div></div>' +
        '<div class="gao_chart-card"><div class="gao_chart-card__head"><div><h3>服务用量（按功能）</h3><p>按功能查看服务次数与平均响应时间</p></div></div>' +
        '<div class="gao_chart-districts">' + (usage.length ? usage.map(item => {
          const name = String(pick(item, 'name', ''));
          const runs = num(pick(item, 'runs'));
          const tokens = num(pick(item, 'tokens'));
          const latency = num(pick(item, 'avglatency'));
          return '<div class="gao_chart-districts__row" style="grid-template-columns:78px minmax(0,1fr) 90px"><span>' + esc(FEATURE_NAME[name] || name) + '</span><div class="gao_chart-districts__bar"><i style="width:' + Math.max(5, tokens / Math.max(1, ...usage.map(u => num(pick(u, 'tokens')))) * 100) + '%"></i></div><span>' + runs + ' 次 / ' + money(tokens) + ' tk</span></div>' +
            '<div style="font-size:9px;color:var(--moss);margin:-3px 0 2px 78px">平均 ' + latency + ' ms</div>';
        }).join('') : '<p style="font-size:11px;color:var(--moss)">暂无 分析次数记录</p>') + '</div></div>' +
      '</div>' +
      '<div class="gao_chart-card" style="margin-top:14px"><div class="gao_chart-card__head"><div><h3>热门房源</h3><p>按收藏量排序，可直接进入房源详情</p></div></div>' +
        table(['房源', '区域', '月租', '收藏'], topHouses.map(item => {
          const id = num(pick(item, 'id'));
          const title = String(pick(item, 'title', ''));
          const district = String(pick(item, 'district', ''));
          const rent = num(pick(item, 'monthly_rent', pick(item, 'monthlyRent', 0)));
          const favorites = num(pick(item, 'favorites'));
          return '<tr><td><a href="house.html?id=' + id + '" style="color:var(--teal);font-weight:500">' + esc(title) + '</a></td><td>' + esc(district) + '</td><td>¥' + money(rent) + '</td><td>' + favorites + '</td></tr>';
        }), '暂无房源') + '</div>' +
      '<div class="gao_chart-card" style="margin-top:14px"><div class="gao_chart-card__head"><div><h3>区域行情快照</h3><p>来自 market_stat 的 8 区 × 12 月聚合，与前台行情页同源</p></div><a href="market.html" target="_blank" style="font-size:11px;color:var(--teal)">打开前台行情 →</a></div>' +
        table(['区域', '二手均价', '套均租金', '挂牌量', '12 月变化'], districtMarket.map(item =>
          '<tr><td style="font-weight:500">' + esc(item.name) + '</td><td>¥' + money(item.avgPrice) + ' /㎡</td><td>¥' +
          money(item.rentAvg) + ' /月</td><td>' + num(item.listing) + '</td><td style="color:' +
          (num(item.rentChange) >= 0 ? 'var(--success)' : 'var(--danger)') + '">' +
          (num(item.rentChange) >= 0 ? '+' : '') + num(item.rentChange) + '%</td></tr>'
        ), '暂无行情数据') + '</div>';

    const legend = $('#statusLegend');
    if (legend) {
      const colors = ['#C75B39', '#7C8F86', '#0E3B36', '#2F6D5F', '#D9C9A8'];
      legend.innerHTML = statuses.map((item, index) => '<span><i style="background:' + colors[index % colors.length] + '"></i>' + esc(String(pick(item, 'name', ''))) + ' ' + num(pick(item, 'value')) + '</span>').join('');
    }
    requestAnimationFrame(() => {
      drawTrend(trends);
      drawDonut(statuses.map(item => ({ name: pick(item, 'name'), value: pick(item, 'value') })));
    });
  }

  // 加载仪表盘
  async function loadDashboard() {
    $('#dashboardBody').innerHTML = '<div class="yj-skeleton" style="height:120px;margin-bottom:14px"></div><div class="yj-skeleton" style="height:220px"></div>';
    try {
      const data = await YJ.api.get('/admin/overview');
      renderDashboard(data);
      setNavCount(num((data.kpi || {}).houseTotal));
    } catch (e) {
      $('#dashboardBody').innerHTML = YJ.ui.emptyState('看板加载失败', e.message, '<button class="yj-btn" id="dashboardRetry">重试</button>');
      $('#dashboardRetry') && $('#dashboardRetry').addEventListener('click', loadDashboard);
    }
  }

  // ==================== 房源 ====================
  async function loadTypes() {
    try {
      state.types = await YJ.api.get('/admin/house-types') || [];
    } catch (e) {
      state.types = [];
    }
  }

  // 已筛选类型
  function filteredTypes() {
    const keyword = state.typeKeyword.trim().toLowerCase();
    return (state.types || []).filter(type => {
      if (!keyword) return true;
      return [type.typeName, type.remark].some(value => String(value || '').toLowerCase().includes(keyword));
    });
  }

  // 渲染类型管理器
  function renderTypeManager() {
    const list = filteredTypes();
    const size = 5;
    const pages = Math.max(1, Math.ceil(list.length / size));
    state.typePage = Math.min(Math.max(1, state.typePage), pages);
    const rows = list.slice((state.typePage - 1) * size, state.typePage * size);
    const body = $('#typeRows');
    if (!body) return;
    body.innerHTML = '<table class="yj-table"><thead><tr><th>分类名称</th><th>备注</th><th>房源数</th><th>操作</th></tr></thead><tbody>' +
      (rows.length ? rows.map(type =>
        '<tr><td><strong>' + esc(type.typeName) + '</strong></td><td>' + esc(type.remark || '—') + '</td>' +
        '<td>' + Number(type.houseCount || 0) + '</td>' +
        '<td><div class="yj-table__actions"><button type="button" data-type-edit="' + type.id + '">编辑</button>' +
        '<button class="danger" type="button" data-type-del="' + type.id + '">删除</button></div></td></tr>'
      ).join('') : '<tr><td colspan="4" style="padding:26px;text-align:center;color:var(--moss)">没有匹配的分类</td></tr>') +
      '</tbody></table>';
    const pager = $('#typePager');
    if (pager) {
      pager.innerHTML = YJ.ui.pagination(list.length, state.typePage, size);
    }
  }

  // 类型编辑器（type）
  function typeEditor(type) {
    const item = type || {};
    const value = key => esc(String(item[key] === undefined || item[key] === null ? '' : item[key]));
    return '<form id="typeForm">' +
      '<div class="yj-field"><label for="typeName">分类名称</label><input class="yj-input" id="typeName" name="typeName" maxlength="20" value="' + value('typeName') + '" required></div>' +
      '<div class="yj-field" style="margin-top:12px"><label for="typeRemark">备注</label><textarea class="yj-textarea" id="typeRemark" name="remark" rows="3" maxlength="120">' + value('remark') + '</textarea></div>' +
      '<div style="display:flex;gap:10px;margin-top:18px"><button class="yj-btn yj-btn--coral" type="submit" id="typeSubmit">' + (type ? '保存修改' : '新增分类') + '</button>' +
      '<button class="yj-btn yj-btn--ghost" type="button" data-modal-close>取消</button></div></form>';
  }

  // 打开类型编辑器（type）
  function openTypeEditor(type) {
    YJ.ui.openModal({
      title: type ? '编辑分类' : '新增分类',
      subtitle: type ? '分类 #' + type.id + ' · 名称会同步到房源表单' : '新增后可在房源表单中直接选择',
      width: 'min(480px, 92vw)',
      body: typeEditor(type),
      onOpen(dialog) {
        $('#typeForm').addEventListener('submit', async event => {
          event.preventDefault();
          const data = {};
          new FormData($('#typeForm')).forEach((value, key) => { data[key] = String(value).trim(); });
          if (!data.typeName) {
            YJ.ui.toast('请填写分类名称', 'error');
            return;
          }
          try {
            if (type) await YJ.api.put('/admin/house-types/' + type.id, data);
            else await YJ.api.post('/admin/house-types', data);
            YJ.ui.toast(type ? '分类已更新' : '分类已新增');
            await loadTypes();
            state.typePage = 1;
            openTypeManager();
          } catch (e) {
            YJ.ui.toast(e.message || '保存失败', 'error');
          }
        });
      }
    });
  }

  // 打开类型管理器
  async function openTypeManager() {
    await loadTypes();
    state.typePage = 1;
    state.typeKeyword = '';
    YJ.ui.openModal({
      title: '房源分类管理',
      subtitle: '分类的增、删、改、查；搜索与分页在前端完成，删除前会校验分类下是否有房源',
      width: 'min(760px, 96vw)',
      body: '<div class="yj-table-toolbar" style="margin-bottom:12px">' +
        '<div class="yj-input-group"><svg viewBox="0 0 24 24" fill="none"><circle cx="10.5" cy="10.5" r="6" stroke="currentColor" stroke-width="1.6"/><path d="m15.5 15.5 4 4" stroke="currentColor" stroke-width="1.6"/></svg>' +
        '<input id="typeKeyword" placeholder="搜索分类名称或备注"></div>' +
        '<button class="yj-btn yj-btn--ghost yj-btn--sm" type="button" id="typeAdd">新增分类</button></div>' +
        '<div class="yj-table-wrap" id="typeRows"></div><div id="typePager"></div>',
      onOpen(dialog) {
        renderTypeManager();
        $('#typeKeyword').addEventListener('input', event => {
          state.typeKeyword = event.target.value;
          state.typePage = 1;
          renderTypeManager();
        });
        YJ.ui.bindPagination($('#typePager'), page => {
          state.typePage = page;
          renderTypeManager();
        });
        $('#typeAdd').addEventListener('click', () => openTypeEditor(null));
        $('#typeRows').addEventListener('click', async event => {
          const edit = event.target.closest('[data-type-edit]');
          const del = event.target.closest('[data-type-del]');
          if (edit) {
            const type = (state.types || []).find(item => Number(item.id) === Number(edit.dataset.typeEdit));
            if (type) openTypeEditor(type);
          }
          if (del) {
            const type = (state.types || []).find(item => Number(item.id) === Number(del.dataset.typeDel));
            if (!type) return;
            const ok = await YJ.ui.confirmDialog({
              title: '删除分类',
              message: '确定删除“' + type.typeName + '”吗？分类下仍有房源时后端会拒绝删除。',
              danger: true
            });
            if (!ok) return;
            try {
              await YJ.api.del('/admin/house-types/' + type.id);
              YJ.ui.toast('分类已删除');
              await loadTypes();
              state.typePage = 1;
              openTypeManager();
            } catch (e) {
              YJ.ui.toast(e.message || '删除失败', 'error');
            }
          }
        });
      }
    });
  }

  // 房源表单（house）
  function houseForm(house) {
    const h = house || {};
    const value = key => esc(String(h[key] === undefined || h[key] === null ? '' : h[key]));
    const districtNames = state.districts.map(item => item.name);
    const fallbackDistricts = ['中山区', '西岗区', '沙河口区', '甘井子区', '高新园区', '旅顺口区', '金州区', '开发区'];
    const options = (districtNames.length ? districtNames : fallbackDistricts).map(name =>
      '<option value="' + esc(name) + '">' + esc(name) + '</option>').join('');
    const typeOptions = (state.types || []).map(type => '<option value="' + type.id + '"' + (Number(h.typeId) === Number(type.id) ? ' selected' : '') + '>' + esc(type.typeName) + '</option>').join('') || '<option value="1">住宅</option>';
    return '<form id="houseForm">' +
      '<div class="gao_admin-modal-grid">' +
        '<div class="yj-field"><label for="hfTitle">房源标题</label><input class="yj-input" id="hfTitle" name="title" maxlength="80" value="' + value('title') + '" required></div>' +
        '<div class="yj-field"><label for="hfSubtitle">副标题</label><input class="yj-input" id="hfSubtitle" name="subtitle" value="' + value('subtitle') + '"></div>' +
        '<div class="yj-field"><label for="hfDistrict">区域</label><input class="yj-input" id="hfDistrict" name="district" list="districtOptions" value="' + value('district') + '" required><datalist id="districtOptions">' + options + '</datalist></div>' +
        '<div class="yj-field"><label for="hfStreet">街道 / 商圈</label><input class="yj-input" id="hfStreet" name="street" value="' + value('street') + '"></div>' +
        '<div class="yj-field" style="grid-column:span 2"><label for="hfAddress">详细地址</label><input class="yj-input" id="hfAddress" name="address" value="' + value('address') + '"></div>' +
        '<div class="yj-field"><label for="hfLayout">户型</label><input class="yj-input" id="hfLayout" name="layout" placeholder="2室1厅" value="' + value('layout') + '" required></div>' +
        '<div class="yj-field"><label for="hfType">分类</label><select class="yj-select" id="hfType" name="typeId">' + typeOptions + '</select></div>' +
        '<div class="yj-field"><label for="hfRoom">室</label><input class="yj-input" id="hfRoom" name="roomCount" type="number" min="1" value="' + value('roomCount') + '"></div>' +
        '<div class="yj-field"><label for="hfHall">厅</label><input class="yj-input" id="hfHall" name="hallCount" type="number" min="0" value="' + value('hallCount') + '"></div>' +
        '<div class="yj-field"><label for="hfArea">面积（㎡）</label><input class="yj-input" id="hfArea" name="area" type="number" step="0.1" min="1" value="' + value('area') + '" required></div>' +
        '<div class="yj-field"><label for="hfRent">月租（元）</label><input class="yj-input" id="hfRent" name="monthlyRent" type="number" min="1" value="' + value('monthlyRent') + '" required></div>' +
        '<div class="yj-field"><label for="hfFloor">楼层</label><input class="yj-input" id="hfFloor" name="floor" type="number" value="' + value('floor') + '"></div>' +
        '<div class="yj-field"><label for="hfTotalFloor">总楼层</label><input class="yj-input" id="hfTotalFloor" name="totalFloor" type="number" value="' + value('totalFloor') + '"></div>' +
        '<div class="yj-field"><label for="hfOrientation">朝向</label><input class="yj-input" id="hfOrientation" name="orientation" value="' + value('orientation') + '"></div>' +
        '<div class="yj-field"><label for="hfDecoration">装修</label><input class="yj-input" id="hfDecoration" name="decoration" value="' + value('decoration') + '"></div>' +
        '<div class="yj-field"><label for="hfDeposit">押金规则</label><input class="yj-input" id="hfDeposit" name="depositRule" value="' + value('depositRule') + '"></div>' +
        '<div class="yj-field"><label for="hfService">服务费（元）</label><input class="yj-input" id="hfService" name="serviceFee" type="number" value="' + value('serviceFee') + '"></div>' +
        '<div class="yj-field"><label for="hfMetroLine">地铁线路</label><input class="yj-input" id="hfMetroLine" name="metroLine" value="' + value('metroLine') + '"></div>' +
        '<div class="yj-field"><label for="hfMetroStation">地铁站</label><input class="yj-input" id="hfMetroStation" name="metroStation" value="' + value('metroStation') + '"></div>' +
        '<div class="yj-field"><label for="hfMetroDistance">距地铁（米）</label><input class="yj-input" id="hfMetroDistance" name="metroDistance" type="number" value="' + value('metroDistance') + '"></div>' +
        '<div class="yj-field"><label for="hfTags">标签（逗号分隔）</label><input class="yj-input" id="hfTags" name="tags" value="' + value('tags') + '"></div>' +
        '<div class="yj-field" style="grid-column:span 2"><label for="hfCover">封面图</label><input class="yj-input" id="hfCover" name="coverImg" value="' + value('coverImg') + '" placeholder="assets/images/house-01.jpg"></div>' +
        '<div class="yj-field" style="grid-column:span 2"><label for="hfIntro">房源介绍</label><textarea class="yj-textarea" id="hfIntro" name="intro" rows="3">' + value('intro') + '</textarea></div>' +
        '<div class="yj-field" style="grid-column:span 2"><label for="hfHighlights">亮点（逗号分隔）</label><textarea class="yj-textarea" id="hfHighlights" name="highlights" rows="2">' + value('highlights') + '</textarea></div>' +
        '<div class="yj-field"><label for="hfStatus">状态</label><select class="yj-select" id="hfStatus" name="status"><option value="1"' + (Number(h.status) !== 0 ? ' selected' : '') + '>已上架</option><option value="0"' + (Number(h.status) === 0 ? ' selected' : '') + '>已下架</option></select></div>' +
        '<div class="yj-field"><label for="hfFeatured">精选</label><select class="yj-select" id="hfFeatured" name="featured"><option value="0"' + (Number(h.featured) !== 1 ? ' selected' : '') + '>普通</option><option value="1"' + (Number(h.featured) === 1 ? ' selected' : '') + '>精选</option></select></div>' +
      '</div>' +
      '<div style="display:flex;gap:10px;margin-top:18px"><button class="yj-btn yj-btn--coral" type="submit" id="houseSubmit">' + (house ? '保存修改' : '发布房源') + '</button><button class="yj-btn yj-btn--ghost" type="button" data-modal-close>取消</button></div>' +
      '</form>';
  }

  // 打开房源表单（house）
  function openHouseForm(house) {
    YJ.ui.openModal({
      title: house ? '编辑房源' : '新增房源',
      subtitle: house ? '房源 #' + house.id + ' · 所有字段可修改' : '填写必填字段即可发布，其余字段会写入详情页',
      width: 'min(820px, 96vw)',
      body: houseForm(house)
    });
    const form = $('#houseForm');
    form.addEventListener('submit', async event => {
      event.preventDefault();
      const data = {};
      new FormData(form).forEach((value, key) => { data[key] = String(value).trim(); });
      ['roomCount', 'hallCount', 'area', 'monthlyRent', 'floor', 'totalFloor', 'serviceFee', 'metroDistance', 'status', 'featured', 'typeId'].forEach(key => {
        data[key] = data[key] === '' ? null : Number(data[key]);
      });
      if (data.status === null) data.status = 1;
      if (data.featured === null) data.featured = 0;
      data.typeId = data.typeId || 1;
      data.coverImg = data.coverImg || null;
      data.gallery = data.gallery || data.coverImg;
      const button = $('#houseSubmit');
      button.classList.add('is-loading');
      try {
        if (house) await YJ.api.put('/admin/houses/' + house.id, data);
        else await YJ.api.post('/admin/houses', data);
        YJ.ui.closeModal();
        YJ.ui.toast(house ? '房源已更新' : '房源已发布');
        await loadHouses(1);
        await loadDashboard();
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
        button.classList.remove('is-loading');
      }
    });
  }

  // 加载房源列表（page）
  async function loadHouses(page) {
    state.pages.houses = page || 1;
    $('#housesTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const data = await YJ.api.get('/admin/houses?' + params({
        keyword: $('#houseKeyword').value.trim(),
        status: $('#houseStatusFilter').value,
        pageNum: state.pages.houses,
        pageSize: PAGE_SIZE
      }));
      state.houseList = data.list || [];
      const rows = state.houseList.map(house => {
        const online = Number(house.status) === 1;
        return '<tr>' +
          '<td><div style="display:flex;align-items:center;gap:9px"><img src="' + esc(house.coverImg || fallbackCover(house.id)) + '" alt="" style="width:46px;height:36px;object-fit:cover;border-radius:6px"><span style="font-weight:500">' + esc(house.title) + '</span></div></td>' +
          '<td>' + esc(house.district) + '</td><td>' + esc(house.layout) + '</td><td>¥' + money(house.monthlyRent) + '</td>' +
          '<td>' + badge(online ? '在架' : '下架', online ? 'success' : 'danger') + '</td>' +
          '<td><div class="yj-table__actions"><button type="button" data-house-edit="' + house.id + '">编辑</button><button type="button" data-house-toggle="' + house.id + '" data-status="' + (online ? 0 : 1) + '">' + (online ? '下架' : '上架') + '</button><button class="danger" type="button" data-house-del="' + house.id + '">删除</button></div></td>' +
          '</tr>';
      });
      $('#housesTable').innerHTML = table(['房源', '区域', '户型', '月租', '状态', '操作'], rows, '没有符合条件的房源');
      pager('#housesPager', data.total, data.pageNum, loadHouses);
      setNavCount(data.total);
      state.seen.houses = true;
    } catch (e) {
      $('#housesTable').innerHTML = YJ.ui.emptyState('房源加载失败', e.message, '<button class="yj-btn" id="houseRetry">重试</button>');
      $('#houseRetry') && $('#houseRetry').addEventListener('click', () => loadHouses(state.pages.houses));
    }
  }

  // ==================== 订单 ====================
  async function loadOrders(page) {
    state.pages.orders = page || 1;
    $('#ordersTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const data = await YJ.api.get('/admin/orders?' + params({
        keyword: $('#orderKeyword').value.trim(),
        status: $('#orderStatusFilter').value,
        pageNum: state.pages.orders,
        pageSize: PAGE_SIZE
      }));
      const rows = (data.list || []).map(order => {
        const statusOptions = Object.keys(ORDER_STATUS).map(key => '<option value="' + key + '"' + (Number(order.status) === Number(key) ? ' selected' : '') + '>' + ORDER_STATUS[key][0] + '</option>').join('');
        return '<tr><td style="font-family:var(--mono);font-size:10px">' + esc(order.orderNo) + '</td>' +
          '<td><a href="house.html?id=' + order.houseId + '" style="color:var(--teal)">' + esc(order.houseTitle || '房源 #' + order.houseId) + '</a><br><span style="color:var(--moss);font-size:10px">' + esc(order.userName || '租客') + '</span></td>' +
          '<td>' + esc(YJ.ui.formatDate(order.startDate)) + '<br><span style="color:var(--moss);font-size:10px">' + order.months + ' 个月</span></td>' +
          '<td>¥' + money(order.totalAmount) + '</td>' +
          '<td><select class="yj-select" data-order-status="' + order.id + '" style="min-width:90px">' + statusOptions + '</select></td>' +
          '<td><div class="yj-table__actions"><button class="danger" type="button" data-order-del="' + order.id + '">删除</button></div></td></tr>';
      });
      $('#ordersTable').innerHTML = table(['订单号', '房源 / 租客', '起租 / 租期', '合计', '状态', '操作'], rows, '没有符合条件的订单');
      pager('#ordersPager', data.total, data.pageNum, loadOrders);
    } catch (e) {
      $('#ordersTable').innerHTML = YJ.ui.emptyState('订单加载失败', e.message, '<button class="yj-btn" id="orderRetry">重试</button>');
      $('#orderRetry') && $('#orderRetry').addEventListener('click', () => loadOrders(state.pages.orders));
    }
  }

  // ==================== 预约 ====================
  async function loadViewings(page) {
    state.pages.viewings = page || 1;
    $('#viewingsTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const data = await YJ.api.get('/admin/viewings?' + params({
        keyword: $('#viewingKeyword').value.trim(),
        status: $('#viewingStatusFilter').value,
        pageNum: state.pages.viewings,
        pageSize: PAGE_SIZE
      }));
      const rows = (data.list || []).map(item => {
        const options = Object.keys(VIEW_STATUS).map(key => '<option value="' + key + '"' + (Number(item.status) === Number(key) ? ' selected' : '') + '>' + VIEW_STATUS[key][0] + '</option>').join('');
        return '<tr><td><a href="house.html?id=' + item.houseId + '" style="color:var(--teal)">' + esc(item.houseTitle || '房源 #' + item.houseId) + '</a></td>' +
          '<td>' + esc(item.name) + '<br><span style="color:var(--moss);font-size:10px">' + esc(item.phone) + '</span></td>' +
          '<td>' + esc(YJ.ui.formatDate(item.visitDate)) + '<br><span style="color:var(--moss);font-size:10px">' + esc(item.timeSlot) + '</span></td>' +
          '<td><select class="yj-select" data-viewing-status="' + item.id + '" style="min-width:90px">' + options + '</select></td>' +
          '<td><span style="color:var(--moss);font-size:10px">' + esc(item.remark || '—') + '</span></td></tr>';
      });
      $('#viewingsTable').innerHTML = table(['房源', '预约人', '看房时间', '状态', '备注'], rows, '没有符合条件的预约');
      pager('#viewingsPager', data.total, data.pageNum, loadViewings);
    } catch (e) {
      $('#viewingsTable').innerHTML = YJ.ui.emptyState('预约加载失败', e.message, '<button class="yj-btn" id="viewingRetry">重试</button>');
      $('#viewingRetry') && $('#viewingRetry').addEventListener('click', () => loadViewings(state.pages.viewings));
    }
  }

  // ==================== 评价 ====================
  async function loadComments(page) {
    state.pages.comments = page || 1;
    $('#commentsTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const data = await YJ.api.get('/admin/comments?' + params({
        keyword: $('#commentKeyword').value.trim(),
        isShow: $('#commentShowFilter').value,
        pageNum: state.pages.comments,
        pageSize: PAGE_SIZE
      }));
      const rows = (data.list || []).map(item => {
        const shown = Number(item.isShow) === 1;
        return '<tr><td style="max-width:280px"><div style="color:var(--ink-soft);font-size:11px;line-height:1.55">' + esc(item.content) + '</div></td>' +
          '<td><a href="house.html?id=' + item.houseId + '" style="color:var(--teal)">' + esc(item.houseTitle || '房源 #' + item.houseId) + '</a><br><span style="color:var(--moss);font-size:10px">' + esc(item.nickname) + '</span></td>' +
          '<td>' + YJ.ui.stars(item.score) + '<br><span style="font-size:10px;color:var(--moss)">' + num(item.score) + '.0</span></td>' +
          '<td>' + badge(shown ? '公开展示' : '待审核', shown ? 'success' : 'warning') + '</td>' +
          '<td><div class="yj-table__actions"><button type="button" data-comment-toggle="' + item.id + '" data-show="' + (shown ? 0 : 1) + '">' + (shown ? '隐藏' : '公开') + '</button><button class="danger" type="button" data-comment-del="' + item.id + '">删除</button></div></td></tr>';
      });
      $('#commentsTable').innerHTML = table(['评价内容', '房源 / 昵称', '评分', '展示状态', '操作'], rows, '没有符合条件的评价');
      pager('#commentsPager', data.total, data.pageNum, loadComments);
    } catch (e) {
      $('#commentsTable').innerHTML = YJ.ui.emptyState('评价加载失败', e.message, '<button class="yj-btn" id="commentRetry">重试</button>');
      $('#commentRetry') && $('#commentRetry').addEventListener('click', () => loadComments(state.pages.comments));
    }
  }

  // ==================== 租客 ====================
  function userForm(user) {
    const u = user || {};
    const value = key => esc(String(u[key] === undefined || u[key] === null ? '' : u[key]));
    return '<form id="userForm"><div class="gao_admin-modal-grid">' +
      '<div class="yj-field"><label for="ufUsername">用户名</label><input class="yj-input" id="ufUsername" name="username" value="' + value('username') + '"' + (user ? ' readonly' : '') + ' placeholder="4-20 位字母 / 数字 / _"></div>' +
      '<div class="yj-field"><label for="ufNickname">昵称</label><input class="yj-input" id="ufNickname" name="nickname" value="' + value('nickname') + '" required></div>' +
      '<div class="yj-field"><label for="ufPhone">手机号</label><input class="yj-input" id="ufPhone" name="phone" value="' + value('phone') + '" maxlength="11"></div>' +
      '<div class="yj-field"><label for="ufEmail">邮箱</label><input class="yj-input" id="ufEmail" name="email" type="email" value="' + value('email') + '"></div>' +
      (user ? '' : '<div class="yj-field"><label for="ufPassword">初始密码</label><input class="yj-input" id="ufPassword" name="password" placeholder="留空默认 123456"></div>') +
      '<div class="yj-field"><label for="ufStatus">账号状态</label><select class="yj-select" id="ufStatus" name="status"><option value="1"' + (Number(u.status) !== 0 ? ' selected' : '') + '>正常</option><option value="0"' + (Number(u.status) === 0 ? ' selected' : '') + '>禁用</option></select></div>' +
      '</div><div style="display:flex;gap:10px;margin-top:18px"><button class="yj-btn yj-btn--coral" type="submit" id="userSubmit">' + (user ? '保存修改' : '创建账号') + '</button><button class="yj-btn yj-btn--ghost" type="button" data-modal-close>取消</button></div></form>';
  }

  // 打开用户表单（user）
  function openUserForm(user) {
    YJ.ui.openModal({
      title: user ? '编辑租客' : '新增租客',
      subtitle: user ? '账号 #' + user.id + ' · 用户名不可修改' : '未填写密码时默认使用 123456，登录后可自行修改',
      width: 'min(620px, 96vw)',
      body: userForm(user)
    });
    $('#userForm').addEventListener('submit', async event => {
      event.preventDefault();
      const data = {};
      new FormData($('#userForm')).forEach((value, key) => { data[key] = String(value).trim(); });
      data.status = Number(data.status);
      if (!data.nickname) {
        YJ.ui.toast('请填写昵称', 'error');
        return;
      }
      const button = $('#userSubmit');
      button.classList.add('is-loading');
      try {
        if (user) await YJ.api.put('/admin/users/' + user.id, data);
        else await YJ.api.post('/admin/users', data);
        YJ.ui.closeModal();
        YJ.ui.toast(user ? '租客资料已更新' : '租客账号已创建');
        await loadUsers(1);
        await loadDashboard();
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
        button.classList.remove('is-loading');
      }
    });
  }

  // 加载用户列表（page）
  async function loadUsers(page) {
    state.pages.users = page || 1;
    $('#usersTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const data = await YJ.api.get('/admin/users?' + params({
        keyword: $('#userKeyword').value.trim(),
        status: $('#userStatusFilter').value,
        pageNum: state.pages.users,
        pageSize: PAGE_SIZE
      }));
      state.userList = data.list || [];
      const rows = state.userList.map(user => {
        const active = Number(user.status) === 1;
        return '<tr><td><strong>' + esc(user.username) + '</strong><br><span style="color:var(--moss);font-size:10px">' + esc(user.nickname) + '</span></td>' +
          '<td>' + esc(user.phone || '—') + '<br><span style="color:var(--moss);font-size:10px">' + esc(user.email || '未绑定邮箱') + '</span></td>' +
          '<td>' + badge(active ? '正常' : '禁用', active ? 'success' : 'danger') + '</td>' +
          '<td>' + esc(YJ.ui.formatDate(user.createTime, true)) + '</td>' +
          '<td><div class="yj-table__actions"><button type="button" data-user-edit="' + user.id + '">编辑</button><button type="button" data-user-toggle="' + user.id + '" data-status="' + (active ? 0 : 1) + '">' + (active ? '禁用' : '启用') + '</button><button class="danger" type="button" data-user-del="' + user.id + '">删除</button></div></td></tr>';
      });
      $('#usersTable').innerHTML = table(['用户名 / 昵称', '联系方式', '状态', '注册时间', '操作'], rows, '没有符合条件的租客');
      pager('#usersPager', data.total, data.pageNum, loadUsers);
    } catch (e) {
      $('#usersTable').innerHTML = YJ.ui.emptyState('租客加载失败', e.message, '<button class="yj-btn" id="userRetry">重试</button>');
      $('#userRetry') && $('#userRetry').addEventListener('click', () => loadUsers(state.pages.users));
    }
  }

  // ==================== 需求 ====================
  async function loadDemands(page) {
    state.pages.demands = page || 1;
    $('#demandsTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const data = await YJ.api.get('/admin/demands?' + params({
        keyword: $('#demandKeyword').value.trim(),
        status: $('#demandStatusFilter').value,
        pageNum: state.pages.demands,
        pageSize: PAGE_SIZE
      }));
      const rows = (data.list || []).map(item => {
        const options = Object.keys(DEMAND_STATUS).map(key => '<option value="' + key + '"' + (Number(item.status) === Number(key) ? ' selected' : '') + '>' + DEMAND_STATUS[key][0] + '</option>').join('');
        return '<tr><td><strong>' + esc(item.district || '不限区域') + '</strong><br><span style="color:var(--moss);font-size:10px">' + esc(item.layout || '户型不限') + '</span></td>' +
          '<td>¥' + money(item.budgetMin) + ' - ' + money(item.budgetMax) + '</td>' +
          '<td>' + esc(item.demandType || '整租') + '<br><span style="color:var(--moss);font-size:10px">' + esc(item.contact || '—') + '</span></td>' +
          '<td><select class="yj-select" data-demand-status="' + item.id + '" style="min-width:86px">' + options + '</select></td>' +
          '<td style="max-width:240px;color:var(--moss);font-size:10px">' + esc(item.remark || '—') + '</td>' +
          '<td><div class="yj-table__actions"><button class="danger" type="button" data-demand-del="' + item.id + '">删除</button></div></td></tr>';
      });
      $('#demandsTable').innerHTML = table(['区域 / 户型', '预算', '类型 / 联系人', '状态', '备注', '操作'], rows, '没有符合条件的需求');
      pager('#demandsPager', data.total, data.pageNum, loadDemands);
    } catch (e) {
      $('#demandsTable').innerHTML = YJ.ui.emptyState('需求加载失败', e.message, '<button class="yj-btn" id="demandRetry">重试</button>');
      $('#demandRetry') && $('#demandRetry').addEventListener('click', () => loadDemands(state.pages.demands));
    }
  }

  // ==================== 服务记录 ====================
  async function loadAi() {
    $('#aiRuns').innerHTML = '<div class="yj-skeleton" style="height:60px"></div>';
    try {
      const [meta, runs, houses] = await Promise.all([
        YJ.api.get('/admin/ai-meta'),
        YJ.api.get('/admin/ai-runs?' + params({ pageNum: 1, pageSize: 8 })),
        YJ.api.get('/admin/houses?' + params({ pageNum: 1, pageSize: 20, status: 1 }))
      ]);
      const usage = meta.usage || [];
      const maxTokens = Math.max(1, ...usage.map(item => num(pick(item, 'tokens'))));
      $('#aiKnowledgeList').innerHTML =
        '<div class="gao_ai-knowledge__item">已整理租房知识 <strong>' + num(meta.chunks) + '</strong> 条，选房建议会参考相关内容</div>' +
        usage.map(item => {
          const name = String(pick(item, 'name', ''));
          const runsCount = num(pick(item, 'runs'));
          const tokens = num(pick(item, 'tokens'));
          return '<div class="gao_ai-knowledge__item"><div style="display:flex;justify-content:space-between;gap:8px"><span>' + esc(FEATURE_NAME[name] || name) + '</span><span>' + runsCount + ' 次</span></div><div style="height:3px;background:rgba(247,243,234,.13);margin:5px 0 4px"><i style="display:block;height:3px;width:' + Math.max(6, tokens / maxTokens * 100) + '%;background:var(--coral-soft)"></i></div><span>服务用量 ' + money(tokens) + '</span></div>';
        }).join('');
      const runList = (runs.list || []);
      $('#aiRuns').innerHTML = runList.length ? runList.map(run =>
        '<div class="gao_ai-run"><span class="gao_ai-run__feature">' + esc(FEATURE_NAME[run.feature] || run.feature) + '</span>' +
        '<div><strong style="font-size:11px">' + (run.status === 'success' ? '服务已完成' : '服务未完成') + '</strong><div class="gao_ai-run__meta">' + num(run.latencyMs) + ' 毫秒 · ' + esc(YJ.ui.formatDate(run.createTime, true)) + '</div></div>' +
        '<span class="gao_ai-run__status" style="background:' + (run.status === 'success' ? 'var(--success)' : 'var(--coral)') + '"></span></div>'
      ).join('') : YJ.ui.emptyState('还没有服务记录', '使用帮你选房或合同检查后，就能在这里看到完成情况。', '');
      const houseList = (houses.list || []);
      state.aiHouses = houseList;
      $('#insightHouse').innerHTML = '<option value="">全部公开评价</option>' + houseList.map(house =>
        '<option value="' + house.id + '">' + esc(house.title) + '</option>').join('');
      $('#copyHouse').innerHTML = houseList.map(house =>
        '<option value="' + house.id + '">' + esc(house.title) + '</option>').join('');
    } catch (e) {
      $('#aiRuns').innerHTML = YJ.ui.emptyState('服务记录加载失败', e.message, '<button class="yj-btn" id="aiRetry">重试</button>');
      $('#aiRetry') && $('#aiRetry').addEventListener('click', loadAi);
    }
  }

  $('#insightForm').addEventListener('submit', async event => {
    event.preventDefault();
    const houseId = $('#insightHouse').value;
    const button = $('#insightSubmit');
    button.classList.add('is-loading');
    $('#insightResult').innerHTML = '<div class="yj-skeleton" style="height:60px"></div>';
    try {
      const data = await YJ.api.post('/admin/ai/insight', houseId ? { houseId: Number(houseId) } : {});
      const sentiment = { positive: ['整体正面', 'success'], neutral: ['中性', 'sand'], negative: ['偏负面', 'danger'] }[data.overallSentiment] || ['中性', 'sand'];
      const list = (title, items) => '<div style="margin-top:7px"><strong>' + title + '</strong><ul style="margin:3px 0 0 16px;padding:0">' + (items || []).map(item => '<li>' + esc(item) + '</li>').join('') + '</ul></div>';
      $('#insightResult').innerHTML = '<div style="display:flex;align-items:center;gap:8px;margin-bottom:6px">' + badge(sentiment[0], sentiment[1]) + '<strong style="font-family:var(--serif);font-size:18px">' + num(data.score) + '</strong><span style="color:var(--moss);font-size:10px">/ 100 · ' + num(data.commentCount) + ' 条评价</span></div>' +
        '<p style="margin:0;color:var(--ink-soft)">' + esc(data.summary) + '</p>' +
        list('优点', data.pros) + list('问题', data.cons) + list('运营建议', data.suggestions) +
        '<p style="margin-top:8px;color:var(--moss);font-size:9px">结果已生成，请结合实际需求参考。</p>';
      YJ.ui.toast('洞察已生成');
    } catch (e) {
      $('#insightResult').innerHTML = '<p style="color:var(--coral)">' + esc(e.message) + '</p>';
      YJ.ui.toast(e.message, 'error');
    } finally {
      button.classList.remove('is-loading');
    }
  });

  $('#copyForm').addEventListener('submit', async event => {
    event.preventDefault();
    const house = state.aiHouses.find(item => String(item.id) === $('#copyHouse').value);
    if (!house) {
      YJ.ui.toast('请先选择一套房源', 'error');
      return;
    }
    const button = $('#copySubmit');
    button.classList.add('is-loading');
    $('#copyResult').innerHTML = '<div class="yj-skeleton" style="height:50px"></div>';
    try {
      const data = await YJ.api.post('/admin/ai/copy', {
        title: house.title,
        district: house.district,
        layout: house.layout,
        area: house.area,
        monthlyRent: house.monthlyRent,
        tags: house.tags,
        highlights: house.highlights,
        metroLine: house.metroLine,
        metroStation: house.metroStation,
        metroDistance: house.metroDistance
      });
      $('#copyResult').innerHTML =
        '<div style="margin-bottom:6px"><strong>标题候选</strong><ol style="margin:4px 0 0 17px;padding:0">' + (data.titles || []).map(title => '<li>' + esc(title) + '</li>').join('') + '</ol></div>' +
        '<div style="margin-top:8px"><strong>副标题</strong><p style="margin:2px 0 0">' + esc(data.subtitle || '—') + '</p></div>' +
        '<div style="margin-top:8px"><strong>房源介绍</strong><p style="margin:2px 0 0">' + esc(data.intro || '—') + '</p></div>' +
        '<div style="margin-top:8px"><strong>建议标签</strong><p style="margin:3px 0 0">' + (data.tags || []).map(tag => '<span class="yj-badge" style="margin-right:4px">' + esc(tag) + '</span>').join('') + '</p></div>' +
        '<p style="margin-top:8px;color:var(--moss);font-size:9px">结果已生成，请结合实际需求参考。</p>';
      YJ.ui.toast('房源文案已生成');
      await loadAi();
    } catch (e) {
      $('#copyResult').innerHTML = '<p style="color:var(--coral)">' + esc(e.message) + '</p>';
      YJ.ui.toast(e.message, 'error');
    } finally {
      button.classList.remove('is-loading');
    }
  });

  // ==================== 事件绑定 ====================
  $('#houseAdd').addEventListener('click', () => openHouseForm(null));
  $('#houseTypeManage').addEventListener('click', openTypeManager);
  $('#userAdd').addEventListener('click', () => openUserForm(null));

  // 绑定搜索（inputId, selectId, buttonId, loader）
  function bindSearch(inputId, selectId, buttonId, loader) {
    $(buttonId).addEventListener('click', () => loader(1));
    $(inputId).addEventListener('keydown', event => {
      if (event.key === 'Enter') {
        event.preventDefault();
        loader(1);
      }
    });
    if (selectId) $(selectId).addEventListener('change', () => loader(1));
  }

  bindSearch('#houseKeyword', '#houseStatusFilter', '#houseSearch', loadHouses);
  bindSearch('#orderKeyword', '#orderStatusFilter', '#orderSearch', loadOrders);
  bindSearch('#viewingKeyword', '#viewingStatusFilter', '#viewingSearch', loadViewings);
  bindSearch('#commentKeyword', '#commentShowFilter', '#commentSearch', loadComments);
  bindSearch('#userKeyword', '#userStatusFilter', '#userSearch', loadUsers);
  bindSearch('#demandKeyword', '#demandStatusFilter', '#demandSearch', loadDemands);

  $('#housesTable').addEventListener('click', async event => {
    const edit = event.target.closest('[data-house-edit]');
    const toggle = event.target.closest('[data-house-toggle]');
    const del = event.target.closest('[data-house-del]');
    if (edit) {
      const house = state.houseList.find(item => String(item.id) === edit.dataset.houseEdit);
      if (house) openHouseForm(house);
      return;
    }
    if (toggle) {
      const id = toggle.dataset.houseToggle;
      const target = Number(toggle.dataset.status);
      try {
        await YJ.api.put('/admin/houses/status', { id: Number(id), status: target });
        YJ.ui.toast(target === 1 ? '房源已上架' : '房源已下架');
        await loadHouses(state.pages.houses);
        await loadDashboard();
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
      }
      return;
    }
    if (del) {
      const confirmed = await YJ.ui.confirmDialog({ title: '删除房源', message: '删除后该房源将从门户和后台列表移除，相关业务数据请提前备份。', danger: true });
      if (!confirmed) return;
      try {
        await YJ.api.del('/admin/houses/' + del.dataset.houseDel);
        YJ.ui.toast('房源已删除');
        await loadHouses(state.pages.houses);
        await loadDashboard();
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
      }
    }
  });

  $('#ordersTable').addEventListener('change', async event => {
    const select = event.target.closest('[data-order-status]');
    if (!select) return;
    try {
      await YJ.api.put('/admin/orders/status', { id: Number(select.dataset.orderStatus), status: Number(select.value) });
      YJ.ui.toast('订单状态已更新');
      await loadDashboard();
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
      await loadOrders(state.pages.orders);
    }
  });
  $('#ordersTable').addEventListener('click', async event => {
    const del = event.target.closest('[data-order-del]');
    if (!del) return;
    const confirmed = await YJ.ui.confirmDialog({ title: '删除订单', message: '删除后不可恢复，建议只修改状态而不是删除。', danger: true });
    if (!confirmed) return;
    try {
      await YJ.api.del('/admin/orders/' + del.dataset.orderDel);
      YJ.ui.toast('订单已删除');
      await loadOrders(state.pages.orders);
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
    }
  });

  $('#viewingsTable').addEventListener('change', async event => {
    const select = event.target.closest('[data-viewing-status]');
    if (!select) return;
    try {
      await YJ.api.put('/admin/viewings/status', { id: Number(select.dataset.viewingStatus), status: Number(select.value) });
      YJ.ui.toast('预约状态已更新');
      await loadDashboard();
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
      await loadViewings(state.pages.viewings);
    }
  });

  $('#commentsTable').addEventListener('click', async event => {
    const toggle = event.target.closest('[data-comment-toggle]');
    const del = event.target.closest('[data-comment-del]');
    if (toggle) {
      try {
        await YJ.api.put('/admin/comments/show', { id: Number(toggle.dataset.commentToggle), isShow: Number(toggle.dataset.show) });
        YJ.ui.toast(Number(toggle.dataset.show) === 1 ? '评价已公开' : '评价已隐藏');
        await loadComments(state.pages.comments);
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
      }
      return;
    }
    if (del) {
      const confirmed = await YJ.ui.confirmDialog({ title: '删除评价', message: '评价会从房源详情页移除，确认删除？', danger: true });
      if (!confirmed) return;
      try {
        await YJ.api.del('/admin/comments/' + del.dataset.commentDel);
        YJ.ui.toast('评价已删除');
        await loadComments(state.pages.comments);
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
      }
    }
  });

  $('#usersTable').addEventListener('click', async event => {
    const edit = event.target.closest('[data-user-edit]');
    const toggle = event.target.closest('[data-user-toggle]');
    const del = event.target.closest('[data-user-del]');
    if (edit) {
      const user = state.userList.find(item => String(item.id) === edit.dataset.userEdit);
      if (user) openUserForm(user);
      return;
    }
    if (toggle) {
      try {
        await YJ.api.put('/admin/users/status', { id: Number(toggle.dataset.userToggle), status: Number(toggle.dataset.status) });
        YJ.ui.toast(Number(toggle.dataset.status) === 1 ? '账号已启用' : '账号已禁用');
        await loadUsers(state.pages.users);
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
      }
      return;
    }
    if (del) {
      const confirmed = await YJ.ui.confirmDialog({ title: '删除租客', message: '账号及其资料会被删除，关联订单与评价不会自动清理。', danger: true });
      if (!confirmed) return;
      try {
        await YJ.api.del('/admin/users/' + del.dataset.userDel);
        YJ.ui.toast('租客已删除');
        await loadUsers(state.pages.users);
        await loadDashboard();
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
      }
    }
  });

  $('#demandsTable').addEventListener('change', async event => {
    const select = event.target.closest('[data-demand-status]');
    if (!select) return;
    try {
      await YJ.api.put('/admin/demands/status', { id: Number(select.dataset.demandStatus), status: Number(select.value) });
      YJ.ui.toast('需求状态已更新');
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
      await loadDemands(state.pages.demands);
    }
  });
  $('#demandsTable').addEventListener('click', async event => {
    const del = event.target.closest('[data-demand-del]');
    if (!del) return;
    const confirmed = await YJ.ui.confirmDialog({ title: '删除需求', message: '删除后租客的求租信息不再展示，确认删除？', danger: true });
    if (!confirmed) return;
    try {
      await YJ.api.del('/admin/demands/' + del.dataset.demandDel);
      YJ.ui.toast('需求已删除');
      await loadDemands(state.pages.demands);
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
    }
  });

  // ==================== 小区 / 经纪人 / 内容 ====================
  async function loadCommunities(page) {
    state.pages.communities = page || 1;
    $('#communitiesTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const data = await YJ.api.get('/admin/communities?' + params({
        keyword: $('#communityKeyword').value.trim(),
        status: $('#communityStatusFilter').value,
        pageNum: state.pages.communities,
        pageSize: PAGE_SIZE
      }));
      const rows = (data.list || []).map(item => {
        const online = Number(item.status) === 1;
        return '<tr><td><a href="community.html?id=' + item.id + '" target="_blank" style="color:var(--teal);font-weight:500">' +
          esc(item.name) + '</a></td><td>' + esc(item.district) + ' · ' + esc(item.area || '') + '</td>' +
          '<td>' + esc(item.buildYear) + ' 年</td><td>¥' + money(item.avgUnitPrice) + ' /㎡</td>' +
          '<td>' + num(item.houseCount) + ' 套</td><td>' + badge(online ? '展示中' : '已下架', online ? 'success' : 'danger') + '</td>' +
          '<td><div class="yj-table__actions"><button type="button" data-community-toggle="' + item.id + '" data-status="' +
          (online ? 0 : 1) + '">' + (online ? '下架' : '上架') + '</button></div></td></tr>';
      });
      $('#communitiesTable').innerHTML = table(['小区', '区域 / 板块', '建成', '二手均价', '在租', '状态', '操作'], rows, '没有匹配的小区');
      pager('#communitiesPager', data.total, data.pageNum, loadCommunities);
    } catch (e) {
      $('#communitiesTable').innerHTML = YJ.ui.emptyState('小区加载失败', e.message, '<button class="yj-btn" id="communityRetry">重试</button>');
      $('#communityRetry') && $('#communityRetry').addEventListener('click', () => loadCommunities(1));
    }
  }

  // 加载经纪人列表（page）
  async function loadAgents(page) {
    state.pages.agents = page || 1;
    $('#agentsTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const data = await YJ.api.get('/admin/agents?' + params({
        keyword: $('#agentKeyword').value.trim(),
        status: $('#agentStatusFilter').value,
        pageNum: state.pages.agents,
        pageSize: PAGE_SIZE
      }));
      const rows = (data.list || []).map(item => {
        const online = Number(item.status) === 1;
        return '<tr><td><a href="agent.html?id=' + item.id + '" target="_blank" style="color:var(--teal);font-weight:500">' +
          esc(item.name) + '</a><br><span style="font-size:10px;color:var(--moss)">' + esc(item.title) + '</span></td>' +
          '<td>' + esc(item.district) + '<br><span style="font-size:10px;color:var(--moss)">' + esc(item.agency) + '</span></td>' +
          '<td>' + num(item.years) + ' 年 / ' + num(item.deals) + ' 单</td><td>★ ' + Number(item.rating || 0).toFixed(1) + '</td>' +
          '<td>' + num(item.houseCount) + ' 套</td><td>' + badge(online ? '在岗' : '已停用', online ? 'success' : 'danger') + '</td>' +
          '<td><div class="yj-table__actions"><button type="button" data-agent-toggle="' + item.id + '" data-status="' +
          (online ? 0 : 1) + '">' + (online ? '停用' : '恢复') + '</button></div></td></tr>';
      });
      $('#agentsTable').innerHTML = table(['姓名 / 职级', '区域 / 门店', '从业 / 成交', '评分', '在租', '状态', '操作'], rows, '没有匹配的经纪人');
      pager('#agentsPager', data.total, data.pageNum, loadAgents);
    } catch (e) {
      $('#agentsTable').innerHTML = YJ.ui.emptyState('经纪人加载失败', e.message, '<button class="yj-btn" id="agentRetry">重试</button>');
      $('#agentRetry') && $('#agentRetry').addEventListener('click', () => loadAgents(1));
    }
  }

  // 加载资讯列表（page）
  async function loadArticles(page) {
    state.pages.articles = page || 1;
    $('#articlesTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const data = await YJ.api.get('/admin/articles?' + params({
        keyword: $('#articleKeyword').value.trim(),
        category: $('#articleCategoryFilter').value,
        status: $('#articleStatusFilter').value,
        pageNum: state.pages.articles,
        pageSize: PAGE_SIZE
      }));
      const rows = (data.list || []).map(item => {
        const online = Number(item.status) === 1;
        return '<tr><td style="max-width:260px"><a href="article.html?id=' + item.id + '" target="_blank" style="color:var(--teal);font-weight:500">' +
          esc(item.title) + '</a><br><span style="font-size:10px;color:var(--moss)">' + esc(item.summary || '').slice(0, 40) + '</span></td>' +
          '<td>' + badge(item.category, 'sand') + '</td><td>' + esc(String(item.publishTime || '').slice(0, 10)) + '</td>' +
          '<td>' + num(item.views) + '</td><td>' + badge(online ? '已发布' : '已下架', online ? 'success' : 'danger') + '</td>' +
          '<td><div class="yj-table__actions"><button type="button" data-article-toggle="' + item.id + '" data-status="' +
          (online ? 0 : 1) + '">' + (online ? '下架' : '发布') + '</button>' +
          '<button class="danger" type="button" data-article-del="' + item.id + '">删除</button></div></td></tr>';
      });
      $('#articlesTable').innerHTML = table(['标题 / 摘要', '分类', '发布日期', '阅读', '状态', '操作'], rows, '没有匹配的文章');
      pager('#articlesPager', data.total, data.pageNum, loadArticles);
    } catch (e) {
      $('#articlesTable').innerHTML = YJ.ui.emptyState('内容加载失败', e.message, '<button class="yj-btn" id="articleRetry">重试</button>');
      $('#articleRetry') && $('#articleRetry').addEventListener('click', () => loadArticles(1));
    }
  }

  // 加载轮播列表
  async function loadBanners() {
    $('#bannersTable').innerHTML = '<div class="yj-skeleton" style="height:80px;margin:12px"></div>';
    try {
      const list = await YJ.api.get('/admin/banners') || [];
      const rows = list.map(item => {
        const online = Number(item.status) === 1;
        const cover = item.imageUrl
          ? '<img src="' + esc(item.imageUrl) + '" style="width:84px;height:48px;object-fit:cover;border-radius:8px" onerror="this.style.opacity=.3">'
          : '<span style="color:var(--moss)">无图</span>';
        return '<tr><td>' + cover + '</td>' +
          '<td style="max-width:240px"><strong>' + esc(item.title) + '</strong><br><span style="font-size:11px;color:var(--moss)">' + esc(item.subtitle || '') + '</span></td>' +
          '<td style="max-width:180px"><span style="font-size:11px;color:var(--moss)">' + esc(item.linkUrl || '') + '</span></td>' +
          '<td>' + num(item.sort) + '</td>' +
          '<td>' + badge(online ? '展示中' : '已下架', online ? 'success' : 'danger') + '</td>' +
          '<td><div class="yj-table__actions"><button type="button" data-banner-toggle="' + item.id + '" data-status="' +
          (online ? 0 : 1) + '">' + (online ? '下架' : '上架') + '</button>' +
          '<button class="danger" type="button" data-banner-del="' + item.id + '">删除</button></div></td></tr>';
      });
      $('#bannersTable').innerHTML = table(['配图', '标题 / 副标题', '跳转链接', '排序', '状态', '操作'], rows, '暂无轮播图');
    } catch (e) {
      $('#bannersTable').innerHTML = YJ.ui.emptyState('轮播图加载失败', e.message, '<button class="yj-btn" id="bannerRetry">重试</button>');
      $('#bannerRetry') && $('#bannerRetry').addEventListener('click', () => loadBanners());
    }
  }

  ['community', 'agent', 'article'].forEach(kind => {
    const searchBtn = document.getElementById(kind + 'Search');
    if (searchBtn) searchBtn.addEventListener('click', () => {
      if (kind === 'community') loadCommunities(1);
      if (kind === 'agent') loadAgents(1);
      if (kind === 'article') loadArticles(1);
    });
  });

  $('#communitiesTable') && $('#communitiesTable').addEventListener('click', async event => {
    const btn = event.target.closest('[data-community-toggle]');
    if (!btn) return;
    try {
      await YJ.api.put('/admin/communities/' + btn.dataset.communityToggle + '/status', { status: Number(btn.dataset.status) });
      YJ.ui.toast('小区状态已更新');
      loadCommunities(state.pages.communities);
    } catch (e) { YJ.ui.toast(e.message, 'error'); }
  });

  $('#agentsTable') && $('#agentsTable').addEventListener('click', async event => {
    const btn = event.target.closest('[data-agent-toggle]');
    if (!btn) return;
    try {
      await YJ.api.put('/admin/agents/' + btn.dataset.agentToggle + '/status', { status: Number(btn.dataset.status) });
      YJ.ui.toast('经纪人状态已更新');
      loadAgents(state.pages.agents);
    } catch (e) { YJ.ui.toast(e.message, 'error'); }
  });

  $('#articlesTable') && $('#articlesTable').addEventListener('click', async event => {
    const toggle = event.target.closest('[data-article-toggle]');
    if (toggle) {
      try {
        await YJ.api.put('/admin/articles/' + toggle.dataset.articleToggle + '/status', { status: Number(toggle.dataset.status) });
        YJ.ui.toast('文章状态已更新');
        loadArticles(state.pages.articles);
      } catch (e) { YJ.ui.toast(e.message, 'error'); }
      return;
    }
    const del = event.target.closest('[data-article-del]');
    if (!del) return;
    const confirmed = await YJ.ui.confirmDialog({ title: '删除文章', message: '删除后不可恢复，确定继续吗？', danger: true });
    if (!confirmed) return;
    try {
      await YJ.api.del('/admin/articles/' + del.dataset.articleDel);
      YJ.ui.toast('文章已删除');
      loadArticles(state.pages.articles);
    } catch (e) { YJ.ui.toast(e.message, 'error'); }
  });

  $('#bannersTable') && $('#bannersTable').addEventListener('click', async event => {
    const toggle = event.target.closest('[data-banner-toggle]');
    if (toggle) {
      try {
        await YJ.api.put('/admin/banners/' + toggle.dataset.bannerToggle + '/status', { status: Number(toggle.dataset.status) });
        YJ.ui.toast('轮播图状态已更新');
        loadBanners();
      } catch (e) { YJ.ui.toast(e.message, 'error'); }
      return;
    }
    const del = event.target.closest('[data-banner-del]');
    if (!del) return;
    const confirmed = await YJ.ui.confirmDialog({ title: '删除轮播图', message: '删除后不可恢复，确定继续吗？', danger: true });
    if (!confirmed) return;
    try {
      await YJ.api.del('/admin/banners/' + del.dataset.bannerDel);
      YJ.ui.toast('轮播图已删除');
      loadBanners();
    } catch (e) { YJ.ui.toast(e.message, 'error'); }
  });

  $('#adminRefresh').addEventListener('click', () => {
    if (state.panel === 'dashboard') loadDashboard();
    else if (state.panel === 'ai') loadAi();
    else if (LOADERS[state.panel]) LOADERS[state.panel](1);
  });

  $('#aiRefresh').addEventListener('click', loadAi);

  $('#adminLogout').addEventListener('click', async () => {
    const confirmed = await YJ.ui.confirmDialog({ title: '退出后台', message: '退出后会返回首页，需要时重新登录即可。' });
    if (!confirmed) return;
    YJ.api.clearAuth();
    location.href = 'index.html';
  });

  const LOADERS = {
    houses: loadHouses,
    orders: loadOrders,
    viewings: loadViewings,
    comments: loadComments,
    users: loadUsers,
    demands: loadDemands,
    communities: loadCommunities,
    agents: loadAgents,
    articles: loadArticles,
    banners: loadBanners,
    ai: loadAi
  };

  loadTypes();
  loadDashboard();
  const startPanel = new URLSearchParams(location.search).get('panel');
  if (startPanel && PANEL_META[startPanel] && startPanel !== 'dashboard') {
    showPanel(startPanel);
  }
})();
