/*
 * 【文件说明】city.js
 * 职责：城市切换与持久化：URL 参数 → localStorage → 兜底数据三级取值，切换后广播事件
 * 依赖：city-data.js（必须在本文件之前加载）
 * 被引用：所有门户页面（head 中引入）
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * city.js：全国城市上下文、顶部切换器与城市选择弹层
 */
(function () {
  const STORAGE_KEY = 'yueju.city.v1';
  const fallback = Array.isArray(window.YJ_CITY_FALLBACK) ? window.YJ_CITY_FALLBACK : [];
  let listCache = [];
  let loading = null;

  // 归一化（item）
  function normalize(item) {
    if (!item) return null;
    return {
      code: item.code || '',
      name: item.name || '',
      pinyin: item.pinyin || item.code || '',
      province: item.province || '',
      region: item.region || '其他',
      tier: item.tier || '',
      hot: Number(item.hot || 0),
      cover: item.cover || item.coverImg || item.cover_img || '',
      houseCount: Number(item.houseCount || 0),
      communityCount: Number(item.communityCount || 0),
      agentCount: Number(item.agentCount || 0),
      rentAvg: Number(item.rentAvg || item.rentBase || 0),
      minRent: Number(item.minRent || 0),
      districts: Array.isArray(item.districts) ? item.districts :
        (Array.isArray(item.districtList) ? item.districtList :
          String(item.districts || item.districtList || '').split(',').map(name => name.trim()).filter(Boolean))
    };
  }

  // 读取
  function read() {
    try {
      return normalize(JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null'));
    } catch (e) {
      return null;
    }
  }

  // 兜底列表
  function fallbackList() {
    return fallback.map(normalize).filter(item => item && item.code);
  }

  // 查找内（list, code）
  function findIn(list, code) {
    return list.find(item => item.code === code) || fallbackList().find(item => item.code === code) || null;
  }

  // 封面的（city）
  function coverOf(city) {
    if (!city) return 'assets/images/hero-dalian.jpg';
    return city.cover || ('assets/images/cities-final/' + city.code + '.jpg');
    }

  // 获取
  function get() {
    const qs = new URLSearchParams(location.search);
    const fromUrl = qs.get('city') || qs.get('code');
    const stored = read();
    const base = (fromUrl && normalize({ code: fromUrl })) || stored || normalize({ code: 'dalian', name: '大连', province: '辽宁省', region: '东北', cover: 'assets/images/cities-final/dalian.jpg' });
    const merged = findIn(listCache, base.code) || fallbackList().find(item => item.code === base.code);
    if (merged) return merged;
    return {
      code: base.code || 'dalian',
      name: base.name || base.code,
      province: base.province || '',
      region: base.region || '',
      cover: coverOf(base)
    };
  }

  // 保存（city）
  function save(city) {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(city));
    } catch (e) { /* 本地存储不可用时仅影响下次默认城市 */ }
  }

  // 加载列表（force）
  async function loadList(force) {
    if (listCache.length && !force) return listCache;
    if (loading && !force) return loading;
    loading = (async function () {
      try {
        const base = (window.YJ && YJ.config && YJ.config.API_BASE) || '/api';
        const response = await fetch(base + '/portal/cities');
        const json = await response.json();
        const payload = json.data || json;
        const cities = payload.cities || [];
        if (cities.length) {
          listCache = cities.map(normalize);
          return listCache;
        }
      } catch (e) { /* 使用内置兜底数据 */ }
      listCache = fallbackList();
      return listCache;
    })();
    return loading;
  }

  // 应用城市转成DOM（city）
  function applyCityToDom(city) {
    if (!city) return;
    document.querySelectorAll('[data-city-label]').forEach(el => { el.textContent = city.name; });
    document.querySelectorAll('[data-city-name]').forEach(el => { el.textContent = city.name; });
    document.querySelectorAll('[data-city-context]').forEach(el => { el.textContent = city.name; });
    if (document.title.indexOf('大连') >= 0) {
      document.title = document.title.replace(/大连/g, city.name);
    }
  }

  // 设置（code, options）
  function set(code, options) {
    const opt = options || {};
    const city = findIn(listCache.length ? listCache : fallbackList(), code) || normalize({ code: code, name: code });
    if (!city) return get();
    save(city);
    applyCityToDom(city);
    document.dispatchEvent(new CustomEvent('yueju:city-change', { detail: city }));
    if (opt.navigate !== false) {
      const url = new URL(location.href);
      url.searchParams.set('city', city.code);
      location.href = url.toString();
    }
    return city;
  }

  // 确保弹层
  function ensureModal() {
    let modal = document.getElementById('yjCityModal');
    if (modal) return modal;
    modal = document.createElement('div');
    modal.id = 'yjCityModal';
    modal.className = 'yj-city-modal';
    modal.hidden = true;
    modal.innerHTML = '<div class="yj-city-modal__panel" role="dialog" aria-modal="true" aria-label="选择城市">' +
      '<div class="yj-city-modal__head"><div><span class="yj-city-modal__kicker">全国 36 城</span>' +
      '<h2>选择城市</h2></div>' +
      '<button type="button" class="yj-city-modal__close" data-city-close aria-label="关闭">×</button></div>' +
      '<label class="yj-city-modal__search"><span>搜索城市</span>' +
      '<input type="search" data-city-search placeholder="输入城市名或拼音，例如 成都 / chengdu"></label>' +
      '<div class="yj-city-modal__body" data-city-body></div></div>';
    document.body.appendChild(modal);
    modal.addEventListener('click', event => {
      if (event.target === modal || event.target.closest('[data-city-close]')) closeModal();
      const item = event.target.closest('[data-city-select]');
      if (item) {
        const code = item.getAttribute('data-city-select');
        set(code);
      }
    });
    modal.querySelector('[data-city-search]').addEventListener('input', event => {
      renderModal(event.target.value.trim());
    });
    return modal;
  }

  // 渲染弹层（keyword）
  function renderModal(keyword) {
    const modal = ensureModal();
    const body = modal.querySelector('[data-city-body]');
    const q = String(keyword || '').toLowerCase();
    const current = get();
    const cities = (listCache.length ? listCache : fallbackList()).filter(item => {
      if (!q) return true;
      return (item.name + item.code + item.province + item.pinyin).toLowerCase().indexOf(q) >= 0;
    });
    const hot = cities.filter(item => item.hot);
    const regions = [];
    cities.forEach(item => {
      let group = regions.find(g => g.name === item.region);
      if (!group) {
        group = { name: item.region || '其他', items: [] };
        regions.push(group);
      }
      group.items.push(item);
    });
    const cityButton = item => '<button type="button" class="yj-city-option' +
      (item.code === current.code ? ' is-current' : '') + '" data-city-select="' + item.code + '">' +
      '<span>' + item.name + '</span><small>' + (item.province || item.region || '') + '</small></button>';
    body.innerHTML =
      '<div class="yj-city-modal__section"><h3>热门城市</h3><div class="yj-city-options">' +
      (hot.length ? hot.map(cityButton).join('') : cities.slice(0, 8).map(cityButton).join('')) + '</div></div>' +
      regions.map(group => '<div class="yj-city-modal__section"><h3>' + group.name +
        '<i>' + group.items.length + '</i></h3><div class="yj-city-options">' +
        group.items.map(cityButton).join('') + '</div></div>').join('');
    if (!cities.length) body.innerHTML = '<p class="yj-city-modal__empty">没有找到这个城市，换个关键词试试。</p>';
  }

  // 打开弹层
  function openModal() {
    const modal = ensureModal();
    modal.hidden = false;
    document.body.classList.add('yj-city-open');
    renderModal('');
    const input = modal.querySelector('[data-city-search]');
    setTimeout(() => input.focus(), 30);
  }

  // 关闭弹层
  function closeModal() {
    const modal = document.getElementById('yjCityModal');
    if (modal) modal.hidden = true;
    document.body.classList.remove('yj-city-open');
  }

  // 注入触发
  function injectTrigger() {
    if (document.querySelector('[data-city-trigger]')) return;
    const actions = document.querySelector('.gao_nav__actions');
    if (!actions) return;
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'gao_city-trigger';
    button.setAttribute('data-city-trigger', '');
    button.setAttribute('aria-haspopup', 'dialog');
    button.innerHTML = '<span class="gao_city-trigger__pin">' +
      '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M12 21s7-6.1 7-12A7 7 0 1 0 5 9c0 5.9 7 12 7 12Z" stroke="currentColor" stroke-width="1.6"/><circle cx="12" cy="9" r="2.4" fill="currentColor"/></svg>' +
      '</span><span data-city-label>大连</span><span class="gao_city-trigger__caret">▾</span>';
    actions.parentNode.insertBefore(button, actions);
    button.addEventListener('click', openModal);
  }

  // 启动
  function boot() {
    injectTrigger();
    applyCityToDom(get());
    loadList().then(() => {
      applyCityToDom(get());
    });
  }

  window.YJ = window.YJ || {};
  YJ.city = {
    get: get,
    set: set,
    list: loadList,
    cover: coverOf,
    open: openModal,
    close: closeModal,
    storageKey: STORAGE_KEY
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();

