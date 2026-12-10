/*
 * 【文件说明】favorites.js
 * 职责：我的收藏：本地收藏 id 批量取 /portal/houses/{id} 详情后渲染
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：favorites.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * favorites.js：登录租客收藏同步；未登录时读取本机收藏
 */
(function () {
  const grid = document.getElementById('favoriteGrid');
  const empty = document.getElementById('favoriteEmpty');
  const summary = document.getElementById('favoriteSummary');

  // 加载
  async function load() {
    grid.innerHTML = '<div class="yj-skeleton yj-skeleton--card"></div><div class="yj-skeleton yj-skeleton--card"></div><div class="yj-skeleton yj-skeleton--card"></div>';
    empty.innerHTML = '';
    let list = [];
    let guest = false;
    try {
      if (YJ.api.token() && YJ.api.role() === 'tenant') {
        list = await YJ.api.get('/favorites');
      } else {
        guest = true;
        const ids = JSON.parse(localStorage.getItem(YJ.config.FAV_KEY) || '[]');
        if (ids.length) {
          const results = await Promise.all(ids.map(id => YJ.api.get('/portal/houses/' + id).then(data => data.house).catch(() => null)));
          list = results.filter(Boolean);
        }
      }
    } catch (e) {
      summary.textContent = e.message;
    }
    summary.textContent = guest
      ? '当前为本机收藏，共 ' + list.length + ' 套；登录租客账号后可跨设备同步。'
      : '已同步到账号，共 ' + list.length + ' 套在租房源。';
    if (!list.length) {
      grid.innerHTML = '';
      empty.innerHTML = YJ.ui.emptyState('还没有收藏房源', '在房源卡片右上角点一下爱心，就能把喜欢的房子先存起来。',
        '<a class="yj-btn yj-btn--coral" href="houses.html">去找房</a>' + (guest ? ' <a class="yj-btn yj-btn--ghost" href="login.html">登录同步</a>' : ''));
      return;
    }
    grid.innerHTML = YJ.ui.houseCards(list, { badge: '已收藏' });
    await YJ.ui.syncFavorites();
    YJ.ui.initReveal();
  }

  document.getElementById('favoriteRefresh').addEventListener('click', load);
  document.addEventListener('yj:favorite', event => {
    if (event.detail && !event.detail.active) {
      setTimeout(load, 150);
    }
  });
  load();
})();
