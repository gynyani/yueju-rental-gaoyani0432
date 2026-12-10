/*
 * 【文件说明】cities.js
 * 职责：城市列表页：渲染城市卡片与筛选，取 /portal/cities
 * 依赖：config/api/ui/city（必须在本文件之前加载）
 * 被引用：cities.html / city.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * cities.js：城市总览与城市详情
 */
(function () {
  const $ = selector => document.querySelector(selector);
  const esc = YJ.ui.escapeHtml;
  const money = value => Number(value || 0).toLocaleString('zh-CN');
  const query = new URLSearchParams(location.search);

  // 城市封面（city, fallback）
  function cityCover(city, fallback) {
    return (city && (city.cover || city.coverImg || ('assets/images/cities-final/' + city.code + '.jpg'))) ||
      fallback || 'assets/images/hero-dalian.jpg';
  }

  // 城市卡片（city）
  function cityCard(city) {
    const districts = (city.districts || city.districtList || []).slice(0, 4).join(' · ');
    return '<a class="yj-city-card" href="city.html?code=' + encodeURIComponent(city.code) + '">' +
      '<div class="yj-city-card__media"><img src="' + esc(cityCover(city)) + '" alt="' + esc(city.name) + ' 城市图片" loading="lazy" ' +
      'onerror="this.onerror=null;this.src=\'assets/images/hero-dalian.jpg\'"></div>' +
      '<div class="yj-city-card__body"><h3>' + esc(city.name) + '</h3>' +
      '<p>' + esc(city.province || '') + ' · ' + esc(city.tier || '') + ' · ' + esc(city.region || '') + '</p>' +
      '<div class="yj-city-card__stats">' +
      '<div><small>套均月租</small><b>' + money(city.rentAvg || 0) + '<em>元/月</em></b></div>' +
      '<div><small>在租</small><b>' + money(city.houseCount || 0) + '<em>套</em></b></div>' +
      '<p class="yj-city-card__districts">' + esc(districts || '区县待补充') + '</p>' +
      '</div></div></a>';
  }

  // 初始化城市列表
  function initCityList() {
    const grid = $('#cityGrid');
    const count = $('#cityCount');
    let all = [];
    let keyword = '';
    let region = '';

    // 渲染
    function render() {
      const list = all.filter(city => {
        const matchRegion = !region || city.region === region;
        const q = keyword.toLowerCase();
        const matchKeyword = !q || (city.name + city.pinyin + city.province + city.code).toLowerCase().indexOf(q) >= 0;
        return matchRegion && matchKeyword;
      });
      grid.innerHTML = list.length ? list.map(cityCard).join('') :
        YJ.ui.emptyState('没有匹配的城市', '换个关键词或大区。');
      if (count) count.textContent = '当前显示 ' + list.length + ' 座城市，共 ' + all.length + ' 座；点击城市进入区县与房源。';
    }

    YJ.city.list().then(cities => {
      all = cities || [];
      render();
    }).catch(error => {
      grid.innerHTML = YJ.ui.emptyState('城市列表加载失败', error.message);
    });

    const form = $('#citySearchForm');
    if (form) {
      form.addEventListener('submit', event => {
        event.preventDefault();
        keyword = $('#citySearch').value.trim();
        render();
      });
    }
    const input = $('#citySearch');
    if (input) {
      let timer = 0;
      input.addEventListener('input', () => {
        clearTimeout(timer);
        timer = setTimeout(() => {
          keyword = input.value.trim();
          render();
        }, 120);
      });
    }
    const chips = $('#regionChips');
    if (chips) {
      chips.addEventListener('click', event => {
        const button = event.target.closest('[data-region]');
        if (!button) return;
        region = button.dataset.region || '';
        chips.querySelectorAll('button').forEach(item => item.classList.toggle('is-active', item === button));
        render();
      });
    }
  }

  // 区县行数据（districts）
  function districtRows(districts) {
    const max = Math.max(...(districts || []).map(item => Number(item.rentAvg || 0)), 1);
    return (districts || []).map(item =>
      '<div class="yj-district-row"><span>' + esc(item.name) + '</span>' +
      '<div class="yj-district-row__bar"><i style="width:' + Math.round(Number(item.rentAvg || 0) / max * 100) + '%"></i></div>' +
      '<b>' + money(item.rentAvg || 0) + ' 元/月</b></div>').join('');
  }

  // 小区行（item）
  function communityRow(item) {
    return '<a class="yj-story-row" href="community.html?id=' + item.id + '">' +
      '<span class="yj-story-row__date">' + esc(item.district || '') + '</span>' +
      '<div><h3>' + esc(item.name) + '</h3><p>' + esc(item.area || '') + ' · ' +
      (item.buildYear || '—') + ' 年建成 · 在租 ' + (item.houseCount || 0) + ' 套</p></div>' +
      '<span class="yj-section__more">' + money(item.rentAvg || 0) + ' 元/月 →</span></a>';
  }

  // 经纪人行（item）
  function agentRow(item) {
    return '<a class="yj-story-row" href="agent.html?id=' + item.id + '">' +
      '<span class="yj-story-row__date">' + esc(item.district || '') + '</span>' +
      '<div><h3>' + esc(item.name) + '</h3><p>' + esc(item.title || '租赁顾问') + ' · ' +
      esc(item.agency || '') + ' · 从业 ' + (item.years || 0) + ' 年</p></div>' +
      '<span class="yj-section__more">' + (item.houseCount || 0) + ' 套在租 →</span></a>';
  }

  // 初始化城市详情
  function initCityDetail() {
    const root = $('#cityDetail');
    if (!root) return;
    const code = query.get('code') || YJ.city.get().code;
    YJ.api.get('/portal/cities/' + encodeURIComponent(code)).then(data => {
      const city = data.city || {};
      const districts = data.districts || [];
      const houses = data.houses || [];
      const communities = data.communities || [];
      const agents = data.agents || [];
      const articles = data.articles || [];
      const market = data.market || {};
      document.title = city.name + '租房 | 悦居';
      root.innerHTML =
        '<div class="yj-city-detail__hero"><div class="yj-city-detail__copy">' +
        '<span class="yj-kicker">' + esc(city.region || '') + ' · ' + esc(city.tier || '') + '</span>' +
        '<h1>' + esc(city.name) + '</h1>' +
        '<p>' + esc(city.intro || (city.name + '在租房源、小区与区县行情。')) + '</p>' +
        '<div style="display:flex;gap:10px;flex-wrap:wrap;margin-top:18px">' +
        '<a class="yj-btn yj-btn--coral" href="houses.html?city=' + encodeURIComponent(city.code) + '">在该城找房</a>' +
        '<button class="yj-btn yj-btn--ghost" type="button" data-use-city="' + esc(city.code) + '">设为当前城市</button>' +
        '<a class="yj-btn yj-btn--ghost" href="cities.html">换一座城市</a></div></div>' +
        '<div class="yj-city-detail__media"><img src="' + esc(cityCover(city)) + '" alt="' + esc(city.name) + '" ' +
        'onerror="this.onerror=null;this.src=\'assets/images/hero-dalian.jpg\'"></div></div>' +
        '<div class="yj-city-detail__stats">' +
        '<div><b>' + money(city.rentAvg || market.rentAvg || 0) + '</b><small>套均月租 / 元</small></div>' +
        '<div><b>' + money(city.houseCount || 0) + '</b><small>在租房源 / 套</small></div>' +
        '<div><b>' + money(city.communityCount || 0) + '</b><small>小区样本 / 个</small></div>' +
        '<div><b>' + money(city.agentCount || 0) + '</b><small>认证经纪人 / 位</small></div></div>' +
        '<div class="yj-city-ranking"><div class="yj-section__head"><div><h2>区县租金</h2>' +
        '<p>按在租房源套均月租排序，条形长度表示相对水平</p></div>' +
        '<a class="yj-section__more" href="houses.html?city=' + encodeURIComponent(city.code) + '">按区县筛选 →</a></div>' +
        districtRows(districts) + '</div>' +
        '<section class="yj-section" style="padding-left:0;padding-right:0"><div class="yj-section__head">' +
        '<div><h2>在租与小区</h2><p>本城 ' + money(city.houseCount || houses.length) + ' 套房源中的一部分</p></div>' +
        '<a class="yj-section__more" href="houses.html?city=' + encodeURIComponent(city.code) + '">查看全部 →</a></div>' +
        '<div class="yj-home-grid">' + (houses.length ? YJ.ui.houseCards(houses.slice(0, 4)) :
          YJ.ui.emptyState('本城暂无房源', '换一座城市看看。')) + '</div></section>' +
        '<section class="yj-section yj-section--tight" style="padding-left:0;padding-right:0">' +
        '<div class="yj-section__head"><div><h2>小区与经纪人</h2><p>先看小区底子，再决定约谁看房</p></div></div>' +
        '<div class="yj-story-list">' + (communities.map(communityRow).join('') || '<p style="color:var(--moss)">暂无小区样本。</p>') +
        (agents.map(agentRow).join('') || '') + '</div></section>' +
        '<section class="yj-section yj-section--tight" style="padding-left:0;padding-right:0;padding-bottom:40px">' +
        '<div class="yj-section__head"><div><h2>本城资讯</h2><p>城市观察与合同常识</p></div>' +
        '<a class="yj-section__more" href="articles.html?city=' + encodeURIComponent(city.code) + '">更多 →</a></div>' +
        '<div class="yj-story-list">' + (articles.map(item =>
          '<a class="yj-story-row" href="article.html?id=' + item.id + '"><span class="yj-story-row__date">' +
          esc(String(item.publishTime || '').slice(0, 10).replace(/-/g, '.')) + '</span><div><h3>' +
          esc(item.title) + '</h3><p>' + esc(item.summary || '') + '</p></div><span class="yj-section__more">阅读 →</span></a>').join('') ||
          '<p style="color:var(--moss)">暂无资讯。</p>') + '</div></section>';

      const use = root.querySelector('[data-use-city]');
      if (use) {
        use.addEventListener('click', () => {
          YJ.city.set(use.dataset.useCity, { navigate: false });
          location.href = 'houses.html?city=' + encodeURIComponent(use.dataset.useCity);
        });
      }
      if (YJ.ui.syncFavorites) YJ.ui.syncFavorites();
      if (YJ.ui.initReveal) YJ.ui.initReveal();
    }).catch(error => {
      root.innerHTML = YJ.ui.emptyState('城市不存在', error.message,
        '<a class="yj-btn" href="cities.html">返回城市列表</a>');
    });
  }

  if ($('#cityGrid')) initCityList();
  if ($('#cityDetail')) initCityDetail();
})();

