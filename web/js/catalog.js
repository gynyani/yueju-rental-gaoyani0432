/*
 * 【文件说明】catalog.js
 * 职责：目录类页面：小区、经纪人、资讯、行情、房源对比的取数与渲染
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：communities/agents/articles/market/compare
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * catalog.js：小区库、小区详情、经纪人、资讯、行情与房源对比
 */
(function () {
  const $ = selector => document.querySelector(selector);
  const esc = YJ.ui.escapeHtml;
  const money = YJ.ui.money;
  const page = document.body.dataset.catalogPage || '';
  const city = YJ.city ? YJ.city.get() : { code: 'dalian', name: '大连' };
  const districts = ['中山区', '西岗区', '沙河口区', '甘井子区', '高新园区', '金州区', '旅顺口区', '开发区'];
  // 城市参数（params）
  function cityParams(params) { params.set('city', city.code); return params; }
  const AVATAR_COLORS = ['#0e3b36', '#c75b39', '#7c8f86', '#8a6a3f', '#175a50', '#9c4a33'];
  // 无封面时按 id 轮换兜底图，避免一列卡片全部落到同一张占位图上。
  const FALLBACK_COVERS = ['house-01.jpg', 'house-02.jpg', 'house-03.jpg', 'house-04.jpg',
    'house-05.jpg', 'house-06.jpg', 'house-07.jpg', 'house-08.jpg'].map(n => 'assets/images/' + n);
  // 兜底封面（id）
  function fallbackCover(id) {
    return FALLBACK_COVERS[(Number(id) || 0) % FALLBACK_COVERS.length];
  }

  // 标签组的（value, limit）
  function tagsOf(value, limit) {
    return String(value || '').split(',').map(tag => tag.trim()).filter(Boolean).slice(0, limit || 4);
  }

  // 徽标（text, type）
  function badge(text, type) {
    return '<span class="yj-badge' + (type ? ' yj-badge--' + type : '') + '">' + esc(text) + '</span>';
  }

  // 骨架屏（target, count）
  function skeleton(target, count) {
    const el = typeof target === 'string' ? $(target) : target;
    if (!el) return;
    el.innerHTML = Array.from({ length: count || 6 }).map(() =>
      '<div class="yj-skeleton yj-skeleton--card"></div>').join('');
  }

  // 分页（total, pageNum, pageSize, onChange）
  function pagination(total, pageNum, pageSize, onChange) {
    const pages = Math.max(1, Math.ceil(total / pageSize));
    const current = Math.min(Math.max(1, pageNum), pages);
    const buttons = ['<button type="button" data-page="' + (current - 1) + '"' +
      (current <= 1 ? ' disabled' : '') + '>上一页</button>'];
    const start = Math.max(1, current - 2);
    const end = Math.min(pages, start + 4);
    for (let i = start; i <= end; i++) {
      buttons.push('<button type="button" data-page="' + i + '" class="' +
        (i === current ? 'is-active' : '') + '">' + i + '</button>');
    }
    buttons.push('<button type="button" data-page="' + (current + 1) + '"' +
      (current >= pages ? ' disabled' : '') + '>下一页</button>');
    buttons.push('<span class="yj-pagination__info">共 ' + total + ' 条 · ' + pages + ' 页</span>');
    return '<div class="yj-pagination" data-pagination>' + buttons.join('') + '</div>';
  }

  // 绑定分页控件（container, loader）
  function bindPager(container, loader) {
    const el = typeof container === 'string' ? $(container) : container;
    if (!el) return;
    el.addEventListener('click', event => {
      const btn = event.target.closest('button[data-page]');
      if (!btn || btn.disabled) return;
      const target = Number(btn.dataset.page);
      if (target > 0) loader(target);
    });
  }

  // 日期文字（value）
  function dateText(value) {
    return value ? String(value).slice(0, 10) : '';
  }

  // 填充区县标签块组（selector, dataKey, onPick）
  async function fillDistrictChips(selector, dataKey, onPick) {
    const first = document.querySelector(selector);
    if (!first) return;
    const container = first.parentElement;
    try {
      const meta = await YJ.api.get('/portal/meta?city=' + encodeURIComponent(city.code));
      const districts = (meta.districts || []).map(item => item.name);
      container.innerHTML = '<button class="is-active" type="button" data-' + dataKey + '="">不限</button>' +
        districts.map(name => '<button type="button" data-' + dataKey + '="' + esc(name) + '">' + esc(name) + '</button>').join('');
      container.querySelectorAll('[data-' + dataKey + ']').forEach(btn => {
        btn.addEventListener('click', () => onPick(btn.getAttribute('data-' + dataKey) || ''));
      });
    } catch (e) {
      // 保持静态兜底
    }
  }

  // 小区卡片（item）
  function communityCard(item) {
    const tags = tagsOf(item.tags, 3);
    return '<article class="gao_community-card reveal">' +
      '<div class="gao_community-card__media">' +
      '<a href="community.html?id=' + item.id + '"><img src="' + esc(item.coverImg || fallbackCover(item.id)) +
      '" alt="' + esc(item.name) + '" loading="lazy"></a>' +
      '<span class="yj-badge">' + esc(item.district) + '</span></div>' +
      '<div class="gao_community-card__body">' +
      '<h3><a href="community.html?id=' + item.id + '">' + esc(item.name) + '</a></h3>' +
      '<div class="gao_community-card__meta"><span>' + esc(item.area || '') + '</span>' +
      '<span>' + (item.buildYear || '—') + ' 年建成</span><span>' + esc(item.metroStation || '') + '</span></div>' +
      '<div class="gao_community-card__stats">' +
      '<div><b>' + money(item.avgUnitPrice) + '</b><small>二手均价 元/㎡</small></div>' +
      '<div><b>' + money(item.rentAvg) + '</b><small>在租套均 元/月</small></div></div>' +
      '<div class="gao_community-card__tags">' + badge('在租 ' + (item.houseCount || 0) + ' 套') +
      tags.map(tag => badge(tag)).join('') + '</div></div></article>';
  }

  // 经纪人卡片（item）
  function agentCard(item) {
    const avatar = esc(String(item.name || '悦').slice(0, 1));
    const color = AVATAR_COLORS[(item.id || 0) % AVATAR_COLORS.length];
    return '<article class="gao_agent-card reveal">' +
      '<div class="gao_agent-card__head">' +
      '<span class="gao_agent-card__avatar" style="background:' + color + '">' + avatar + '</span>' +
      '<div><h3><a href="agent.html?id=' + item.id + '">' + esc(item.name) + '</a></h3>' +
      '<p>' + esc(item.title || '租赁顾问') + ' · ' + esc(item.agency || '') + '</p></div></div>' +
      '<div class="gao_agent-card__stats">' +
      '<div><b>' + (item.years || 0) + '</b><small>从业年</small></div>' +
      '<div><b>' + (item.deals || 0) + '</b><small>累计成交</small></div>' +
      '<div><b>' + (item.houseCount || 0) + '</b><small>在租房源</small></div></div>' +
      '<div class="gao_agent-card__foot"><span class="gao_agent-card__score">★ ' +
      Number(item.rating || 0).toFixed(1) + '</span>' + badge(item.district) + '</div>' +
      '<a class="yj-btn yj-btn--ghost yj-btn--sm" href="agent.html?id=' + item.id + '">查看在租房源</a>' +
      '</article>';
  }

  // 资讯行（item, feature）
  function articleRow(item, feature) {
    if (feature) {
      return '<div class="gao_article-feature reveal">' +
        '<div class="gao_article-feature__copy"><span class="yj-eyebrow">Cover Story</span>' +
        '<h2><a href="article.html?id=' + item.id + '">' + esc(item.title) + '</a></h2>' +
        '<p>' + esc(item.summary || '') + '</p>' +
        '<div style="display:flex;gap:10px;align-items:center;margin-top:18px;flex-wrap:wrap">' +
        badge(item.category) + badge(dateText(item.publishTime), 'sand') +
        '<span style="color:rgba(247,243,234,.7);font-size:11px">' + (item.views || 0) + ' 次阅读</span></div></div>' +
        '<div class="gao_article-feature__media"><img src="' + esc(item.coverImg || fallbackCover(item.id)) +
        '" alt="' + esc(item.title) + '"></div></div>';
    }
    return '<article class="gao_article-row reveal">' +
      '<div class="gao_article-row__thumb"><a href="article.html?id=' + item.id + '">' +
      '<img src="' + esc(item.coverImg || fallbackCover(item.id)) + '" alt="' + esc(item.title) +
      '" loading="lazy"></a></div>' +
      '<div class="gao_article-row__body">' + badge(item.category) +
      '<h3><a href="article.html?id=' + item.id + '">' + esc(item.title) + '</a></h3>' +
      '<p>' + esc(item.summary || '') + '</p></div>' +
      '<div class="gao_article-row__meta"><span>' + dateText(item.publishTime) + '</span>' +
      '<span>' + (item.views || 0) + ' 阅读</span><span>' + esc(item.author || '') + '</span></div></article>';
  }

  // ==================== 小区列表 ====================
  function initCommunities() {
    const grid = $('#communityGrid');
    const pager = $('#communityPager');
    const count = $('#communityCount');
    const state = { keyword: '', district: '', sort: 'default', page: 1, size: 12 };
    const q = new URLSearchParams(location.search);
    state.keyword = q.get('keyword') || '';
    state.district = q.get('district') || '';
    state.sort = q.get('sort') || 'default';
    state.page = Number(q.get('page') || 1);
    if ($('#communityKeyword')) $('#communityKeyword').value = state.keyword;
    if ($('#communitySort')) $('#communitySort').value = state.sort;

    // 同步标签块组
    function syncChips() {
      document.querySelectorAll('[data-community-district]').forEach(btn => {
        btn.classList.toggle('is-active', (btn.dataset.communityDistrict || '') === state.district);
      });
    }

    // 写入地址
    function writeUrl() {
      const params = new URLSearchParams();
      if (state.keyword) params.set('keyword', state.keyword);
      if (state.district) params.set('district', state.district);
      if (state.sort !== 'default') params.set('sort', state.sort);
      if (state.page > 1) params.set('page', state.page);
      history.replaceState(null, '', location.pathname + (params.toString() ? '?' + params : ''));
    }

    // 加载（target）
    async function load(target) {
      state.page = target || 1;
      syncChips();
      writeUrl();
      skeleton(grid, 6);
      const params = new URLSearchParams({ pageNum: state.page, pageSize: state.size });
      if (state.keyword) params.set('keyword', state.keyword);
      if (state.district) params.set('district', state.district);
      if (state.sort && state.sort !== 'default') params.set('sort', state.sort);
      params.set('city', city.code);
      try {
        const data = await YJ.api.get('/portal/communities?' + params);
        if (count) count.textContent = data.total;
        grid.innerHTML = data.list.length ? data.list.map(communityCard).join('') :
          YJ.ui.emptyState('没有匹配的小区', '换个区域或关键词试试。');
        pager.innerHTML = pagination(data.total, state.page, state.size);
        YJ.ui.initReveal && YJ.ui.initReveal();
      } catch (error) {
        grid.innerHTML = YJ.ui.emptyState('小区加载失败', error.message);
      }
    }

    document.querySelectorAll('[data-community-district]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.district = btn.dataset.communityDistrict || '';
        load(1);
      });
    });
    $('#communitySort') && $('#communitySort').addEventListener('change', event => {
      state.sort = event.target.value;
      load(1);
    });
    $('#communitySearch') && $('#communitySearch').addEventListener('click', () => {
      state.keyword = $('#communityKeyword').value.trim();
      load(1);
    });
    $('#communityKeyword') && $('#communityKeyword').addEventListener('keydown', event => {
      if (event.key === 'Enter') {
        event.preventDefault();
        state.keyword = event.target.value.trim();
        load(1);
      }
    });
    $('#communityReset') && $('#communityReset').addEventListener('click', () => {
      state.keyword = '';
      state.district = '';
      state.sort = 'default';
      $('#communityKeyword').value = '';
      $('#communitySort').value = 'default';
      load(1);
    });
    bindPager(pager, load);
    fillDistrictChips('[data-community-district]', 'community-district', value => {
      state.district = value;
      load(1);
    });
    load(state.page);
  }

  // ==================== 小区详情 ====================
  function initCommunityDetail() {
    const id = new URLSearchParams(location.search).get('id') || '1';
    const main = $('#communityDetail');
    skeleton(main, 2);
    YJ.api.get('/portal/communities/' + encodeURIComponent(id)).then(data => {
      const c = data.community;
      const houses = data.houses || [];
      const tags = tagsOf(c.tags, 6);
      main.innerHTML = '<div class="gao_profile">' +
        '<div class="gao_profile__main"><span class="yj-eyebrow">Community Profile</span>' +
        '<h1>' + esc(c.name) + '</h1>' +
        '<p class="gao_profile__lead">' + esc(c.intro) + '</p>' +
        '<div class="gao_community-card__meta" style="margin-top:10px">' +
        '<span>' + esc(c.district) + ' · ' + esc(c.area) + '</span><span>' + esc(c.address) + '</span>' +
        '<span>' + esc(c.metroLine) + esc(c.metroStation) + ' ' + c.metroDistance + ' 米</span></div>' +
        '<div class="gao_fact-grid">' +
        fact('二手均价', money(c.avgUnitPrice) + ' 元/㎡') + fact('在租套均', money(c.rentAvg) + ' 元/月') +
        fact('建成年代', c.buildYear + ' 年') + fact('楼栋 / 户数', c.buildingCount + ' / ' + c.householdCount) +
        fact('绿化 / 车位', Number(c.greenRate).toFixed(1) + '% / ' + Number(c.parkingRate).toFixed(0) + '%') +
        fact('物业费', Number(c.propertyFee).toFixed(1) + ' 元/㎡·月') +
        '</div>' +
        '<div class="gao_trend-wrap"><div class="gao_chart-card"><h3>近 12 个月租金走势</h3>' +
        '<p>' + esc(c.district) + ' 板块样本，单位：元/月</p><canvas id="communityTrend"></canvas></div></div>' +
        '<div style="margin-top:28px"><div class="gao_section__head" style="margin-bottom:14px">' +
        '<div><span class="yj-eyebrow">On Rent</span><h2 style="font-size:26px;margin-top:8px">小区在租房源</h2></div>' +
        '<a class="gao_section__link" href="houses.html?communityId=' + c.id + '">查看全部 <span>→</span></a></div>' +
        '<div class="gao_list-grid" id="communityHouses"></div></div></div>' +
        '<aside class="gao_profile__aside"><h3>看房与费用</h3>' +
        '<p>' + esc(c.developer) + '开发，' + esc(c.propertyCompany) + '管理。以下房源支持线上预约，费用以合同为准。</p>' +
        '<div class="gao_agent-line"><span class="gao_agent-card__avatar">' +
        esc(String(c.name).slice(0, 1)) + '</span><div><b style="color:var(--paper)">' +
        (c.houseCount || 0) + ' 套在租</b><p style="margin:0">覆盖 ' + tags.length + ' 个社区标签</p></div></div>' +
        tags.map(tag => '<span class="yj-badge yj-badge--sand" style="margin:0 4px 6px 0">' + esc(tag) + '</span>').join('') +
        '<a class="yj-btn yj-btn--coral" href="houses.html?communityId=' + c.id + '">筛选该小区房源</a>' +
        '<a class="yj-btn yj-btn--light" href="ai-advisor.html?community=' + c.id + '">帮我挑一挑</a>' +
        '</aside></div>';
      $('#communityHouses').innerHTML = houses.length ? YJ.ui.houseCards(houses) :
        YJ.ui.emptyState('当前没有在租房源', '可以先收藏小区，等新房源上架。');
      drawTrend($('#communityTrend'), data.trend || []);
      YJ.ui.initReveal && YJ.ui.initReveal();
    }).catch(error => {
      main.innerHTML = YJ.ui.emptyState('小区不存在', error.message);
    });
  }

  // 事实项（label, value）
  function fact(label, value) {
    return '<div class="gao_fact"><small>' + esc(label) + '</small><b>' + esc(String(value)) + '</b></div>';
  }

  // 绘制走势（canvas, points）
  function drawTrend(canvas, points) {
    if (!canvas || !points.length) return;
    const rect = canvas.getBoundingClientRect();
    const ratio = window.devicePixelRatio || 1;
    canvas.width = Math.round(rect.width * ratio);
    canvas.height = Math.round(rect.height * ratio);
    const ctx = canvas.getContext('2d');
    ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
    const w = rect.width;
    const h = rect.height;
    const pad = { left: 42, right: 14, top: 16, bottom: 28 };
    const plotW = w - pad.left - pad.right;
    const plotH = h - pad.top - pad.bottom;
    const values = points.map(point => Number(point.rent || 0));
    const max = Math.max(...values) + 200;
    const min = Math.max(0, Math.min(...values) - 200);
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
      const value = Math.round(max - (max - min) * i / 4);
      ctx.fillText(String(value), 4, y + 3);
    }
    const x = index => pad.left + (points.length <= 1 ? plotW / 2 : plotW * index / (points.length - 1));
    const y = value => pad.top + plotH - plotH * (value - min) / Math.max(1, max - min);
    ctx.beginPath();
    values.forEach((value, index) => {
      if (index === 0) ctx.moveTo(x(index), y(value));
      else ctx.lineTo(x(index), y(value));
    });
    ctx.strokeStyle = '#C75B39';
    ctx.lineWidth = 2;
    ctx.stroke();
    ctx.fillStyle = 'rgba(199,91,57,.08)';
    ctx.beginPath();
    values.forEach((value, index) => {
      if (index === 0) ctx.moveTo(x(index), y(value));
      else ctx.lineTo(x(index), y(value));
    });
    ctx.lineTo(x(values.length - 1), pad.top + plotH);
    ctx.lineTo(x(0), pad.top + plotH);
    ctx.closePath();
    ctx.fill();
    ctx.fillStyle = '#C75B39';
    values.forEach((value, index) => {
      ctx.beginPath();
      ctx.arc(x(index), y(value), 2.6, 0, Math.PI * 2);
      ctx.fill();
    });
    ctx.fillStyle = '#7C8F86';
    points.forEach((point, index) => {
      if (index % 2 !== 0 && points.length > 6) return;
      ctx.fillText(String(point.month || '').slice(2), x(index) - 12, h - 8);
    });
  }

  // ==================== 经纪人 ====================
  function initAgents() {
    const grid = $('#agentGrid');
    const pager = $('#agentPager');
    const count = $('#agentCount');
    const state = { keyword: '', district: '', page: 1, size: 12 };
    const q = new URLSearchParams(location.search);
    state.keyword = q.get('keyword') || '';
    state.district = q.get('district') || '';
    state.page = Number(q.get('page') || 1);

    // 同步标签块组
    function syncChips() {
      document.querySelectorAll('[data-agent-district]').forEach(btn => {
        btn.classList.toggle('is-active', (btn.dataset.agentDistrict || '') === state.district);
      });
    }

    // 加载（target）
    async function load(target) {
      state.page = target || 1;
      syncChips();
      skeleton(grid, 6);
      const params = new URLSearchParams({ pageNum: state.page, pageSize: state.size });
      if (state.keyword) params.set('keyword', state.keyword);
      if (state.district) params.set('district', state.district);
      const history = new URLSearchParams();
      if (state.keyword) history.set('keyword', state.keyword);
      if (state.district) history.set('district', state.district);
      history.set('city', city.code);
      if (state.page > 1) history.set('page', state.page);
      history.set('city', city.code);
      window.history.replaceState(null, '', location.pathname + (history.toString() ? '?' + history : ''));
      try {
        params.set('city', city.code);
        const data = await YJ.api.get('/portal/agents?' + params);
        if (count) count.textContent = data.total;
        grid.innerHTML = data.list.length ? data.list.map(agentCard).join('') :
          YJ.ui.emptyState('没有匹配的经纪人', '换个区域看看。');
        pager.innerHTML = pagination(data.total, state.page, state.size);
        YJ.ui.initReveal && YJ.ui.initReveal();
      } catch (error) {
        grid.innerHTML = YJ.ui.emptyState('加载失败', error.message);
      }
    }

    document.querySelectorAll('[data-agent-district]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.district = btn.dataset.agentDistrict || '';
        load(1);
      });
    });
    $('#agentSearch') && $('#agentSearch').addEventListener('click', () => {
      state.keyword = $('#agentKeyword').value.trim();
      load(1);
    });
    $('#agentKeyword') && $('#agentKeyword').addEventListener('keydown', event => {
      if (event.key === 'Enter') {
        event.preventDefault();
        state.keyword = event.target.value.trim();
        load(1);
      }
    });
    bindPager(pager, load);
    fillDistrictChips('[data-agent-district]', 'agent-district', value => {
      state.district = value;
      load(1);
    });
    load(state.page);
  }

  // 初始化经纪人详情
  function initAgentDetail() {
    const id = new URLSearchParams(location.search).get('id') || '1';
    const main = $('#agentDetail');
    YJ.api.get('/portal/agents/' + encodeURIComponent(id)).then(data => {
      const agent = data.agent;
      const houses = data.houses || [];
      main.innerHTML = '<div class="gao_profile"><div class="gao_profile__main">' +
        '<span class="yj-eyebrow">经纪人档案</span>' +
        '<div style="display:flex;align-items:center;gap:18px;margin-top:14px">' +
        '<span class="gao_agent-card__avatar" style="width:82px;height:82px;font-size:38px">' +
        esc(String(agent.name).slice(0, 1)) + '</span><div><h1 style="font-size:34px">' + esc(agent.name) + '</h1>' +
        '<p style="color:var(--moss)">' + esc(agent.title) + ' · ' + esc(agent.agency) + '</p></div></div>' +
        '<p class="gao_profile__lead" style="margin-top:18px">' + esc(agent.intro) + '</p>' +
        '<div class="gao_fact-grid">' + fact('服务区域', agent.district) + fact('从业年限', agent.years + ' 年') +
        fact('累计成交', agent.deals + ' 单') + fact('租客评分', Number(agent.rating).toFixed(1) + ' / 5.0') +
        fact('在租房源', (agent.houseCount || 0) + ' 套') + fact('联系电话', agent.phone) + '</div>' +
        '<div style="margin-top:28px"><span class="yj-eyebrow">On Rent</span>' +
        '<h2 style="font-size:26px;margin:8px 0 16px">TA 维护的房源</h2>' +
        '<div class="gao_list-grid" id="agentHouses"></div></div></div>' +
        '<aside class="gao_profile__aside"><h3>服务承诺</h3>' +
        '<p>看房前先确认费用与押付方式；不虚构房源；合同条款逐条解释。平台保留预约与沟通记录。</p>' +
        '<div class="gao_agent-line"><span class="gao_agent-card__avatar">悦</span><div>' +
        '<b style="color:var(--paper)">悦居认证</b><p style="margin:0">身份与门店信息已核验</p></div></div>' +
        '<a class="yj-btn yj-btn--coral" href="houses.html?district=' + encodeURIComponent(agent.district) + '">看该区域房源</a>' +
        '<a class="yj-btn yj-btn--light" href="demand.html">提交求租需求</a></aside></div>';
      $('#agentHouses').innerHTML = houses.length ? YJ.ui.houseCards(houses) :
        YJ.ui.emptyState('暂无可展示房源', '可以先看看同区域其他房源。');
      YJ.ui.initReveal && YJ.ui.initReveal();
    }).catch(error => {
      main.innerHTML = YJ.ui.emptyState('经纪人不存在', error.message);
    });
  }

  // ==================== 资讯 ====================
  function initArticles() {
    const list = $('#articleList');
    const feature = $('#articleFeature');
    const pager = $('#articlePager');
    const count = $('#articleCount');
    const state = { category: '', keyword: '', page: 1, size: 10 };
    const q = new URLSearchParams(location.search);
    state.category = q.get('category') || '';
    state.keyword = q.get('keyword') || '';
    state.page = Number(q.get('page') || 1);
    if ($('#articleKeyword')) $('#articleKeyword').value = state.keyword;

    // 同步标签块组
    function syncChips() {
      document.querySelectorAll('[data-article-category]').forEach(btn => {
        btn.classList.toggle('is-active', (btn.dataset.articleCategory || '') === state.category);
      });
    }

    // 加载（target, withFeature）
    async function load(target, withFeature) {
      state.page = target || 1;
      syncChips();
      skeleton(list, 5);
      const params = new URLSearchParams({ pageNum: state.page, pageSize: state.size });
      if (state.category) params.set('category', state.category);
      if (state.keyword) params.set('keyword', state.keyword);
      const history = new URLSearchParams();
      if (state.category) history.set('category', state.category);
      if (state.keyword) history.set('keyword', state.keyword);
      if (state.page > 1) history.set('page', state.page);
      history.set('city', city.code);
      window.history.replaceState(null, '', location.pathname + (history.toString() ? '?' + history : ''));
      try {
        params.set('city', city.code);
        const data = await YJ.api.get('/portal/articles?' + params);
        if (count) count.textContent = data.total;
        const items = data.list || [];
        if (withFeature && items.length) {
          feature.innerHTML = articleRow(items[0], true);
          list.innerHTML = items.slice(1).map(item => articleRow(item)).join('');
        } else {
          feature.innerHTML = '';
          list.innerHTML = items.map(item => articleRow(item)).join('');
        }
        if (!items.length) list.innerHTML = YJ.ui.emptyState('没有匹配的文章', '换个分类或关键词。');
        pager.innerHTML = pagination(data.total, state.page, state.size);
        YJ.ui.initReveal && YJ.ui.initReveal();
      } catch (error) {
        list.innerHTML = YJ.ui.emptyState('资讯加载失败', error.message);
      }
    }

    document.querySelectorAll('[data-article-category]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.category = btn.dataset.articleCategory || '';
        load(1, true);
      });
    });
    $('#articleSearch') && $('#articleSearch').addEventListener('click', () => {
      state.keyword = $('#articleKeyword').value.trim();
      load(1, true);
    });
    $('#articleKeyword') && $('#articleKeyword').addEventListener('keydown', event => {
      if (event.key === 'Enter') {
        event.preventDefault();
        state.keyword = event.target.value.trim();
        load(1, true);
      }
    });
    bindPager(pager, page => load(page, true));
    load(state.page, true);
  }

  // 初始化资讯详情
  function initArticleDetail() {
    const id = new URLSearchParams(location.search).get('id') || '1';
    const main = $('#articleDetail');
    YJ.api.get('/portal/articles/' + encodeURIComponent(id)).then(data => {
      const article = data.article;
      const paragraphs = String(article.content || '').split(/\r?\n+/);
      main.innerHTML = '<article class="yj-card" style="padding:clamp(26px,4vw,52px)">' +
        badge(article.category) + badge(dateText(article.publishTime), 'sand') +
        '<h1 style="font-size:clamp(30px,3.6vw,44px);line-height:1.3;margin:16px 0 10px">' +
        esc(article.title) + '</h1>' +
        '<p style="color:var(--moss)">' + esc(article.author) + ' · ' + (article.views || 0) + ' 次阅读</p>' +
        '<div style="aspect-ratio:16/7;overflow:hidden;border-radius:var(--radius);margin:22px 0;background:var(--sand)">' +
        '<img src="' + esc(article.coverImg || fallbackCover(article.id)) + '" alt="' + esc(article.title) +
        '" style="width:100%;height:100%;object-fit:cover"></div>' +
        '<p style="font-size:17px;color:var(--ink-soft);font-weight:500">' + esc(article.summary) + '</p>' +
        '<div class="gao_article-content" style="max-width:760px">' +
        paragraphs.map(text => '<p style="margin-top:16px;line-height:1.95">' + esc(text) + '</p>').join('') +
        '</div><div style="margin-top:24px">' +
        tagsOf(article.tags, 6).map(tag => badge(tag)).join(' ') + '</div></article>';
      const related = data.related || [];
      $('#relatedArticles').innerHTML = related.length ? related.map(item => articleRow(item)).join('') :
        '<p style="color:var(--moss)">暂无相关文章。</p>';
      YJ.ui.initReveal && YJ.ui.initReveal();
    }).catch(error => {
      main.innerHTML = YJ.ui.emptyState('文章不存在', error.message);
    });
  }

  // ==================== 行情 ====================
  function initMarket() {
    const root = $('#marketRoot');
    YJ.api.get('/portal/market?city=' + encodeURIComponent(city.code)).then(data => {
      const city = data.city || {};
      const months = data.months || [];
      const districtsData = data.districts || [];
      root.innerHTML = '<div class="gao_market-metrics">' +
        metric('城市均价', money(city.avgPrice) + ' 元/㎡', '二手样本 · ' + (city.month || '')) +
        metric('套均租金', money(city.rentAvg) + ' 元/月', '住宅整租样本') +
        metric('在租房源', String(city.onlineHouses || 0) + ' 套', '平台实时在租') +
        metric('小区样本', String(city.communities || 0) + ' 个', '覆盖 8 个区域') +
        '</div><div class="gao_market-grid">' +
        '<div class="gao_chart-card"><h3>全市租金与挂牌量</h3>' +
        '<p>柱为挂牌量，线为套均租金（元/月）</p><canvas id="marketTrend"></canvas></div>' +
        '<div class="gao_rank"><h3>区域均价排行</h3>' + rankRows(districtsData) + '</div></div>' +
        '<div style="margin-top:26px"><div class="gao_section__head" style="margin-bottom:12px">' +
        '<div><span class="yj-eyebrow">District Detail</span><h2 style="font-size:26px;margin-top:8px">区域明细</h2></div>' +
        '<span class="gao_cat-toolbar__note">数据来自 market_stat，随数据库重建自动生成</span></div>' +
        '<div style="overflow-x:auto"><table class="gao_rank-table"><thead><tr><th>区域</th><th>二手均价</th>' +
        '<th>套均租金</th><th>挂牌量</th><th>12 个月变化</th><th>在租小区</th></tr></thead><tbody>' +
        districtsData.map(item => '<tr><td><b>' + esc(item.name) + '</b></td><td>' + money(item.avgPrice) + ' 元/㎡</td>' +
        '<td>' + money(item.rentAvg) + ' 元/月</td><td>' + (item.listing || 0) + '</td>' +
        '<td style="color:' + (Number(item.rentChange) >= 0 ? 'var(--success)' : 'var(--danger)') + '">' +
        (Number(item.rentChange) >= 0 ? '+' : '') + Number(item.rentChange) + '%</td>' +
        '<td><a href="communities.html?district=' + encodeURIComponent(item.name) + '">查看小区 →</a></td></tr>').join('') +
        '</tbody></table></div></div>' +
        '<div style="margin-top:30px"><div class="gao_section__head" style="margin-bottom:12px">' +
        '<div><span class="yj-eyebrow">Communities</span><h2 style="font-size:26px;margin-top:8px">热门小区</h2></div>' +
        '<a class="gao_section__link" href="communities.html">全部小区 <span>→</span></a></div>' +
        '<div class="gao_community-grid">' + (data.communities || []).map(communityCard).join('') + '</div></div>';
      drawMarketTrend($('#marketTrend'), months);
      YJ.ui.initReveal && YJ.ui.initReveal();
    }).catch(error => {
      root.innerHTML = YJ.ui.emptyState('行情加载失败', error.message);
    });
  }

  // 指标（label, value, note）
  function metric(label, value, note) {
    return '<div class="gao_metric"><small>' + esc(label) + '</small><b>' + esc(value) + '</b><span>' +
      esc(note || '') + '</span></div>';
  }

  // 排行行数据（districtsData）
  function rankRows(districtsData) {
    const max = Math.max(...districtsData.map(item => Number(item.avgPrice || 0)), 1);
    return districtsData.map((item, index) => '<div class="gao_rank__row"><b>' + (index + 1) + '</b>' +
      '<div><div style="display:flex;justify-content:space-between;gap:8px">' +
      '<span>' + esc(item.name) + '</span><span style="color:var(--coral)">' + money(item.avgPrice) + ' 元/㎡</span></div>' +
      '<div class="gao_rank__bar" style="width:' + Math.max(8, Math.round(item.avgPrice / max * 100)) + '%"></div>' +
      '<small>套均 ' + money(item.rentAvg) + ' 元/月 · 挂牌 ' + (item.listing || 0) + '</small></div></div>').join('');
  }

  // 绘制行情走势（canvas, points）
  function drawMarketTrend(canvas, points) {
    if (!canvas || !points.length) return;
    const rect = canvas.getBoundingClientRect();
    const ratio = window.devicePixelRatio || 1;
    canvas.width = Math.round(rect.width * ratio);
    canvas.height = Math.round(rect.height * ratio);
    const ctx = canvas.getContext('2d');
    ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
    const w = rect.width;
    const h = rect.height;
    const pad = { left: 44, right: 14, top: 18, bottom: 28 };
    const plotW = w - pad.left - pad.right;
    const plotH = h - pad.top - pad.bottom;
    const rents = points.map(point => Number(point.rent || 0));
    const listings = points.map(point => Number(point.listing || 0));
    const rentMax = Math.max(...rents) + 300;
    const rentMin = Math.max(0, Math.min(...rents) - 300);
    const listMax = Math.max(...listings, 1);
    ctx.clearRect(0, 0, w, h);
    ctx.strokeStyle = '#DED5C4';
    ctx.beginPath();
    ctx.moveTo(pad.left, pad.top);
    ctx.lineTo(pad.left, pad.top + plotH);
    ctx.stroke();
    const barW = Math.min(26, plotW / points.length * 0.5);
    points.forEach((point, index) => {
      const x = pad.left + plotW * (index + 0.5) / points.length;
      const barH = plotH * Number(point.listing || 0) / listMax;
      ctx.fillStyle = 'rgba(124,143,134,.18)';
      ctx.fillRect(x - barW / 2, pad.top + plotH - barH, barW, barH);
    });
    const x = index => pad.left + plotW * (index + 0.5) / points.length;
    const y = value => pad.top + plotH - plotH * (value - rentMin) / Math.max(1, rentMax - rentMin);
    ctx.beginPath();
    rents.forEach((value, index) => {
      if (index === 0) ctx.moveTo(x(index), y(value));
      else ctx.lineTo(x(index), y(value));
    });
    ctx.strokeStyle = '#C75B39';
    ctx.lineWidth = 2;
    ctx.stroke();
    ctx.fillStyle = '#C75B39';
    rents.forEach((value, index) => {
      ctx.beginPath();
      ctx.arc(x(index), y(value), 2.6, 0, Math.PI * 2);
      ctx.fill();
    });
    ctx.fillStyle = '#7C8F86';
    ctx.font = '9px "Segoe UI", sans-serif';
    points.forEach((point, index) => {
      if (index % 2 !== 0 && points.length > 8) return;
      ctx.fillText(String(point.month || '').slice(2), x(index) - 12, h - 8);
    });
  }

  // ==================== 房源对比 ====================
  function compareIds() {
    try {
      return JSON.parse(localStorage.getItem('yj_compare_v1') || '[]').map(String);
    } catch (e) {
      return [];
    }
  }

  // 初始化对比
  function initCompare() {
    const root = $('#compareRoot');
    const idsParam = new URLSearchParams(location.search).get('ids');
    let ids = idsParam ? idsParam.split(',').map(item => item.trim()).filter(Boolean) : compareIds();
    ids = ids.slice(0, 4);
    if (!ids.length) {
      root.innerHTML = '<div class="gao_compare-empty"><h3>还没有选择房源</h3>' +
        '<p style="color:var(--moss);margin:8px 0 16px">在房源卡片或详情页点击“对比”，最多选择 4 套。</p>' +
        '<a class="yj-btn yj-btn--coral" href="houses.html">去找房</a></div>';
      return;
    }
    YJ.api.get('/portal/compare?ids=' + ids.join(',')).then(list => {
      const rows = [
        ['租金', item => '<b>' + money(item.monthlyRent) + ' 元/月</b>', 'monthlyRent'],
        ['区域', item => esc(item.district || '') + ' · ' + esc(item.communityName || item.street || ''), 'district'],
        ['户型', item => esc(item.layout || ''), 'layout'],
        ['面积', item => esc(String(item.area || '')) + ' ㎡', 'area'],
        ['朝向', item => esc(item.orientation || ''), 'orientation'],
        ['楼层', item => esc((item.floor || '') + '/' + (item.totalFloor || '')), 'floor'],
        ['装修', item => esc(item.decoration || ''), 'decoration'],
        ['电梯', item => item.elevator === 1 ? '有电梯' : '无电梯', 'elevator'],
        ['地铁', item => esc(item.metroLine || '') + ' ' + esc(item.metroStation || '') + ' ' + (item.metroDistance || 0) + ' 米', 'metroStation'],
        ['押付', item => esc(item.depositRule || ''), 'depositRule'],
        ['服务费', item => item.serviceFee ? money(item.serviceFee) + ' 元' : '无', 'serviceFee'],
        ['标签', item => tagsOf(item.tags, 5).map(tag => badge(tag)).join(' '), 'tags'],
        ['经纪人', item => esc(item.agentName || '—'), 'agentName'],
        ['链接', item => '<a class="yj-btn yj-btn--ghost yj-btn--sm" href="house.html?id=' + item.id + '">查看详情</a>', null]
      ];
      let html = '<div class="gao_compare-toolbar"><span style="color:var(--moss);font-size:12px">已选 ' +
        list.length + ' 套，最多 4 套</span><div style="display:flex;gap:8px"><button class="yj-btn yj-btn--ghost yj-btn--sm" type="button" id="compareClear">清空</button>' +
        '<a class="yj-btn yj-btn--sm" href="houses.html">继续找房</a></div></div>' +
        '<div class="gao_compare-table"><table><thead><tr><th style="width:120px">对比项</th>' +
        list.map(item => '<th><a href="house.html?id=' + item.id + '" style="color:var(--paper)">' +
          esc(item.title) + '</a></th>').join('') + '</tr></thead><tbody>';
      rows.forEach(row => {
        const values = list.map(item => row[1](item));
        const differs = values.some(value => value !== values[0]);
        html += '<tr><td><span style="color:var(--moss)">' + row[0] + '</span></td>' +
          values.map(value => '<td class="' + (differs ? 'is-diff' : '') + '">' + value + '</td>').join('') + '</tr>';
      });
      html += '</tbody></table></div>';
      root.innerHTML = html;
      $('#compareClear') && $('#compareClear').addEventListener('click', () => {
        localStorage.removeItem('yj_compare_v1');
        location.href = 'compare.html';
      });
    }).catch(error => {
      root.innerHTML = YJ.ui.emptyState('对比加载失败', error.message);
    });
  }

  const initializers = {
    communities: initCommunities,
    community: initCommunityDetail,
    agents: initAgents,
    agent: initAgentDetail,
    articles: initArticles,
    article: initArticleDetail,
    market: initMarket,
    compare: initCompare
  };
  if (initializers[page]) {
    initializers[page]();
  }
})();



