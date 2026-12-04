/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * ui.js：图标、导航、卡片、分页、弹层、提示与通用交互
 */
(function () {
  const ICONS = {
    logo: '<svg viewBox="0 0 40 40" fill="none" aria-hidden="true"><path d="M6 19.5 20 7l14 12.5" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/><path d="M10 18v15h20V18" stroke="currentColor" stroke-width="2.2" stroke-linejoin="round"/><path d="M16 33V23h8v10" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/><path d="M5 30c4-2.6 7 2.2 11 0s7 2.4 11 0 7 2.2 8 1" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" opacity=".55"/></svg>',
    search: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><circle cx="11" cy="11" r="7" stroke="currentColor" stroke-width="1.8"/><path d="m16.2 16.2 4.2 4.2" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    heart: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M12 20s-7.4-4.5-7.4-10A4.2 4.2 0 0 1 12 7.4 4.2 4.2 0 0 1 19.4 10c0 5.5-7.4 10-7.4 10Z" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/></svg>',
    heartFill: '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 20s-7.4-4.5-7.4-10A4.2 4.2 0 0 1 12 7.4 4.2 4.2 0 0 1 19.4 10c0 5.5-7.4 10-7.4 10Z"/></svg>',
    spark: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M12 2.6 13.7 9l6.4 1.7-6.4 1.7L12 18.8l-1.7-6.4L3.9 10.7 10.3 9 12 2.6Z" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round"/><path d="M19.2 15.4 20 18l2.6.8-2.6.8-.8 2.6-.8-2.6-2.6-.8 2.6-.8.8-2.6Z" fill="currentColor"/></svg>',
    arrow: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M5 12h14m-5-5 5 5-5 5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    arrowUpRight: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M7 17 17 7M9 7h8v8" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    star: '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="m12 2.8 2.8 6 6.4.8-4.7 4.4 1.2 6.4L12 17.2l-5.7 3.2 1.2-6.4L2.8 9.6l6.4-.8 2.8-6Z"/></svg>',
    bed: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M3 18v-7h18v7M3 18v2m18-2v2M5 11V7h6v4m2 0V7h6v4" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/><path d="M3 15h18" stroke="currentColor" stroke-width="1.6"/></svg>',
    area: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/><path d="M8 12h8" stroke="currentColor" stroke-width="1.4"/></svg>',
    bath: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M4 12h16v3a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4v-3Z" stroke="currentColor" stroke-width="1.7"/><path d="M6 12V6a2 2 0 0 1 4 0M7 19l-1 2m11-2 1 2" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>',
    train: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><rect x="5" y="3" width="14" height="15" rx="3" stroke="currentColor" stroke-width="1.7"/><path d="M8 21l2-3m6 3-2-3M5 9h14" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/><circle cx="9" cy="14" r="1" fill="currentColor"/><circle cx="15" cy="14" r="1" fill="currentColor"/></svg>',
    mapPin: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M12 21s7-5.5 7-12a7 7 0 1 0-14 0c0 6.5 7 12 7 12Z" stroke="currentColor" stroke-width="1.7"/><circle cx="12" cy="9" r="2.4" stroke="currentColor" stroke-width="1.5"/></svg>',
    calendar: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><rect x="3.5" y="5" width="17" height="16" rx="2" stroke="currentColor" stroke-width="1.7"/><path d="M8 3v4m8-4v4M3.5 10h17" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>',
    clock: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><circle cx="12" cy="12" r="9" stroke="currentColor" stroke-width="1.7"/><path d="M12 7v5l3.4 2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>',
    phone: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M7.5 3.5 10 8l-2 2.2c1.2 2.8 3.8 5.4 6.6 6.6L17 14.8l4.5 2.5V21c0 1-1 1.8-2 1.7C9.9 22 2 14.1 1.3 4.5 1.2 3.5 2 2.5 3 2.5h4.5Z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" transform="translate(1 0)"/></svg>',
    shield: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M12 2.8 20 6v6c0 5-4 8-8 9.5C8 20 4 17 4 12V6l8-3.2Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="m8.6 12 2.2 2.2 4.6-4.8" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    check: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="m4.5 12.5 5 5 10-11" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    alert: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M12 3 2.8 20h18.4L12 3Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M12 9v5m0 3v.2" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    close: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="m6 6 12 12M18 6 6 18" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    chevron: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="m6 9 6 6 6-6" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    menu: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M4 7h16M4 12h16M4 17h16" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>',
    user: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><circle cx="12" cy="8" r="3.4" stroke="currentColor" stroke-width="1.7"/><path d="M5 20c.6-3.4 3.4-5 7-5s6.4 1.6 7 5" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>',
    home: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="m3.5 11 8.5-7 8.5 7" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/><path d="M5.5 10v10h13V10" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/></svg>',
    chart: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M4 20V4m0 16h16" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><path d="M8 15v-4m4 4V7m4 8v-6" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>',
    comment: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M4 5h16v11H9l-4 4v-4H4V5Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M8 9h8m-8 3h5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>',
    settings: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><circle cx="12" cy="12" r="3" stroke="currentColor" stroke-width="1.7"/><path d="M12 2v3m0 14v3M2 12h3m14 0h3M5 5l2.1 2.1m9.8 9.8L19 19M19 5l-2.1 2.1M7.1 16.9 5 19" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>',
    trash: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3m-8 0 1 13h8l1-13M10 11v5m4-5v5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    edit: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="m4 20 4.5-1 11-11a2.1 2.1 0 0 0-3-3l-11 11L4 20Z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/><path d="m14 6 3 3" stroke="currentColor" stroke-width="1.5"/></svg>',
    plus: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M12 5v14M5 12h14" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    building: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M5 21V5h9v16M14 9h5v12M3 21h18" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/><path d="M8 9h3m-3 4h3m-3 4h3" stroke="currentColor" stroke-width="1.4" stroke-linecap="round"/></svg>',
    doc: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M6 3h8l4 4v14H6V3Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M14 3v5h5M9 13h6m-6 4h6" stroke="currentColor" stroke-width="1.4" stroke-linecap="round"/></svg>',
    upload: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M12 16V4m0 0L7 9m5-5 5 5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/><path d="M4 16v4h16v-4" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/></svg>',
    copy: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><rect x="8" y="8" width="12" height="13" rx="2" stroke="currentColor" stroke-width="1.6"/><path d="M16 8V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h3" stroke="currentColor" stroke-width="1.6"/></svg>',
    refresh: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M20 11a8 8 0 1 0-2.3 6M20 4v7h-7" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    compass: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><circle cx="12" cy="12" r="9" stroke="currentColor" stroke-width="1.6"/><path d="m15.5 8.5-2 5-5 2 2-5 5-2Z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/></svg>',
    leaf: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M20 4C12 4 5 8 5 15c0 3 2 5 5 5 7 0 10-7 10-16Z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/><path d="M4 21c2-6 6-10 12-13" stroke="currentColor" stroke-width="1.4" stroke-linecap="round"/></svg>',
    key: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><circle cx="8" cy="8" r="4.2" stroke="currentColor" stroke-width="1.7"/><path d="m11 11 9 9m-3-3 2-2m-4 0 2-2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>',
    wifi: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M3 9a14 14 0 0 1 18 0M6 12.5a9.5 9.5 0 0 1 12 0M9 16a5 5 0 0 1 6 0" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><circle cx="12" cy="19.5" r="1" fill="currentColor"/></svg>',
    car: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M4 16v-4l2-5h12l2 5v4M3 16h18v4H3v-4Z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/><circle cx="7.5" cy="16" r="1.4" stroke="currentColor" stroke-width="1.3"/><circle cx="16.5" cy="16" r="1.4" stroke="currentColor" stroke-width="1.3"/></svg>',
    ac: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><rect x="3" y="4" width="18" height="8" rx="2" stroke="currentColor" stroke-width="1.6"/><path d="M7 8h10m-7 8c0 2-1 3-2 4m6-4c0 2 1 3 2 4" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>',
    washer: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><rect x="4" y="3" width="16" height="18" rx="2" stroke="currentColor" stroke-width="1.6"/><circle cx="12" cy="13" r="4" stroke="currentColor" stroke-width="1.5"/><path d="M7 7h.2M10 7h.2" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>',
    kitchen: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M4 21V7h16v14M3 7h18M8 3v4m8-8v4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/><path d="M8 12h8v5H8z" stroke="currentColor" stroke-width="1.4"/></svg>',
    balcony: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M4 21V9h16v12M3 9l2-4h14l2 4M8 9v12m4-12v12m4-12v12" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round"/></svg>',
    elevator: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><rect x="6" y="3" width="12" height="18" rx="2" stroke="currentColor" stroke-width="1.6"/><path d="M12 3v18M9 9l1.5-2L12 9m0 6 1.5 2L15 15" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    logout: '<svg viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M10 4H5v16h5M14 8l4 4-4 4m4-4H9" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    quote: '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M9.5 6C6 7.5 4 10 4 13.4c0 2.8 1.6 4.6 4 4.6 2 0 3.4-1.4 3.4-3.4 0-2-1.3-3.2-3.2-3.2.4-1.6 1.6-2.8 3.4-3.6L9.5 6Zm9 0C15 7.5 13 10 13 13.4c0 2.8 1.6 4.6 4 4.6 2 0 3.4-1.4 3.4-3.4 0-2-1.3-3.2-3.2-3.2.4-1.6 1.6-2.8 3.4-3.6L18.5 6Z"/></svg>'
  };

  const STATUS = {
    1: { text: '待确认', cls: 'warning' },
    2: { text: '已确认', cls: 'success' },
    3: { text: '已签约', cls: 'coral' },
    4: { text: '已完成', cls: 'success' },
    5: { text: '已取消', cls: 'danger' }
  };

  function icon(name, extra) {
    const svg = ICONS[name] || ICONS.spark;
    return svg.replace('<svg ', '<svg class="' + (extra || '') + '" ');
  }

  function escapeHtml(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function money(value) {
    const n = Number(value || 0);
    return n.toLocaleString('zh-CN');
  }

  function formatDate(value, withTime) {
    if (!value) return '';
    const text = String(value).replace('T', ' ');
    if (withTime) return text.slice(0, 16);
    return text.slice(0, 10);
  }

  function toast(message, type) {
    let el = document.getElementById('yjToast');
    if (!el) {
      el = document.createElement('div');
      el.id = 'yjToast';
      el.className = 'yj-toast';
      document.body.appendChild(el);
    }
    el.className = 'yj-toast is-show' + (type === 'error' ? ' yj-toast--error' : '');
    el.innerHTML = icon(type === 'error' ? 'alert' : 'check') + '<span>' + escapeHtml(message) + '</span>';
    clearTimeout(el._timer);
    el._timer = setTimeout(() => { el.classList.remove('is-show'); }, 3200);
  }

  function splitTags(tags) {
    if (!tags) return [];
    if (Array.isArray(tags)) return tags.filter(Boolean);
    return String(tags).split(/[,，|]/).map(t => t.trim()).filter(Boolean);
  }

  function guestFavs() {
    try { return JSON.parse(localStorage.getItem(YJ.config.FAV_KEY) || '[]').map(String); }
    catch (e) { return []; }
  }

  function saveGuestFavs(ids) {
    localStorage.setItem(YJ.config.FAV_KEY, JSON.stringify(ids));
  }

  let favSet = new Set(guestFavs());

  async function syncFavorites() {
    if (YJ.api.token() && YJ.api.role() === 'tenant') {
      try {
        const list = await YJ.api.get('/favorites');
        favSet = new Set((list || []).map(item => String(item.houseId || item.house_id || item.id)));
      } catch (e) { /* 未登录或接口异常时保留本地状态 */ }
    } else {
      favSet = new Set(guestFavs());
    }
    document.querySelectorAll('[data-fav-id]').forEach(btn => {
      const active = favSet.has(String(btn.dataset.favId));
      btn.classList.toggle('is-fav', active);
      btn.innerHTML = active ? icon('heartFill') : icon('heart');
      btn.setAttribute('aria-label', active ? '取消收藏' : '收藏房源');
    });
    return favSet;
  }

  async function toggleFavorite(id, button) {
    const houseId = String(id);
    const active = favSet.has(houseId);
    if (YJ.api.token() && YJ.api.role() === 'tenant') {
      try {
        if (active) {
          await YJ.api.del('/favorites/' + houseId);
          favSet.delete(houseId);
          toast('已从收藏中移除');
        } else {
          await YJ.api.post('/favorites', { houseId: Number(houseId) });
          favSet.add(houseId);
          toast('已收藏，可在个人中心查看');
        }
      } catch (e) {
        toast(e.message, 'error');
        return;
      }
    } else {
      const ids = guestFavs();
      if (active) {
        const index = ids.indexOf(houseId);
        if (index >= 0) ids.splice(index, 1);
        favSet.delete(houseId);
        toast('已取消收藏（登录后可同步）');
      } else {
        ids.push(houseId);
        favSet.add(houseId);
        toast('已收藏到本机，登录后可同步');
      }
      saveGuestFavs(ids);
    }
    if (button) {
      const now = favSet.has(houseId);
      button.classList.toggle('is-fav', now);
      button.innerHTML = now ? icon('heartFill') : icon('heart');
    }
    document.dispatchEvent(new CustomEvent('yj:favorite', { detail: { id: houseId, active: favSet.has(houseId) } }));
  }

  const COMPARE_KEY = 'yj_compare_v1';

  function compareList() {
    try {
      const list = JSON.parse(localStorage.getItem(COMPARE_KEY) || '[]');
      return Array.isArray(list) ? list.map(String) : [];
    } catch (e) {
      return [];
    }
  }

  function renderCompareBar() {
    let bar = document.getElementById('yjCompareBar');
    if (!bar) {
      bar = document.createElement('div');
      bar.id = 'yjCompareBar';
      bar.className = 'yj-compare-bar';
      document.body.appendChild(bar);
    }
    const ids = compareList();
    if (!ids.length) {
      bar.classList.remove('is-open');
      bar.innerHTML = '';
      return;
    }
    bar.innerHTML = '<span class="yj-compare-bar__count">已选 <b>' + ids.length + '</b> / 4 套</span>' +
      '<a class="yj-btn yj-btn--coral yj-btn--sm" href="compare.html?ids=' + ids.join(',') + '">开始对比</a>' +
      '<button class="yj-compare-bar__clear" type="button" data-compare-clear>清空</button>';
    bar.classList.add('is-open');
  }

  function toggleCompare(houseId) {
    const id = String(houseId);
    let ids = compareList();
    if (ids.indexOf(id) >= 0) {
      ids = ids.filter(item => item !== id);
      toast('已移出对比');
    } else {
      if (ids.length >= 4) {
        toast('最多对比 4 套，请先移出一套', 'error');
        return;
      }
      ids.push(id);
      toast('已加入对比，可继续选择');
    }
    localStorage.setItem(COMPARE_KEY, JSON.stringify(ids));
    renderCompareBar();
    document.querySelectorAll('[data-compare-id="' + id + '"]').forEach(btn => {
      const active = ids.indexOf(id) >= 0;
      btn.classList.toggle('is-active', active);
      btn.innerHTML = icon('copy') + (active ? '已对比' : '对比');
    });
  }

  /** 房源封面：有图输出 <img>，无图输出“暂无封面图”占位块（不再借用其他房源的图）。 */
  function coverHtml(src, alt, extra) {
    if (src) return '<img src="' + escapeHtml(src) + '" alt="' + escapeHtml(alt || '') + '" loading="lazy"' + (extra || '') + '>';
    return '<span class="yj-no-photo"' + (extra || '') + '>' + icon('building') + '<small>暂无封面图</small></span>';
  }

  /** 同一批卡片已用过的图；houseCards 每次渲染前清空，保证一页内不重复。 */
  let usedCardImages = new Set();

  /** 无封面时取本房源图集中的一张配套图，优先选本页还没用过的。 */
  function cardImage(house) {
    if (house.coverImg) {
      usedCardImages.add(house.coverImg);
      return { src: house.coverImg, tag: '' };
    }
    const shots = String(house.gallery || '').split(',').map(s => s.trim())
      .filter(s => s && s.indexOf('/fridge/') < 0);
    if (!shots.length) return { src: '', tag: '' };
    const start = Number(house.id || 0) % shots.length;
    const ordered = shots.slice(start).concat(shots.slice(0, start));
    const src = ordered.find(s => !usedCardImages.has(s)) || ordered[0];
    usedCardImages.add(src);
    return { src, tag: '<span class="yj-house-card__shot">配套实景</span>' };
  }

  /** 批量渲染房源卡片：无封面房源从整页的配套图里挑本页未用过的。 */
  function houseCards(list, options) {
    usedCardImages = new Set();
    const pool = [];
    (list || []).forEach(h => String(h.gallery || '').split(',').forEach(s => {
      s = s.trim();
      if (s && s.indexOf('/fridge/') < 0 && pool.indexOf(s) < 0) pool.push(s);
    }));
    return (list || []).map(h => {
      if (!h.coverImg) {
        const own = String(h.gallery || '').split(',').map(s => s.trim());
        const free = own.concat(pool).filter(s => s && s.indexOf('/fridge/') < 0 && !usedCardImages.has(s));
        if (free.length) h = Object.assign({}, h, { gallery: free[0] });
      }
      return houseCard(h, options);
    }).join('');
  }

  function houseCard(house, options) {
    const opt = options || {};
    const id = house.id;
    const tags = splitTags(house.tags).slice(0, 3);
    const fav = favSet.has(String(id));
    const compared = compareList().indexOf(String(id)) >= 0;
    const badge = opt.badge || [house.cityName, house.district].filter(Boolean).join(' · ') || '在租';
    const score = house.score ? '<span class="yj-house-card__score">' + icon('star') + house.score + '</span>' : '';
    return '<article class="yj-house-card reveal" data-house-card="' + id + '">' +
      '<div class="yj-house-card__media">' +
      '<a href="house.html?id=' + id + '" aria-label="查看' + escapeHtml(house.title) + '">' +
      (function (img) { return coverHtml(img.src, house.title) + img.tag; })(cardImage(house)) + '</a>' +
      '<span class="yj-badge">' + escapeHtml(badge) + '</span>' +
      '<button class="yj-fav-btn' + (fav ? ' is-fav' : '') + '" type="button" data-fav-id="' + id + '" aria-label="收藏房源">' +
      (fav ? icon('heartFill') : icon('heart')) + '</button></div>' +
      '<div class="yj-house-card__body">' +
      '<div class="yj-house-card__meta"><span>' + icon('mapPin') + escapeHtml(house.district || '') + '</span>' +
      '<span>' + icon('bed') + escapeHtml(house.layout || '') + '</span>' +
      '<span>' + icon('area') + escapeHtml(house.area || '') + '㎡</span></div>' +
      '<h3><a href="house.html?id=' + id + '">' + escapeHtml(house.title) + '</a></h3>' +
      '<div class="yj-house-card__tags">' + tags.map(t => '<span class="yj-badge">' + escapeHtml(t) + '</span>').join('') + '</div>' +
      '<div class="yj-house-card__foot"><div><div class="yj-price">' + money(house.monthlyRent) +
      '<small> 元/月</small></div></div><div class="yj-house-card__tools">' + score +
      '<button class="yj-compare-btn' + (compared ? ' is-active' : '') + '" type="button" data-compare-id="' + id + '">' +
      icon('copy') + (compared ? '已对比' : '对比') + '</button></div></div></div></article>';
  }

  function skeletonCards(count, target) {
    const el = typeof target === 'string' ? document.querySelector(target) : target;
    if (!el) return;
    el.innerHTML = Array.from({ length: count || 3 }).map(() => '<div class="yj-skeleton yj-skeleton--card"></div>').join('');
  }

  function emptyState(title, desc, actionHtml) {
    return '<div class="yj-empty">' + icon('compass') + '<h3>' + escapeHtml(title) + '</h3><p>' +
      escapeHtml(desc || '') + '</p>' + (actionHtml || '') + '</div>';
  }

  function pagination(total, pageNum, pageSize, onChange) {
    const pages = Math.max(1, Math.ceil(total / pageSize));
    const current = Math.min(Math.max(1, pageNum), pages);
    const buttons = [];
    buttons.push('<button type="button" data-page="' + (current - 1) + '"' + (current <= 1 ? ' disabled' : '') + '>上一页</button>');
    const start = Math.max(1, current - 2);
    const end = Math.min(pages, start + 4);
    for (let i = start; i <= end; i++) {
      buttons.push('<button type="button" data-page="' + i + '" class="' + (i === current ? 'is-active' : '') + '">' + i + '</button>');
    }
    buttons.push('<button type="button" data-page="' + (current + 1) + '"' + (current >= pages ? ' disabled' : '') + '>下一页</button>');
    buttons.push('<span class="yj-pagination__info">共 ' + total + ' 条 · ' + pages + ' 页</span>');
    return '<div class="yj-pagination" data-pagination>' + buttons.join('') + '</div>';
  }

  function bindPagination(container, onChange) {
    const el = typeof container === 'string' ? document.querySelector(container) : container;
    if (!el) return;
    el.addEventListener('click', event => {
      const btn = event.target.closest('button[data-page]');
      if (!btn || btn.disabled) return;
      const page = Number(btn.dataset.page);
      if (page > 0) onChange(page);
    });
  }

  function statusBadge(status) {
    const item = STATUS[Number(status)] || { text: '未知', cls: 'sand' };
    return '<span class="yj-badge yj-badge--' + item.cls + '">' + item.text + '</span>';
  }

  function levelBadge(level) {
    const map = { high: ['高风险', 'danger'], medium: ['中风险', 'warning'], low: ['低风险', 'success'] };
    const item = map[level] || map.medium;
    return '<span class="yj-badge yj-badge--' + item[1] + '">' + item[0] + '</span>';
  }

  function stars(score) {
    const n = Math.max(0, Math.min(5, Math.round(Number(score || 0))));
    return '<span class="gao_review__stars">' + '★'.repeat(n) + '☆'.repeat(5 - n) + '</span>';
  }

  function renderNavAuth() {
    const box = document.querySelector('[data-nav-auth]');
    if (!box) return;
    const token = YJ.api.token();
    const user = YJ.api.user();
    const role = YJ.api.role();
    if (token && role === 'admin') {
      box.innerHTML = '<a class="gao_user" href="admin.html"><span class="gao_avatar">管</span><span>管理后台</span></a>' +
        '<button class="yj-btn yj-btn--ghost yj-btn--sm" type="button" data-logout>退出</button>';
    } else if (token && user) {
      const name = user.nickname || user.name || user.username || '租客';
      box.innerHTML = '<a class="gao_user" href="me.html"><span class="gao_avatar">' + escapeHtml(name.slice(0, 1)) +
        '</span><span>' + escapeHtml(name) + '</span></a>' +
        '<button class="yj-btn yj-btn--ghost yj-btn--sm" type="button" data-logout>退出</button>';
    } else {
      box.innerHTML = '<a class="yj-btn yj-btn--ghost yj-btn--sm" href="login.html">登录</a>' +
        '<a class="yj-btn yj-btn--sm" href="register.html">免费注册</a>';
    }
    box.querySelectorAll('[data-logout]').forEach(btn => {
      btn.addEventListener('click', () => {
        YJ.api.clearAuth();
        toast('已退出登录');
        setTimeout(() => location.href = 'index.html', 600);
      });
    });
  }

  function initNav() {
    const nav = document.querySelector('.gao_nav');
    if (!nav) return;
    const toggle = nav.querySelector('.gao_nav__toggle');
    const menu = nav.querySelector('.gao_menu');
    if (toggle && menu) {
      toggle.addEventListener('click', () => menu.classList.toggle('is-open'));
    }
    const onScroll = () => nav.classList.toggle('is-compact', window.scrollY > 36);
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    const path = location.pathname.split('/').pop() || 'index.html';
    nav.querySelectorAll('.gao_menu a').forEach(link => {
      const href = link.getAttribute('href');
      if (href === path || (path === '' && href === 'index.html')) link.classList.add('is-active');
    });
    renderNavAuth();
  }

  function initReveal() {
    const els = document.querySelectorAll('.reveal:not(.is-visible)');
    if (!els.length) return;
    if (!('IntersectionObserver' in window)) {
      els.forEach(el => el.classList.add('is-visible'));
      return;
    }
    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12, rootMargin: '0px 0px -40px 0px' });
    els.forEach(el => observer.observe(el));
  }

  function initCounters() {
    const counters = document.querySelectorAll('[data-count]');
    if (!counters.length) return;
    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (!entry.isIntersecting) return;
        const el = entry.target;
        const target = Number(el.dataset.count || 0);
        const suffix = el.dataset.suffix || '';
        const duration = 1300;
        const start = performance.now();
        function tick(now) {
          const progress = Math.min(1, (now - start) / duration);
          const eased = 1 - Math.pow(1 - progress, 3);
          el.textContent = Math.round(target * eased).toLocaleString('zh-CN') + suffix;
          if (progress < 1) requestAnimationFrame(tick);
        }
        requestAnimationFrame(tick);
        observer.unobserve(el);
      });
    }, { threshold: 0.4 });
    counters.forEach(el => observer.observe(el));
  }

  function initModal() {
    let modal = document.getElementById('yjModal');
    if (!modal) {
      modal = document.createElement('div');
      modal.id = 'yjModal';
      modal.className = 'yj-modal';
      modal.innerHTML = '<div class="yj-modal__dialog" role="dialog" aria-modal="true"></div>';
      document.body.appendChild(modal);
      modal.addEventListener('click', event => {
        if (event.target === modal || event.target.closest('[data-modal-close]')) closeModal();
      });
      document.addEventListener('keydown', event => {
        if (event.key === 'Escape') closeModal();
      });
    }
    return modal;
  }

  function openModal(options) {
    const modal = initModal();
    const dialog = modal.querySelector('.yj-modal__dialog');
    dialog.style.width = options.width || '';
    dialog.innerHTML = '<div class="yj-modal__head"><div><h3>' + escapeHtml(options.title || '') + '</h3>' +
      (options.subtitle ? '<p>' + escapeHtml(options.subtitle) + '</p>' : '') + '</div>' +
      '<button class="yj-modal__close" type="button" data-modal-close aria-label="关闭">' + icon('close') + '</button></div>' +
      '<div class="yj-modal__body">' + (options.body || '') + '</div>' +
      (options.footer ? '<div class="yj-modal__foot">' + options.footer + '</div>' : '');
    modal.classList.add('is-open');
    document.body.classList.add('no-scroll');
    if (options.onOpen) options.onOpen(dialog);
    return dialog;
  }

  function closeModal() {
    const modal = document.getElementById('yjModal');
    if (!modal) return;
    modal.classList.remove('is-open');
    document.body.classList.remove('no-scroll');
  }

  function confirmDialog(options) {
    return new Promise(resolve => {
      const dialog = openModal({
        title: options.title || '确认操作',
        subtitle: options.subtitle || '此操作需要再次确认',
        body: '<p style="color:var(--moss);font-size:13px;line-height:1.8">' + escapeHtml(options.message || '确定继续吗？') + '</p>',
        footer: '<button class="yj-btn yj-btn--ghost" type="button" data-modal-close>取消</button>' +
          '<button class="yj-btn ' + (options.danger ? 'yj-btn--coral' : '') + '" type="button" data-confirm>确定</button>',
        onOpen(dialog) {
          dialog.querySelector('[data-confirm]').addEventListener('click', () => {
            closeModal();
            resolve(true);
          });
          const cancel = dialog.querySelector('.yj-modal__close');
          if (cancel) cancel.addEventListener('click', () => resolve(false));
        }
      });
      dialog.addEventListener('click', event => {
        if (event.target.closest('[data-modal-close]')) resolve(false);
        if (event.target === dialog.parentElement) resolve(false);
      });
    });
  }

  function init() {
    initNav();
    initReveal();
    initCounters();
    renderCompareBar();
    const year = document.querySelector('[data-year]');
    if (year) year.textContent = new Date().getFullYear();
    if (YJ.api.token() && YJ.api.role() === 'tenant') {
      document.addEventListener('yj:refresh-fav', syncFavorites);
    }
    document.addEventListener('click', event => {
      const favBtn = event.target.closest('[data-fav-id]');
      if (favBtn) {
        event.preventDefault();
        event.stopPropagation();
        toggleFavorite(favBtn.dataset.favId, favBtn);
        return;
      }
      const compareBtn = event.target.closest('[data-compare-id]');
      if (compareBtn) {
        event.preventDefault();
        event.stopPropagation();
        toggleCompare(compareBtn.dataset.compareId);
        return;
      }
      if (event.target.closest('[data-compare-clear]')) {
        event.preventDefault();
        localStorage.removeItem(COMPARE_KEY);
        renderCompareBar();
        toast('已清空对比');
      }
    });
  }

  YJ.ui = {
    icon,
    escapeHtml,
    money,
    formatDate,
    toast,
    splitTags,
    houseCard,
    houseCards,
    coverHtml,
    skeletonCards,
    emptyState,
    pagination,
    bindPagination,
    statusBadge,
    levelBadge,
    stars,
    initReveal,
    renderNavAuth,
    syncFavorites,
    toggleFavorite,
    toggleCompare,
    renderCompareBar,
    openModal,
    closeModal,
    confirmDialog,
    init,
    STATUS
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
