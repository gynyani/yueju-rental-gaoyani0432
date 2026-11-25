/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * index.js：首页真实数据加载、搜索联动与数字统计
 */
(function () {
  const featuredGrid = document.getElementById('featuredGrid');
  const form = document.getElementById('heroSearch');
  const keyword = document.getElementById('heroKeyword');
  const district = document.getElementById('heroDistrict');

  function goSearch() {
    const params = new URLSearchParams();
    const key = keyword.value.trim();
    if (key) params.set('keyword', key);
    if (district.value) params.set('district', district.value);
    location.href = 'houses.html' + (params.toString() ? '?' + params.toString() : '');
  }

  if (form) {
    form.addEventListener('submit', event => {
      event.preventDefault();
      goSearch();
    });
  }
  if (district) {
    district.addEventListener('change', goSearch);
  }
  document.querySelectorAll('.yj-search-suggest button').forEach(btn => {
    btn.addEventListener('click', () => {
      keyword.value = btn.dataset.term || '';
      goSearch();
    });
  });

  async function loadHome() {
    if (!featuredGrid) return;
    try {
      const data = await YJ.api.get('/portal/home');
      const list = (data.featured || []).slice(0, 3);
      featuredGrid.innerHTML = list.length
        ? list.map(item => YJ.ui.houseCard(item)).join('')
        : YJ.ui.emptyState('暂时没有精选房源', '稍后刷新，或直接进入房源列表浏览。', '<a class="yj-btn" href="houses.html">查看全部房源</a>');
      YJ.ui.syncFavorites();
      YJ.ui.initReveal();
      const stats = data.stats || {};
      const counters = document.querySelectorAll('[data-count]');
      if (counters.length && stats.onlineHouses) {
        counters[0].dataset.count = stats.onlineHouses;
        counters[0].textContent = stats.onlineHouses;
        counters[1].dataset.count = stats.districts || 6;
        counters[1].textContent = stats.districts || 6;
        counters[2].dataset.count = 24;
        counters[2].textContent = '24';
      }
    } catch (e) {
      featuredGrid.innerHTML = YJ.ui.emptyState('首页数据暂时没有加载出来', e.message, '<button class="yj-btn" type="button" onclick="location.reload()">重新加载</button>');
    }
  }

  loadHome();
})();
