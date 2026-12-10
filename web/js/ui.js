/*
 * 【文件说明】ui.js
 * 职责：全站组件库：房源卡、分页、骨架屏、空状态、弹层、toast、图标、转义、滚动入场、数字滚动
 * 依赖：config.js（必须在本文件之前加载）
 * 被引用：所有页面（在页面脚本之前加载）
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * ui.js：图标、导航、卡片、分页、弹层、提示与通用交互
 */
(function () {
  /*
   * 【图标清单】ICON_NAMES：脚本动态渲染用的 47 个图标名，全部取自阿里巴巴 iconfont（www.iconfont.cn）
   * 另有 23 个页面装饰用的线性图标（品牌 logo、搜索放大镜、登录输入框、后台导航等）
   * 不经过本函数，直接在 HTML 里写 <use href="#icon-名字">，两者合并成雪碧图的 70 个 symbol
   * 来源：① Ant Design 官方图标库（cid=9402）② SDICS 通用图标库-单色（cid=54209）
   *       ③ 公寓配套设施小图标（cid=21410）④ 单图标搜索：树叶 / 阳台 / 引号
   * 图标本体不写在这里，统一放在 assets/icons/iconfont.js 的 SVG Symbol 雪碧图中，
   * 页面用 <svg class="yj-icon"><use href="#icon-名字"></use></svg> 引用：
   * 支持多色、可离线、无字体请求，并且能用 font-size 和 color 控制大小与颜色。
   */
  const ICON_NAMES = ['logo', 'search', 'heart', 'heartFill', 'spark', 'arrow', 'arrowUpRight', 'star', 'bed', 'area', 'bath', 'train', 'mapPin', 'calendar', 'clock', 'phone', 'shield', 'check', 'alert', 'close', 'chevron', 'menu', 'user', 'home', 'chart', 'comment', 'settings', 'trash', 'edit', 'plus', 'building', 'doc', 'upload', 'copy', 'refresh', 'compass', 'leaf', 'key', 'wifi', 'car', 'ac', 'washer', 'kitchen', 'balcony', 'elevator', 'logout', 'quote'];

  /*
   * 图标（name, extra）
   * name：图标名，必须在 ICON_NAMES 里，写错时回退到 spark，避免出现空白
   * extra：追加的 class 名，用于组件内部单独调尺寸或颜色
   * 返回：一段 Symbol 引用，浏览器会到雪碧图里找 #icon-name 并渲染
   */
  function icon(name, extra) {
    const key = ICON_NAMES.indexOf(name) > -1 ? name : 'spark';
    const cls = extra ? 'yj-icon ' + extra : 'yj-icon';
    return '<svg class="' + cls + '" aria-hidden="true" fill="currentColor"><use href="#icon-' + key + '"></use></svg>';
  }


  const STATUS = {
    1: { text: '待确认', cls: 'warning' },
    2: { text: '已确认', cls: 'success' },
    3: { text: '已签约', cls: 'coral' },
    4: { text: '已完成', cls: 'success' },
    5: { text: '已取消', cls: 'danger' }
  };

  // 转义HTML（value）
  function escapeHtml(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  // 金额（value）
  function money(value) {
    const n = Number(value || 0);
    return n.toLocaleString('zh-CN');
  }

  // 格式化日期（value, withTime）
  function formatDate(value, withTime) {
    if (!value) return '';
    const text = String(value).replace('T', ' ');
    if (withTime) return text.slice(0, 16);
    return text.slice(0, 10);
  }

  // 轻提示（message, type）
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

  // 拆分标签组（tags）
  function splitTags(tags) {
    if (!tags) return [];
    if (Array.isArray(tags)) return tags.filter(Boolean);
    return String(tags).split(/[,，|]/).map(t => t.trim()).filter(Boolean);
  }

  // 游客态收藏
  function guestFavs() {
    try { return JSON.parse(localStorage.getItem(YJ.config.FAV_KEY) || '[]').map(String); }
    catch (e) { return []; }
  }

  // 保存游客态收藏（ids）
  function saveGuestFavs(ids) {
    localStorage.setItem(YJ.config.FAV_KEY, JSON.stringify(ids));
  }

  let favSet = new Set(guestFavs());

  // 同步收藏列表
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

  // 切换收藏（id, button）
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

  // 对比列表
  function compareList() {
    try {
      const list = JSON.parse(localStorage.getItem(COMPARE_KEY) || '[]');
      return Array.isArray(list) ? list.map(String) : [];
    } catch (e) {
      return [];
    }
  }

  // 渲染对比栏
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

  // 切换对比（houseId）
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

  /** 房源封面：有图输出 <img>，无图输出“暂无封面图”占位块（不再借用其他房源的图）。
   *  loading="lazy" 让浏览器只请求进入视口附近的图片：首屏请求数少、带宽省、首屏更快。
   *  alt 用房源标题，屏幕阅读器和图片加载失败时都有意义。 */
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

  // 房源卡片（house, options）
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

  // 骨架屏卡片列表（count, target）
  function skeletonCards(count, target) {
    const el = typeof target === 'string' ? document.querySelector(target) : target;
    if (!el) return;
    el.innerHTML = Array.from({ length: count || 3 }).map(() => '<div class="yj-skeleton yj-skeleton--card"></div>').join('');
  }

  // 空状态状态（title, desc, actionHtml）
  function emptyState(title, desc, actionHtml) {
    return '<div class="yj-empty">' + icon('compass') + '<h3>' + escapeHtml(title) + '</h3><p>' +
      escapeHtml(desc || '') + '</p>' + (actionHtml || '') + '</div>';
  }

  // 分页（total, pageNum, pageSize, onChange）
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

  // 绑定分页（container, onChange）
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

  // 状态徽标（status）
  function statusBadge(status) {
    const item = STATUS[Number(status)] || { text: '未知', cls: 'sand' };
    return '<span class="yj-badge yj-badge--' + item.cls + '">' + item.text + '</span>';
  }

  // 等级徽标（level）
  function levelBadge(level) {
    const map = { high: ['高风险', 'danger'], medium: ['中风险', 'warning'], low: ['低风险', 'success'] };
    const item = map[level] || map.medium;
    return '<span class="yj-badge yj-badge--' + item[1] + '">' + item[0] + '</span>';
  }

  // 星级（score）
  function stars(score) {
    const n = Math.max(0, Math.min(5, Math.round(Number(score || 0))));
    return '<span class="gao_review__stars">' + '★'.repeat(n) + '☆'.repeat(5 - n) + '</span>';
  }

  // 渲染导航鉴权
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

  // 初始化导航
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

  // 滚动入场：不用 CSS 一次性把所有动画播完，而是元素进入视口才播一次
  function initReveal() {
    const els = document.querySelectorAll('.reveal:not(.is-visible)');
    if (!els.length) return;

    // 老浏览器没有 IntersectionObserver，直接全部显示：
    // 绝不能因为动画不支持就让内容永远透明（渐进增强，基础功能不依赖动画）
    if (!('IntersectionObserver' in window)) {
      els.forEach(el => el.classList.add('is-visible'));
      return;
    }

    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');   // 进入视口才加类，触发 CSS 里的 opacity/transform 过渡
          observer.unobserve(entry.target);           // 播完立刻停止观察，长列表不会越滚越卡
        }
      });
      // threshold 0.12：元素露出 12% 就播；rootMargin 底部提前 40px 判定，滚动手感更顺
    }, { threshold: 0.12, rootMargin: '0px 0px -40px 0px' });

    els.forEach(el => observer.observe(el));
  }

  // 初始化数字滚动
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
        // 刻度（now）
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

  // 初始化弹层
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

  // 打开弹层（options）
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

  // 关闭弹层
  function closeModal() {
    const modal = document.getElementById('yjModal');
    if (!modal) return;
    modal.classList.remove('is-open');
    document.body.classList.remove('no-scroll');
  }

  // 确认对话框（options）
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

  // 初始化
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
