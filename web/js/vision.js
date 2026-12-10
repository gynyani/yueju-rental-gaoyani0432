/*
 * 【文件说明】vision.js
 * 职责：AI 照片看房：上传照片 POST /ai/vision/analyze，分析采光户型瑕疵
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：ai-vision.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * vision.js：上传室内照片，调用同一个 照片分析 照片分析服务
 */
(function () {
  const $ = selector => document.querySelector(selector);
  const esc = YJ.ui.escapeHtml;
  let imageData = '';
  let imageName = '';

  // 设置图片（dataUrl, name）
  function setImage(dataUrl, name) {
    imageData = dataUrl;
    imageName = name || '房图';
    const empty = $('#visionEmpty');
    const preview = $('#visionPreview');
    const image = $('#visionImage');
    if (image) image.src = dataUrl;
    if (empty) empty.hidden = true;
    if (preview) preview.hidden = false;
  }

  // 读取文件（file）
  function readFile(file) {
    if (!file) return;
    if (!/^image\//.test(file.type)) {
      alert('请选择 JPG / PNG / WEBP 图片');
      return;
    }
    if (file.size > 12 * 1024 * 1024) {
      alert('图片超过 12MB，请压缩后再上传');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      const original = reader.result;
      const img = new Image();
      img.onload = () => {
        const max = 1280;
        const scale = Math.min(1, max / Math.max(img.width, img.height));
        const canvas = document.createElement('canvas');
        canvas.width = Math.round(img.width * scale);
        canvas.height = Math.round(img.height * scale);
        canvas.getContext('2d').drawImage(img, 0, 0, canvas.width, canvas.height);
        setImage(canvas.toDataURL('image/jpeg', 0.82), file.name);
      };
      img.onerror = () => setImage(original, file.name);
      img.src = original;
    };
    reader.readAsDataURL(file);
  }

  // 渲染分析（payload）
  function renderAnalysis(payload) {
    const body = $('#visionResultBody');
    if (!body) return;
    const analysis = payload.analysis || {};
    const tags = Array.isArray(analysis.tags) ? analysis.tags :
      String(analysis.tags || '').split(',').map(item => item.trim()).filter(Boolean);
    const confidence = Math.round(Number(analysis.confidence || 0) * 100);
    const model = $('#visionModel');
    if (model) model.textContent = '照片分析完成';
    body.innerHTML =
      '<p class="yj-vision-summary">' + esc(analysis.summary || '已完成图片理解') + '</p>' +
      '<div class="yj-vision-tags">' + tags.map(tag => '<span class="yj-badge">' + esc(tag) + '</span>').join('') + '</div>' +
      '<div class="yj-vision-grid">' +
      cell('房间类型', analysis.roomType) + cell('装修风格', analysis.style) +
      cell('采光', analysis.lighting) + cell('家具', analysis.furniture) +
      cell('明显缺陷', analysis.defects) + cell('适合人群', analysis.suitableFor) +
      cell('建议租金', analysis.suggestedRent) + cell('图片状态', analysis.condition) +
      '</div>' +
      '<div class="yj-vision-confidence"><small>结果参考度 ' + confidence + '%</small>' +
      '<div class="yj-vision-confidence__bar"><i style="width:' + Math.max(0, Math.min(100, confidence)) + '%"></i></div></div>' +
      '';
  }

  // 单元格（label, value）
  function cell(label, value) {
    return '<div><small>' + esc(label) + '</small><b>' + esc(value || '—') + '</b></div>';
  }

  // 显示错误（message）
  function showError(message) {
    const body = $('#visionResultBody');
    if (body) body.innerHTML = '<p class="yj-vision-error">' + esc(message) + '</p>';
    const model = $('#visionModel');
    if (model) model.textContent = '调用失败';
  }

  // 分析
  async function analyze() {
    if (!imageData) {
      alert('先选择一张室内照片');
      return;
    }
    const button = $('#visionAnalyze');
    if (button) {
      button.disabled = true;
      button.textContent = '正在仔细看照片…';
    }
    const city = $('#visionCity') ? $('#visionCity').value : (YJ.city ? YJ.city.get().code : 'dalian');
    const question = $('#visionQuestion') ? $('#visionQuestion').value.trim() : '';
    try {
      const payload = await YJ.api.post('/ai/vision/analyze', {
        imageUrl: imageData,
        question: question,
        city: city
      });
      renderAnalysis(payload || {});
    } catch (error) {
      showError(error.message || '照片分析暂时没有完成');
    } finally {
      if (button) {
        button.disabled = false;
        button.textContent = '开始分析';
      }
    }
  }

  // 启动
  async function boot() {
    const current = YJ.city ? YJ.city.get() : { code: 'dalian', name: '大连' };
    const select = $('#visionCity');
    if (select) {
      try {
        const cities = await YJ.city.list();
        select.innerHTML = cities.map(city => '<option value="' + city.code + '"' +
          (city.code === current.code ? ' selected' : '') + '>' + esc(city.name) + '</option>').join('');
      } catch (e) {
        select.innerHTML = '<option value="' + current.code + '">' + esc(current.name) + '</option>';
      }
    }
    try {
      const info = await YJ.api.get('/ai/info');
      if ($('#visionModel') && info && info.visionModel) {
        $('#visionModel').textContent = '照片分析';
      }
    } catch (e) { /* 分析信息失败不影响分析 */ }

    const file = $('#visionFile');
    $('#visionPick') && $('#visionPick').addEventListener('click', () => file && file.click());
    $('#visionChange') && $('#visionChange').addEventListener('click', () => file && file.click());
    file && file.addEventListener('change', () => readFile(file.files[0]));

    const drop = $('#visionDrop');
    if (drop) {
      ['dragenter', 'dragover'].forEach(type => drop.addEventListener(type, event => {
        event.preventDefault();
        drop.classList.add('is-over');
      }));
      ['dragleave', 'drop'].forEach(type => drop.addEventListener(type, event => {
        event.preventDefault();
        drop.classList.remove('is-over');
      }));
      drop.addEventListener('drop', event => {
        if (event.dataTransfer.files && event.dataTransfer.files[0]) readFile(event.dataTransfer.files[0]);
      });
    }

    document.querySelectorAll('[data-sample]').forEach(button => {
      button.addEventListener('click', () => {
        const src = button.dataset.sample;
        const image = new Image();
        image.onload = () => {
          const canvas = document.createElement('canvas');
          const scale = Math.min(1, 1280 / Math.max(image.width, image.height));
          canvas.width = Math.round(image.width * scale);
          canvas.height = Math.round(image.height * scale);
          canvas.getContext('2d').drawImage(image, 0, 0, canvas.width, canvas.height);
          setImage(canvas.toDataURL('image/jpeg', 0.82), button.textContent);
        };
        image.src = src;
      });
    });

    $('#visionAnalyze') && $('#visionAnalyze').addEventListener('click', analyze);
  }

  boot();
})();
