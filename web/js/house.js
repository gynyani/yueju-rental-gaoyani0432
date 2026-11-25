/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * house.js：详情按 id 加载、图集、配套、租金测算、预约与租房申请
 */
(function () {
  const id = Number(new URLSearchParams(location.search).get('id') || 1);
  const page = {
    house: null,
    comments: [],
    gallery: [],
    galleryIndex: 0
  };

  const $ = selector => document.querySelector(selector);

  function tomorrow() {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return d.toISOString().slice(0, 10);
  }

  function renderMeta(house) {
    const items = [
      ['bed', '户型', house.layout],
      ['area', '面积', (house.area || 0) + ' ㎡'],
      ['building', '楼层', (house.floor || '—') + ' / ' + (house.totalFloor || '—') + ' 层'],
      ['compass', '朝向', house.orientation || '—'],
      ['leaf', '装修', house.decoration || '—'],
      ['train', '地铁', (house.metroLine || '—') + ' · ' + (house.metroStation || '') + '（' + (house.metroDistance || 0) + ' 米）']
    ];
    $('#detailMeta').innerHTML = items.map(item =>
      '<div class="gao_detail-meta__item">' + YJ.ui.icon(item[0]) + '<div><span>' + item[1] + '</span><strong>' +
      YJ.ui.escapeHtml(item[2] || '—') + '</strong></div></div>'
    ).join('');
  }

  function renderGallery(house) {
    const gallery = (house.gallery || house.coverImg || '').split(',').map(s => s.trim()).filter(Boolean);
    page.gallery = gallery.length ? gallery : [house.coverImg || 'assets/images/house-01.jpg'];
    page.galleryIndex = 0;
    $('#galleryMain').src = page.gallery[0];
    $('#galleryMain').alt = house.title + ' 主图';
    $('#galleryCount').textContent = '1 / ' + page.gallery.length;
    $('#galleryThumbs').innerHTML = page.gallery.map((src, index) =>
      '<button class="gao_gallery__thumb' + (index === 0 ? ' is-active' : '') + '" type="button" data-gallery="' + index + '">' +
      '<img src="' + YJ.ui.escapeHtml(src) + '" alt="' + YJ.ui.escapeHtml(house.title) + ' 图片 ' + (index + 1) + '" loading="lazy"></button>'
    ).join('');
    $('#galleryThumbs').onclick = event => {
      const btn = event.target.closest('[data-gallery]');
      if (!btn) return;
      switchGallery(Number(btn.dataset.gallery));
    };
  }

  function switchGallery(index) {
    if (!page.gallery.length) return;
    const main = $('#galleryMain');
    page.galleryIndex = (index + page.gallery.length) % page.gallery.length;
    main.classList.add('is-switching');
    setTimeout(() => {
      main.src = page.gallery[page.galleryIndex];
      main.classList.remove('is-switching');
    }, 220);
    $('#galleryCount').textContent = (page.galleryIndex + 1) + ' / ' + page.gallery.length;
    document.querySelectorAll('.gao_gallery__thumb').forEach((thumb, i) => {
      thumb.classList.toggle('is-active', i === page.galleryIndex);
    });
  }

  function renderFacilities(house) {
    const tags = YJ.ui.splitTags(house.tags);
    const highlights = String(house.highlights || '');
    const list = [
      { icon: 'wifi', label: '宽带', on: true },
      { icon: 'ac', label: '空调', on: true },
      { icon: 'washer', label: '洗衣机', on: true },
      { icon: 'kitchen', label: '可做饭', on: tags.includes('可做饭') || highlights.includes('厨房') },
      { icon: 'balcony', label: '阳台 / 露台', on: highlights.includes('阳台') || highlights.includes('露台') || tags.includes('露台') },
      { icon: 'elevator', label: '电梯', on: (house.totalFloor || 0) > 7 },
      { icon: 'car', label: '停车位', on: tags.includes('车位') || highlights.includes('停车') },
      { icon: 'bath', label: '独立卫浴', on: String(house.layout || '').includes('1卫') }
    ];
    $('#facilityGrid').innerHTML = list.map(item =>
      '<div class="gao_facility' + (item.on ? '' : ' is-off') + '">' + YJ.ui.icon(item.icon) + '<span>' + item.label + '</span></div>'
    ).join('');
    $('#facilityCount').textContent = list.filter(item => item.on).length + ' 项可用';
  }

  function depositMonths(rule) {
    if (!rule) return 1;
    if (rule.includes('押二')) return 2;
    if (rule.includes('押一付三')) return 1;
    if (rule.includes('押一付一')) return 1;
    return 1;
  }

  function renderCalc() {
    if (!page.house) return;
    const rent = Number(page.house.monthlyRent || 0);
    const months = Number($('#calcMonths').value || 12);
    const deposit = Number($('#calcDeposit').value || 1);
    const service = Number(page.house.serviceFee || 0);
    const total = rent * (deposit + 1) + service;
    $('#calcTotal').textContent = '¥ ' + YJ.ui.money(total);
    $('#calcDetail').textContent = '押金 ' + YJ.ui.money(rent * deposit) + ' + 首月租金 ' + YJ.ui.money(rent) + '，租期 ' + months + ' 个月';
  }

  function renderComments(comments, avgScore) {
    $('#reviewAvg').textContent = comments.length ? '平均 ' + (avgScore || 0) + ' 分 · ' + comments.length + ' 条' : '暂无公开评价';
    $('#reviewList').innerHTML = comments.length ? comments.map(comment =>
      '<div class="gao_review"><div class="gao_review__head"><div class="gao_review__user"><span class="gao_review__avatar">' +
      YJ.ui.escapeHtml((comment.nickname || '租客').slice(0, 1)) + '</span><span>' + YJ.ui.escapeHtml(comment.nickname || '匿名租客') +
      '</span></div>' + YJ.ui.stars(comment.score) + '</div><p>' + YJ.ui.escapeHtml(comment.content) + '</p><div class="gao_review__meta">' +
      YJ.ui.formatDate(comment.createTime) + ' · 已核验租约评价</div></div>'
    ).join('') : '<div class="yj-empty" style="padding:28px">' + YJ.ui.icon('comment') + '<h3>还没有公开评价</h3><p>住过的人还没有留下文字，先去看看房。</p></div>';
  }

  function renderPoi(house) {
    const street = house.street || house.district || '房源所在地';
    const poi = [
      [house.metroStation ? house.metroStation + '站' : '地铁站', (house.metroDistance || 0) + ' 米', 'train'],
      ['星海广场 / 最近商圈', '约 1.2 公里', 'mapPin'],
      ['社区便利店', '约 200 米', 'home'],
      ['社区医院 / 药店', '约 900 米', 'shield']
    ];
    $('#mapLabel').textContent = street + ' · 悦居房源';
    $('#poiList').innerHTML = poi.map(item =>
      '<div class="gao_poi__row"><div class="flex gap-8" style="align-items:center">' + YJ.ui.icon(item[2]) +
      '<strong>' + YJ.ui.escapeHtml(item[0]) + '</strong></div><span>' + item[1] + '</span></div>'
    ).join('');
  }

  function fillBookingUser() {
    const user = YJ.api.user();
    if (user) {
      if (!$('#visitName').value) $('#visitName').value = user.nickname || user.name || '';
      if (!$('#visitPhone').value) $('#visitPhone').value = user.phone || '';
    }
    if (!$('#visitDate').value) $('#visitDate').value = tomorrow();
  }

  async function load() {
    if (!Number.isFinite(id) || id <= 0) {
      $('#detailTitle').textContent = '房源编号不正确';
      return;
    }
    $('#footerHouseId').textContent = id;
    try {
      const data = await YJ.api.get('/portal/houses/' + id);
      const house = data.house;
      page.house = house;
      page.comments = data.comments || [];
      document.title = house.title + ' · 悦居大连租房 | 高亚妮 24001010432';
      $('#detailCrumb').textContent = house.title;
      $('#detailTitle').textContent = house.title;
      $('#detailSubtitle').textContent = house.subtitle || '';
      $('#detailPrice').textContent = YJ.ui.money(house.monthlyRent);
      $('#bookingPrice').textContent = YJ.ui.money(house.monthlyRent);
      $('#detailDeposit').textContent = house.depositRule || '押一付一';
      $('#detailTags').innerHTML = '<span class="yj-badge yj-badge--coral">' + YJ.ui.escapeHtml(house.typeName || '整租') +
        '</span><span class="yj-badge">' + YJ.ui.escapeHtml(house.district) + '</span><span class="yj-badge">' +
        YJ.ui.escapeHtml(house.layout) + '</span>';
      $('#detailIntro').textContent = house.intro || '';
      $('#detailHighlights').innerHTML = String(house.highlights || '').split(/[,，]/).filter(Boolean).map(item =>
        '<span class="yj-badge yj-badge--sand">' + YJ.ui.escapeHtml(item.trim()) + '</span>'
      ).join('');
      renderMeta(house);
      renderGallery(house);
      renderFacilities(house);
      renderComments(page.comments, data.avgScore);
      renderPoi(house);
      $('#detailFav').dataset.favId = house.id;
      $('#calcDeposit').value = depositMonths(house.depositRule);
      renderCalc();

      $('#similarGrid').innerHTML = (data.similar || []).length
        ? data.similar.map(item => YJ.ui.houseCard(item)).join('')
        : YJ.ui.emptyState('暂时没有相似房源', '换一个区域看看，或让 AI 帮你找替代方案。', '<a class="yj-btn" href="houses.html">浏览全部</a>');
      YJ.ui.syncFavorites();
      YJ.ui.initReveal();
      fillBookingUser();
    } catch (e) {
      $('#detailTitle').textContent = '房源加载失败';
      $('#detailIntro').textContent = e.message;
      $('#reviewList').innerHTML = YJ.ui.emptyState('暂时看不到这套房', e.message, '<a class="yj-btn" href="houses.html">回到房源列表</a>');
      YJ.ui.toast(e.message, 'error');
    }
  }

  $('#calcMonths').addEventListener('change', renderCalc);
  $('#calcDeposit').addEventListener('change', renderCalc);

  $('#bookingForm').addEventListener('submit', async event => {
    event.preventDefault();
    if (!YJ.api.token() || YJ.api.role() !== 'tenant') {
      YJ.ui.toast('请先登录租客账号再预约看房', 'error');
      setTimeout(() => { location.href = 'login.html?from=' + encodeURIComponent('house.html?id=' + id); }, 700);
      return;
    }
    const name = $('#visitName').value.trim();
    const phone = $('#visitPhone').value.trim();
    if (!name || !/^1[3-9]\d{9}$/.test(phone)) {
      YJ.ui.toast('请填写称呼和 11 位手机号', 'error');
      return;
    }
    const btn = $('#bookingSubmit');
    btn.classList.add('is-loading');
    btn.innerHTML = '<span class="yj-spinner"></span> 提交中';
    try {
      await YJ.api.post('/viewings', {
        houseId: id,
        name,
        phone,
        visitDate: $('#visitDate').value,
        timeSlot: $('#timeSlot').value,
        remark: $('#visitRemark').value.trim()
      });
      YJ.ui.toast('预约已提交，房东确认后会在“我的”页面显示');
      $('#bookingForm').reset();
      fillBookingUser();
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
    } finally {
      btn.classList.remove('is-loading');
      btn.textContent = '提交预约';
    }
  });

  $('#orderBtn').addEventListener('click', () => {
    if (!YJ.api.token() || YJ.api.role() !== 'tenant') {
      YJ.ui.toast('请先登录租客账号再申请租房', 'error');
      setTimeout(() => { location.href = 'login.html?from=' + encodeURIComponent('house.html?id=' + id); }, 700);
      return;
    }
    if (!page.house) return;
    YJ.ui.openModal({
      title: '申请租下这套房',
      subtitle: page.house.title + ' · ' + YJ.ui.money(page.house.monthlyRent) + ' 元/月',
      body: '<form id="orderForm" class="yj-modal__body">' +
        '<div class="yj-field"><label for="orderStart">起租日期</label><input class="yj-input" id="orderStart" type="date" value="' + tomorrow() + '" required></div>' +
        '<div class="yj-field"><label for="orderMonths">租期（1-24 个月）</label><input class="yj-input" id="orderMonths" type="number" min="1" max="24" value="12" required></div>' +
        '<div class="yj-field"><label for="orderRemark">备注</label><textarea class="yj-textarea" id="orderRemark" placeholder="例如：希望周末签约，需要开租房发票"></textarea></div>' +
        '<div class="gao_booking__note">' + YJ.ui.icon('shield') + '<span>提交后生成待确认订单，后台确认后进入签约流程；本页面不涉及在线支付。</span></div>' +
        '</form>',
      footer: '<button class="yj-btn yj-btn--ghost" type="button" data-modal-close>取消</button>' +
        '<button class="yj-btn yj-btn--coral" type="button" id="orderSubmit">提交申请</button>',
      onOpen() {
        document.getElementById('orderSubmit').addEventListener('click', async () => {
          const startDate = document.getElementById('orderStart').value;
          const months = Number(document.getElementById('orderMonths').value);
          if (!startDate || !months || months < 1 || months > 24) {
            YJ.ui.toast('请填写有效的起租日期和租期', 'error');
            return;
          }
          const submit = document.getElementById('orderSubmit');
          submit.classList.add('is-loading');
          submit.textContent = '提交中…';
          try {
            await YJ.api.post('/orders', {
              houseId: id,
              startDate,
              months,
              remark: document.getElementById('orderRemark').value.trim()
            });
            YJ.ui.closeModal();
            YJ.ui.toast('租房申请已提交，可在“我的”页面跟踪');
          } catch (e) {
            YJ.ui.toast(e.message, 'error');
            submit.classList.remove('is-loading');
            submit.textContent = '提交申请';
          }
        });
      }
    });
  });

  load();
})();
