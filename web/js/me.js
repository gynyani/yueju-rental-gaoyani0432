/*
 * 【文件说明】me.js
 * 职责：个人中心：/auth/me、/auth/profile、/auth/password，资料与密码修改
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：me.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * me.js：租客个人中心、订单/预约/评价列表与资料修改
 */
(function () {
  if (!YJ.api.requireRole('tenant')) return;
  const $ = selector => document.querySelector(selector);
  const user = YJ.api.user() || {};

  const VIEW_STATUS = {
    1: ['待确认', 'warning'],
    2: ['已确认', 'success'],
    3: ['已完成', 'sand'],
    4: ['已取消', 'danger']
  };

  // 设置个人资料（data）
  function setProfile(data) {
    const name = data.nickname || data.name || data.username || '租客';
    $('#meName').textContent = name;
    $('#meMeta').textContent = '租客账号 · ' + (data.phone || '未绑定手机') + ' · ' + (data.email || '未绑定邮箱');
    const avatar = $('#meAvatar');
    avatar.textContent = name.slice(0, 1);
    if (data.avatar) {
      avatar.style.backgroundImage = 'url("' + data.avatar + '")';
      avatar.style.backgroundSize = 'cover';
      avatar.style.backgroundPosition = 'center';
      avatar.textContent = '';
    }
    $('#profileNickname').value = data.nickname || '';
    $('#profilePhone').value = data.phone || '';
    $('#profileEmail').value = data.email || '';
    $('#profileAvatar').value = data.avatar || '';
  }

  // 加载个人资料
  async function loadProfile() {
    try {
      const me = await YJ.api.get('/auth/me');
      setProfile(me);
      localStorage.setItem(YJ.config.USER_KEY, JSON.stringify(me));
      YJ.ui.renderNavAuth();
    } catch (e) {
      setProfile(user);
    }
  }

  // 加载统计格
  async function loadStats() {
    try {
      const data = await YJ.api.get('/users/overview');
      $('#statFavorites').textContent = data.favorites || 0;
      $('#statOrders').textContent = data.orders || 0;
      $('#statViewings').textContent = data.viewings || 0;
      $('#statDemands').textContent = data.demands || 0;
    } catch (e) { /* 统计失败不阻塞列表 */ }
  }

  // 渲染订单列表（items）
  function renderOrders(items) {
    const list = $('#orderList');
    if (!items.length) {
      list.innerHTML = YJ.ui.emptyState('还没有租房订单', '在房源详情页点击“申请租下这套房”，订单会出现在这里。', '<a class="yj-btn" href="houses.html">去看房</a>');
      return;
    }
    list.innerHTML = items.map(order =>
      '<article class="gao_me-order">' +
      YJ.ui.coverHtml(order.coverImg, order.houseTitle) +
      '<div><h4><a href="house.html?id=' + order.houseId + '">' + YJ.ui.escapeHtml(order.houseTitle || ('房源 #' + order.houseId)) + '</a></h4>' +
      '<p>' + YJ.ui.escapeHtml(order.orderNo) + ' · 起租 ' + YJ.ui.formatDate(order.startDate) + ' · ' + order.months + ' 个月</p>' +
      '<p style="margin-top:2px">押金 ' + YJ.ui.money(order.depositAmount) + ' · 合计 ' + YJ.ui.money(order.totalAmount) + ' 元</p></div>' +
      '<div class="gao_me-order__right"><strong>¥' + YJ.ui.money(order.totalAmount) + '</strong>' + YJ.ui.statusBadge(order.status) +
      (Number(order.status) <= 2 ? '<button class="yj-btn yj-btn--ghost yj-btn--sm" type="button" data-cancel-order="' + order.id + '" style="margin-top:8px">取消申请</button>' : '') +
      '</div></article>'
    ).join('');
    list.querySelectorAll('[data-cancel-order]').forEach(btn => {
      btn.addEventListener('click', async () => {
        const confirmed = await YJ.ui.confirmDialog({
          title: '取消租房申请',
          message: '取消后订单状态会变为“已取消”，如需继续租住请重新申请。',
          danger: true
        });
        if (!confirmed) return;
        try {
          await YJ.api.put('/orders/' + btn.dataset.cancelOrder + '/cancel');
          YJ.ui.toast('订单已取消');
          await Promise.all([loadOrders(), loadStats()]);
        } catch (e) {
          YJ.ui.toast(e.message, 'error');
        }
      });
    });
  }

  // 渲染看房预约（items）
  function renderViewings(items) {
    const list = $('#viewingList');
    if (!items.length) {
      list.innerHTML = YJ.ui.emptyState('还没有预约看房', '打开任意房源详情，选择日期和时段，房东会收到你的预约。', '<a class="yj-btn" href="houses.html">去预约</a>');
      return;
    }
    list.innerHTML = items.map(item => {
      const status = VIEW_STATUS[Number(item.status)] || VIEW_STATUS[1];
      return '<article class="gao_me-order">' +
        YJ.ui.coverHtml(item.coverImg, item.houseTitle) +
        '<div><h4><a href="house.html?id=' + item.houseId + '">' + YJ.ui.escapeHtml(item.houseTitle || ('房源 #' + item.houseId)) + '</a></h4>' +
        '<p>' + YJ.ui.formatDate(item.visitDate) + ' · ' + YJ.ui.escapeHtml(item.timeSlot) + '</p>' +
        '<p style="margin-top:2px">' + YJ.ui.escapeHtml(item.remark || '无备注') + '</p></div>' +
        '<div class="gao_me-order__right"><span class="yj-badge yj-badge--' + status[1] + '">' + status[0] + '</span>' +
        '<p style="margin-top:6px">' + YJ.ui.formatDate(item.createTime, true) + '</p></div></article>';
    }).join('');
  }

  // 渲染评论列表（items）
  function renderComments(items) {
    const list = $('#commentList');
    if (!items.length) {
      list.innerHTML = YJ.ui.emptyState('还没有写过评价', '住过之后，把真实的感受留给下一位租客。', '<a class="yj-btn" href="houses.html">去看看</a>');
      return;
    }
    list.innerHTML = items.map(item =>
      '<article class="gao_me-order" style="grid-template-columns:minmax(0,1fr) auto">' +
      '<div><h4><a href="house.html?id=' + item.houseId + '">' + YJ.ui.escapeHtml(item.houseTitle || ('房源 #' + item.houseId)) + '</a></h4>' +
      '<p style="margin-top:6px;color:var(--ink-soft)">' + YJ.ui.escapeHtml(item.content) + '</p>' +
      '<p style="margin-top:5px">' + YJ.ui.formatDate(item.createTime) + ' · ' + (item.isShow ? '公开展示' : '待审核') + '</p></div>' +
      '<div class="gao_me-order__right">' + YJ.ui.stars(item.score) + '<p style="margin-top:5px">' + (item.score || 0) + '.0 分</p></div></article>'
    ).join('');
  }

  // 加载订单列表
  async function loadOrders() {
    try {
      const items = await YJ.api.get('/orders/my');
      renderOrders(items || []);
    } catch (e) {
      $('#orderList').innerHTML = YJ.ui.emptyState('订单加载失败', e.message, '<button class="yj-btn" onclick="location.reload()">重试</button>');
    }
  }

  // 加载看房预约
  async function loadViewings() {
    try {
      const items = await YJ.api.get('/viewings/my');
      renderViewings(items || []);
    } catch (e) {
      $('#viewingList').innerHTML = YJ.ui.emptyState('预约加载失败', e.message, '<button class="yj-btn" onclick="location.reload()">重试</button>');
    }
  }

  // 加载评论列表
  async function loadComments() {
    try {
      const items = await YJ.api.get('/comments/my');
      renderComments(items || []);
    } catch (e) {
      $('#commentList').innerHTML = YJ.ui.emptyState('评价加载失败', e.message, '<button class="yj-btn" onclick="location.reload()">重试</button>');
    }
  }

  document.querySelectorAll('.gao_me-tabs button').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.gao_me-tabs button').forEach(item => {
        item.classList.toggle('is-active', item === btn);
        item.setAttribute('aria-selected', item === btn ? 'true' : 'false');
      });
      document.querySelectorAll('[data-panel-body]').forEach(panel => {
        panel.style.display = panel.dataset.panelBody === btn.dataset.panel ? '' : 'none';
      });
    });
  });

  $('#profileForm').addEventListener('submit', async event => {
    event.preventDefault();
    const nickname = $('#profileNickname').value.trim();
    const phone = $('#profilePhone').value.trim();
    if (!nickname) {
      YJ.ui.toast('昵称不能为空', 'error');
      return;
    }
    if (phone && !/^1[3-9]\d{9}$/.test(phone)) {
      YJ.ui.toast('手机号格式不正确', 'error');
      return;
    }
    const submit = $('#profileSubmit');
    submit.classList.add('is-loading');
    try {
      const data = await YJ.api.put('/auth/profile', {
        nickname,
        phone,
        email: $('#profileEmail').value.trim(),
        avatar: $('#profileAvatar').value.trim()
      });
      localStorage.setItem(YJ.config.USER_KEY, JSON.stringify(data));
      setProfile(data);
      YJ.ui.renderNavAuth();
      YJ.ui.toast('资料已保存');
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
    } finally {
      submit.classList.remove('is-loading');
      submit.textContent = '保存资料';
    }
  });

  $('#passwordForm').addEventListener('submit', async event => {
    event.preventDefault();
    const oldPassword = $('#oldPassword').value;
    const newPassword = $('#newPassword').value;
    if (!oldPassword || newPassword.length < 6) {
      YJ.ui.toast('请填写原密码和至少 6 位的新密码', 'error');
      return;
    }
    const submit = $('#passwordSubmit');
    submit.classList.add('is-loading');
    try {
      await YJ.api.put('/auth/password', { oldPassword, newPassword });
      $('#passwordForm').reset();
      YJ.ui.toast('密码已修改');
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
    } finally {
      submit.classList.remove('is-loading');
      submit.textContent = '修改密码';
    }
  });

  $('#meLogout').addEventListener('click', async () => {
    const confirmed = await YJ.ui.confirmDialog({
      title: '退出登录',
      message: '退出后会回到首页，本机收藏与登录态将被清除。'
    });
    if (!confirmed) return;
    YJ.api.clearAuth();
    localStorage.removeItem(YJ.config.FAV_KEY);
    YJ.ui.toast('已退出登录');
    setTimeout(() => { location.href = 'index.html'; }, 500);
  });

  setProfile(user);
  loadProfile();
  loadStats();
  loadOrders();
  loadViewings();
  loadComments();
})();
