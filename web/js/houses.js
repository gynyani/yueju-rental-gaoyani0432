/*
 * 【文件说明】houses.js
 * 职责：找房列表逻辑：筛选条件、排序、分页，取 /portal/houses 渲染卡片
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：houses.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * houses.js：多维筛选、分页、骨架屏、URL 同步与收藏
 */
(function () {
  const grid = document.getElementById('houseGrid');
  const resultCount = document.getElementById('resultCount');
  const filterCount = document.getElementById('filterCount');
  const activeFilters = document.getElementById('activeFilters');
  const pagination = document.getElementById('listPagination');
  const keywordInput = document.getElementById('filterKeyword');
  const sortSelect = document.getElementById('sortSelect');
  const communitySelect = document.getElementById('filterCommunity');
  const form = document.getElementById('filterForm');

  const city = YJ.city ? YJ.city.get() : { code: 'dalian', name: '大连' };
  const state = {
    city: city.code, keyword: '', district: '', communityId: '', roomCount: '', minRent: '', maxRent: '',
    metro: '', tag: '', orientation: '', decoration: '', elevator: '', sort: 'latest', pageNum: 1, pageSize: 9
  };

  // 读取地址
  function readUrl() {
    const q = new URLSearchParams(location.search);
    state.city = q.get('city') || state.city;
    state.keyword = q.get('keyword') || '';
    state.district = q.get('district') || '';
    state.communityId = q.get('communityId') || '';
    state.roomCount = q.get('roomCount') || '';
    state.minRent = q.get('minRent') || '';
    state.maxRent = q.get('maxRent') || '';
    state.metro = q.get('metro') || '';
    state.tag = q.get('tag') || '';
    state.orientation = q.get('orientation') || '';
    state.decoration = q.get('decoration') || '';
    state.elevator = q.get('elevator') || '';
    state.sort = q.get('sort') || 'latest';
    state.pageNum = Number(q.get('page') || 1);
    if (keywordInput) keywordInput.value = state.keyword;
    if (sortSelect) sortSelect.value = state.sort;
  }

  // 同步标签块组（group, attr, value）
  function syncChips(group, attr, value) {
    if (!group) return;
    group.querySelectorAll('.yj-chip').forEach(chip => {
      const chipValue = chip.dataset[attr] || '';
      let active = chipValue === String(value || '');
      if (attr === 'rent') {
        active = (chip.dataset.min || '') === String(state.minRent || '') && (chip.dataset.max || '') === String(state.maxRent || '');
      }
      if (attr === 'room') {
        active = chipValue === String(value || '');
      }
      chip.classList.toggle('is-active', active);
    });
  }

  // 同步全部标签块组
  function syncAllChips() {
    syncChips(document.querySelector('[data-district-chips]'), 'district', state.district);
    syncChips(document.querySelector('[data-room-chips]'), 'room', state.roomCount);
    syncChips(document.querySelector('[data-rent-chips]'), 'rent');
    syncChips(document.querySelector('[data-metro-chips]'), 'metro', state.metro);
    syncChips(document.querySelector('[data-tag-chips]'), 'tag', state.tag);
    syncChips(document.querySelector('[data-orientation-chips]'), 'orientation', state.orientation);
    syncChips(document.querySelector('[data-decoration-chips]'), 'decoration', state.decoration);
    syncChips(document.querySelector('[data-elevator-chips]'), 'elevator', state.elevator);
    if (communitySelect) communitySelect.value = state.communityId || '';
  }

  // 构建参数（page）
  function buildParams(page) {
    const params = new URLSearchParams();
    params.set('pageNum', page || 1);
    params.set('pageSize', state.pageSize);
    if (state.city) params.set('city', state.city);
    if (state.keyword) params.set('keyword', state.keyword);
    if (state.district) params.set('district', state.district);
    if (state.communityId) params.set('communityId', state.communityId);
    if (state.roomCount) params.set('roomCount', state.roomCount);
    if (state.minRent) params.set('minRent', state.minRent);
    if (state.maxRent) params.set('maxRent', state.maxRent);
    if (state.metro) params.set('metro', state.metro);
    if (state.tag) params.set('tag', state.tag);
    if (state.orientation) params.set('orientation', state.orientation);
    if (state.decoration) params.set('decoration', state.decoration);
    if (state.elevator !== '') params.set('elevator', state.elevator);
    params.set('sort', state.sort);
    return params;
  }

  // 写入地址
  function writeUrl() {
    const params = new URLSearchParams();
    if (state.keyword) params.set('keyword', state.keyword);
    if (state.district) params.set('district', state.district);
    if (state.communityId) params.set('communityId', state.communityId);
    if (state.roomCount) params.set('roomCount', state.roomCount);
    if (state.minRent) params.set('minRent', state.minRent);
    if (state.maxRent) params.set('maxRent', state.maxRent);
    if (state.metro) params.set('metro', state.metro);
    if (state.tag) params.set('tag', state.tag);
    if (state.orientation) params.set('orientation', state.orientation);
    if (state.decoration) params.set('decoration', state.decoration);
    if (state.elevator !== '') params.set('elevator', state.elevator);
    if (state.sort !== 'latest') params.set('sort', state.sort);
    if (state.pageNum > 1) params.set('page', state.pageNum);
    if (state.city) params.set('city', state.city);
    const url = location.pathname + (params.toString() ? '?' + params.toString() : '');
    history.replaceState(null, '', url);
  }

  // 渲染激活态筛选面板
  function renderActiveFilters() {
    if (!activeFilters) return;
    const chips = [];
    if (state.keyword) chips.push(['keyword', '关键词：' + state.keyword]);
    if (state.district) chips.push(['district', state.district]);
    if (state.communityId) {
      const label = communitySelect && communitySelect.selectedOptions[0]
        ? communitySelect.selectedOptions[0].textContent : ('小区 #' + state.communityId);
      chips.push(['communityId', label]);
    }
    if (state.roomCount) chips.push(['roomCount', state.roomCount === '1' ? '一居' : state.roomCount === '2' ? '两居' : state.roomCount === '3' ? '三居' : state.roomCount + ' 居']);
    if (state.minRent || state.maxRent) chips.push(['rent', '租金 ' + (state.minRent || '0') + '-' + (state.maxRent || '不限')]);
    if (state.metro) chips.push(['metro', state.metro]);
    if (state.tag) chips.push(['tag', state.tag]);
    if (state.orientation) chips.push(['orientation', '朝向 ' + state.orientation]);
    if (state.decoration) chips.push(['decoration', state.decoration]);
    if (state.elevator !== '') chips.push(['elevator', state.elevator === '1' ? '有电梯' : '无电梯']);
    if (!chips.length) {
      activeFilters.innerHTML = '';
      return;
    }
    activeFilters.innerHTML = chips.map(item =>
      '<button type="button" class="yj-chip is-active" data-clear="' + item[0] + '">' + YJ.ui.escapeHtml(item[1]) + ' ×</button>'
    ).join('') + '<button type="button" class="yj-chip" data-clear="all">清空全部</button>';
    activeFilters.querySelectorAll('[data-clear]').forEach(btn => {
      btn.addEventListener('click', () => {
        const key = btn.dataset.clear;
        if (key === 'all') {
          Object.assign(state, { keyword: '', district: '', communityId: '', roomCount: '', minRent: '', maxRent: '', metro: '', tag: '', orientation: '', decoration: '', elevator: '', pageNum: 1 });
          if (keywordInput) keywordInput.value = '';
          if (communitySelect) communitySelect.value = '';
        } else if (key === 'rent') {
          state.minRent = '';
          state.maxRent = '';
        } else {
          state[key] = '';
          if (key === 'keyword' && keywordInput) keywordInput.value = '';
          if (key === 'communityId' && communitySelect) communitySelect.value = '';
        }
        state.pageNum = 1;
        syncAllChips();
        writeUrl();
        load(1);
      });
    });
  }

  // 加载（page）
  async function load(page) {
    if (!grid) return;
    state.pageNum = page || 1;
    writeUrl();
    renderActiveFilters();
    YJ.ui.skeletonCards(6, grid);
    if (resultCount) resultCount.textContent = '正在读取房源…';
    try {
      const data = await YJ.api.get('/portal/houses?' + buildParams(state.pageNum).toString());
      const list = data.list || [];
      const total = data.total || 0;
      if (resultCount) resultCount.innerHTML = '找到 <strong>' + total + '</strong> 套在租房源';
      if (filterCount) filterCount.textContent = '当前 ' + total + ' 套';
      if (!list.length) {
        grid.innerHTML = YJ.ui.emptyState('没有完全匹配的房源', '试着放宽租金或换一个区域，也可以让 选房顾问给出取舍方案。',
          '<a class="yj-btn yj-btn--coral" href="ai-advisor.html">帮我挑一挑</a>');
        if (pagination) pagination.innerHTML = '';
        return;
      }
      grid.innerHTML = YJ.ui.houseCards(list);
      if (pagination) {
        pagination.innerHTML = YJ.ui.pagination(total, data.pageNum || state.pageNum, data.pageSize || state.pageSize);
      }
      await YJ.ui.syncFavorites();
      YJ.ui.initReveal();
    } catch (e) {
      grid.innerHTML = YJ.ui.emptyState('房源列表加载失败', e.message,
        '<button class="yj-btn" type="button" onclick="location.reload()">重新加载</button>');
      if (resultCount) resultCount.textContent = '加载失败';
    }
  }

  // 绑定标签块分组（selector, attr）
  function bindChipGroup(selector, attr) {
    const group = document.querySelector(selector);
    if (!group) return;
    group.addEventListener('click', event => {
      const chip = event.target.closest('.yj-chip');
      if (!chip) return;
      if (attr === 'rent') {
        state.minRent = chip.dataset.min || '';
        state.maxRent = chip.dataset.max || '';
      } else {
        state[attr] = chip.dataset[attr] || '';
      }
      state.pageNum = 1;
      syncAllChips();
      load(1);
    });
  }

  if (keywordInput) {
    keywordInput.addEventListener('keydown', event => {
      if (event.key === 'Enter') {
        event.preventDefault();
        state.keyword = keywordInput.value.trim();
        state.pageNum = 1;
        load(1);
      }
    });
  }
  if (sortSelect) {
    sortSelect.addEventListener('change', () => {
      state.sort = sortSelect.value;
      state.pageNum = 1;
      load(1);
    });
  }
  if (form) {
    form.addEventListener('reset', event => {
      event.preventDefault();
      Object.assign(state, { keyword: '', district: '', communityId: '', roomCount: '', minRent: '', maxRent: '', metro: '', tag: '', orientation: '', decoration: '', elevator: '', pageNum: 1 });
      if (keywordInput) keywordInput.value = '';
      if (communitySelect) communitySelect.value = '';
      syncAllChips();
      load(1);
    });
  }
  if (communitySelect) {
    communitySelect.addEventListener('change', () => {
      state.communityId = communitySelect.value;
      state.pageNum = 1;
      syncAllChips();
      load(1);
    });
    YJ.api.get('/portal/communities?pageSize=50&sort=default&city=' + encodeURIComponent(state.city)).then(data => {
      (data.list || []).forEach(item => {
        const option = document.createElement('option');
        option.value = item.id;
        option.textContent = item.name + ' · ' + item.district;
        communitySelect.appendChild(option);
      });
      communitySelect.value = state.communityId || '';
      renderActiveFilters();
    }).catch(() => {});
  }
  if (pagination) {
    pagination.addEventListener('click', event => {
      const btn = event.target.closest('button[data-page]');
      if (!btn || btn.disabled) return;
      load(Number(btn.dataset.page));
    });
  }

  bindChipGroup('[data-district-chips]', 'district');
  bindChipGroup('[data-room-chips]', 'roomCount');
  bindChipGroup('[data-rent-chips]', 'rent');
  bindChipGroup('[data-metro-chips]', 'metro');
  bindChipGroup('[data-tag-chips]', 'tag');
  bindChipGroup('[data-orientation-chips]', 'orientation');
  bindChipGroup('[data-decoration-chips]', 'decoration');
  bindChipGroup('[data-elevator-chips]', 'elevator');

  // 加载城市元信息
  async function loadCityMeta() {
    const selected = YJ.city ? YJ.city.get() : city;
    state.city = selected.code;
    document.querySelectorAll('[data-city-name]').forEach(el => { el.textContent = selected.name; });
    try {
      const meta = await YJ.api.get('/portal/meta?city=' + encodeURIComponent(selected.code));
      const group = document.querySelector('[data-district-chips]');
      if (group) {
        const districts = meta.districts || [];
        group.innerHTML = '<button class="yj-chip is-active" type="button" data-district="">不限</button>' +
          districts.map(item => '<button class="yj-chip" type="button" data-district="' +
            YJ.ui.escapeHtml(item.name) + '">' + YJ.ui.escapeHtml(item.name) +
            '<i class="yj-chip__count">' + item.houseCount + '</i></button>').join('');
        syncAllChips();
      }
      const metroGroup = document.querySelector('[data-metro-chips]');
      if (metroGroup && meta.city) {
        metroGroup.dataset.cityLoaded = '1';
      }
    } catch (e) {
      // 元数据失败不阻塞列表
    }
  }

  loadCityMeta();
  readUrl();
  syncAllChips();
  load(state.pageNum);
})();


