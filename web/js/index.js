/*
 * 【文件说明】index.js
 * 职责：首页逻辑：取 /portal/home 与 /portal/meta，渲染推荐房源、侧栏统计、城市宫格、轮播
 * 依赖：config/api/ui/city（必须在本文件之前加载）
 * 被引用：index.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * index.js：首页按城市加载在租房源、区县行情、热门城市与租房指南
 */
(function () {
  const $ = selector => document.querySelector(selector);
  const esc = YJ.ui.escapeHtml;
  const money = value => Number(value || 0).toLocaleString('zh-CN');
  const current = YJ.city ? YJ.city.get() : { code: 'dalian', name: '大连' };

  // 设置统计（key, value）
  function setStat(key, value) {
    document.querySelectorAll('[data-stat="' + key + '"]').forEach(el => {
      el.textContent = typeof value === 'number' ? money(value) : value;
    });
  }

  // 城市封面（city）
  function cityCover(city) {
    return city.cover || city.coverImg || ('assets/images/cities-final/' + city.code + '.jpg');
  }

  // 渲染推荐位（houses）
  function renderFeatured(houses) {
    const grid = $('#featuredGrid');
    if (!grid) return;
    if (!houses || !houses.length) {
      grid.innerHTML = YJ.ui.emptyState('本城暂无在租房源', '换一个城市，或把筛选条件放宽。',
        '<a class="yj-btn yj-btn--coral" href="cities.html">切换城市</a>');
      return;
    }
    grid.innerHTML = YJ.ui.houseCards(houses.slice(0, 6));
    if (YJ.ui.syncFavorites) YJ.ui.syncFavorites();
    if (YJ.ui.initReveal) YJ.ui.initReveal();
  }

  // 渲染区县列表（districts）
  function renderDistricts(districts) {
    const box = $('#homeDistricts');
    if (!box) return;
    const list = (districts || []).slice().sort((a, b) => Number(b.count || 0) - Number(a.count || 0)).slice(0, 4);
    if (!list.length) {
      box.innerHTML = '<li><span>暂无区县数据</span><b>—</b></li>';
      return;
    }
    box.innerHTML = list.map(item =>
      '<li><span>' + esc(item.name || '') + ' · ' + money(item.count || 0) + ' 套</span>' +
      '<b>' + money(item.avgRent || 0) + '</b></li>').join('');
  }

  // 渲染热门城市列表（cities）
  function renderHotCities(cities) {
    const box = $('#hotCities');
    if (!box) return;
    const list = (cities || []).slice().sort((a, b) => Number(b.houseCount || 0) - Number(a.houseCount || 0)).slice(0, 6);
    box.innerHTML = list.map((city, index) =>
      '<li><a href="city.html?code=' + encodeURIComponent(city.code) + '">' +
      '<span class="n' + (index < 3 ? ' is-top' : '') + '">' + (index + 1) + '</span>' +
      '<span>' + esc(city.name) + '</span><strong>' + money(city.rentAvg || 0) + '</strong></a></li>').join('');
  }

  // 渲染首页城市列表（cities）
  function renderHomeCities(cities) {
    const box = $('#homeCities');
    if (!box) return;
    const list = (cities || []).slice(0, 12);
    box.innerHTML = list.map(city =>
      '<a class="pt-city-tile" href="city.html?code=' + encodeURIComponent(city.code) + '">' +
      '<img src="' + esc(cityCover(city)) + '" alt="' + esc(city.name) + '" loading="lazy" ' +
      'onerror="this.onerror=null;this.src=\'assets/images/hero-dalian.jpg\'">' +
      '<span class="pt-city-tile__rent">' + money(city.rentAvg || 0) + '</span>' +
      '<span class="pt-city-tile__text"><b>' + esc(city.name) + '</b><span>' +
      money(city.houseCount || 0) + ' 套在租</span></span></a>').join('');
  }

  // 渲染行情（cities）
  function renderMarket(cities) {
    const body = $('#marketRows');
    if (!body) return;
    const list = (cities || []).slice().sort((a, b) => Number(b.houseCount || 0) - Number(a.houseCount || 0)).slice(0, 5);
    body.innerHTML = list.map(city =>
      '<tr><td><a href="city.html?code=' + encodeURIComponent(city.code) + '">' + esc(city.name) + '</a></td>' +
      '<td><b>' + money(city.houseCount || 0) + '</b> 套</td>' +
      '<td><b>' + money(city.rentAvg || 0) + '</b> 元</td></tr>').join('');
  }

  // 渲染资讯列表（articles）
  function renderArticles(articles) {
    const box = $('#homeArticles');
    if (!box) return;
    if (!articles || !articles.length) {
      box.innerHTML = '<p style="color:#8a94a3;font-size:12px">本城暂无资讯，切换城市看看。</p>';
      return;
    }
    box.innerHTML = articles.slice(0, 3).map(item =>
      '<a href="article.html?id=' + item.id + '"><strong>' + esc(item.title) + '</strong>' +
      '<span>' + esc(item.summary || '') + '</span></a>').join('');
  }

  let bannerTimer = null;

  // 渲染轮播列表（banners）
  function renderBanners(banners) {
    const box = $('#homeBanner');
    const track = $('#bannerTrack');
    const dots = $('#bannerDots');
    if (!box || !track || !dots) return;
    const list = (banners || []).filter(function (b) { return b && b.title; });
    if (!list.length) { box.hidden = true; return; }

    track.innerHTML = list.map(function (b, i) {
      const img = b.imageUrl || 'assets/images/hero-dalian.jpg';
      const link = b.linkUrl || 'houses.html';
      return '<a class="pt-banner__slide' + (i === 0 ? ' is-active' : '') + '" href="' + esc(link) + '" '
        + 'style="background-image:url(\'' + esc(img) + '\')" data-banner="' + i + '">'
        + '<span class="pt-banner__mask"></span>'
        + '<span class="pt-banner__text"><strong>' + esc(b.title) + '</strong>'
        + (b.subtitle ? '<span>' + esc(b.subtitle) + '</span>' : '') + '</span></a>';
    }).join('');
    dots.innerHTML = list.map(function (_, i) {
      return '<button type="button" class="pt-banner__dot' + (i === 0 ? ' is-active' : '') + '" data-dot="' + i + '" aria-label="第 ' + (i + 1) + ' 张"></button>';
    }).join('');
    box.hidden = false;

    let current = 0;
    // 跳转（next）
    function go(next) {
      current = (next + list.length) % list.length;
      track.querySelectorAll('.pt-banner__slide').forEach(function (el, idx) {
        el.classList.toggle('is-active', idx === current);
      });
      dots.querySelectorAll('.pt-banner__dot').forEach(function (el, idx) {
        el.classList.toggle('is-active', idx === current);
      });
    }
    dots.addEventListener('click', function (e) {
      const dot = e.target.closest('[data-dot]');
      if (!dot) return;
      go(Number(dot.dataset.dot));
      restart();
    });
    box.addEventListener('mouseenter', function () { if (bannerTimer) clearInterval(bannerTimer); });
    box.addEventListener('mouseleave', restart);
    // 重启
    function restart() {
      if (bannerTimer) clearInterval(bannerTimer);
      bannerTimer = setInterval(function () { go(current + 1); }, 5000);
    }
    restart();
  }

  // 填充城市选择（cities）
  function fillCitySelect(cities) {
    const select = $('#heroCity');
    if (!select) return;
    const selected = YJ.city ? YJ.city.get().code : current.code;
    select.innerHTML = (cities || []).map(city =>
      '<option value="' + city.code + '"' + (city.code === selected ? ' selected' : '') + '>' +
      esc(city.name) + '</option>').join('');
  }

  // 填充区县列表（code）
  async function fillDistricts(code) {
    const select = $('#heroDistrict');
    if (!select) return;
    select.innerHTML = '<option value="">全部区县</option>';
    try {
      const meta = await YJ.api.get('/portal/meta?city=' + encodeURIComponent(code));
      (meta.districts || []).forEach(item => {
        const option = document.createElement('option');
        option.value = item.name;
        option.textContent = item.name + '（' + item.houseCount + ' 套）';
        select.appendChild(option);
      });
    } catch (e) { /* 保留“全部区县” */ }
  }

  // 应用统计格（data）
  function applyStats(data) {
    const stats = data.stats || {};
    setStat('onlineHouses', stats.onlineHouses || 0);
    setStat('districts', stats.districts || 0);
    setStat('communities', stats.communities || 0);
    setStat('cityCount', stats.cityCount || 0);
  }

  // 绑定搜索
  function bindSearch() {
    const form = $('#heroSearch');
    if (!form) return;
    form.addEventListener('submit', event => {
      event.preventDefault();
      const params = new URLSearchParams();
      params.set('city', $('#heroCity') ? $('#heroCity').value : current.code);
      const keyword = $('#heroKeyword') ? $('#heroKeyword').value.trim() : '';
      const district = $('#heroDistrict') ? $('#heroDistrict').value : '';
      const budget = $('#heroBudget') ? $('#heroBudget').value : '';
      if (keyword) params.set('keyword', keyword);
      if (district) params.set('district', district);
      if (budget) {
        const parts = budget.split('-');
        if (parts[0]) params.set('minRent', parts[0]);
        if (parts[1]) params.set('maxRent', parts[1]);
      }
      location.href = 'houses.html?' + params.toString();
    });

    const termMap = {
      '近地铁': ['tag', '近地铁'],
      '整租': ['typeId', '1'],
      '精装': ['decoration', '精装'],
      '可短租': ['tag', '可短租'],
      '海景': ['tag', '海景']
    };
    document.querySelectorAll('[data-term]').forEach(button => {
      button.addEventListener('click', () => {
        const term = button.dataset.term || '';
        const rule = termMap[term];
        const params = new URLSearchParams();
        params.set('city', $('#heroCity') ? $('#heroCity').value : current.code);
        if (rule) params.set(rule[0], rule[1]);
        else if (term) params.set('keyword', term);
        location.href = 'houses.html?' + params.toString();
      });
    });

    const citySelect = $('#heroCity');
    if (citySelect) {
      citySelect.addEventListener('change', () => {
        YJ.city.set(citySelect.value);
      });
    }
  }

  // 启动
  async function boot() {
    const city = YJ.city ? YJ.city.get() : current;
    bindSearch();
    fillDistricts(city.code);

    try {
      const citiesPayload = await YJ.city.list();
      fillCitySelect(citiesPayload);
      renderHotCities(citiesPayload);
      renderHomeCities(citiesPayload);
      renderMarket(citiesPayload);
    } catch (e) { /* 城市列表失败时继续加载首页 */ }

    try {
      const home = await YJ.api.get('/portal/home?city=' + encodeURIComponent(city.code));
      applyStats(home);
      renderDistricts(home.districts || []);
      renderFeatured(home.featured || []);
      renderArticles(home.articles || []);
      renderBanners(home.banners || []);
      if (home.city) {
        document.querySelectorAll('[data-city-label]').forEach(el => {
          el.textContent = home.city.name || city.name;
        });
      }
    } catch (e) {
      setStat('onlineHouses', '—');
      setStat('districts', '—');
      setStat('communities', '—');
      setStat('cityCount', '—');
      const grid = $('#featuredGrid');
      if (grid) grid.innerHTML = YJ.ui.emptyState('首页数据加载失败', e.message,
        '<button class="yj-btn" type="button" onclick="location.reload()">重新加载</button>');
    }
  }

  boot();
})();
