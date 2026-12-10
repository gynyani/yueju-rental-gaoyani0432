/*
 * 【文件说明】auth.js
 * 职责：登录 / 注册 / 角色切换（租客、管理员）、演示账号一键填充
 * 依赖：config.js、api.js、ui.js（必须在本文件之前加载）
 * 被引用：login.html、register.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * auth.js：登录角色切换、表单校验、图形验证码与注册
 */
(function () {
  const loginForm = document.getElementById('loginForm');
  const registerForm = document.getElementById('registerForm');
  let loginRole = 'tenant';
  let captchaId = '';

  // 安全来源
  function safeFrom() {
    const from = new URLSearchParams(location.search).get('from');
    if (from && !from.includes('://') && !from.startsWith('//')) {
      return decodeURIComponent(from);
    }
    return '';
  }

  if (loginForm) {
    const roleFromUrl = new URLSearchParams(location.search).get('role');
    if (roleFromUrl === 'admin') loginRole = 'admin';
    const username = document.getElementById('loginUsername');
    const password = document.getElementById('loginPassword');
    const submit = document.getElementById('loginSubmit');

    // 应用角色（role）
    function applyRole(role) {
      loginRole = role;
      document.querySelectorAll('[data-login-role]').forEach(btn => {
        btn.classList.toggle('is-active', btn.dataset.loginRole === role);
      });
      username.placeholder = role === 'admin' ? '管理员用户名' : '租客用户名';
      username.value = '';
      password.value = '';
    }

    document.querySelectorAll('[data-login-role]').forEach(btn => {
      btn.addEventListener('click', () => applyRole(btn.dataset.loginRole));
    });
    applyRole(loginRole);

    document.querySelectorAll('[data-demo]').forEach(btn => {
      btn.addEventListener('click', () => {
        const role = btn.dataset.demo;
        applyRole(role);
        if (role === 'admin') {
          username.value = 'admin';
          password.value = '123456';
        } else {
          username.value = 'zhangsan';
          password.value = '123456';
        }
        YJ.ui.toast('账号已填入，点击登录即可');
      });
    });

    document.getElementById('togglePassword').addEventListener('click', event => {
      const visible = password.type === 'text';
      password.type = visible ? 'password' : 'text';
      event.target.textContent = visible ? '显示' : '隐藏';
    });

    loginForm.addEventListener('submit', async event => {
      event.preventDefault();
      const name = username.value.trim();
      const pwd = password.value;
      if (!name || pwd.length < 6) {
        YJ.ui.toast('请输入用户名和至少 6 位密码', 'error');
        return;
      }
      submit.classList.add('is-loading');
      submit.innerHTML = '<span class="yj-spinner"></span> 登录中';
      try {
        const data = await YJ.api.post('/auth/login', { username: name, password: pwd, role: loginRole }, false);
        YJ.api.saveAuth(data);
        YJ.ui.toast('登录成功，正在进入…');
        const target = loginRole === 'admin' ? 'admin.html' : (safeFrom() || 'me.html');
        setTimeout(() => { location.href = target; }, 500);
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
        submit.classList.remove('is-loading');
        submit.innerHTML = '登录 <span>→</span>';
      }
    });
  }

  if (registerForm) {
    const image = document.getElementById('captchaImg');
    const hint = document.getElementById('captchaHint');
    const submit = document.getElementById('registerSubmit');

    // 刷新验证码
    async function refreshCaptcha() {
      try {
        const data = await YJ.api.get('/auth/captcha', false);
        captchaId = data.captchaId;
        image.src = data.image;
        hint.textContent = '验证码已更新，5 分钟内有效';
      } catch (e) {
        hint.textContent = e.message;
        YJ.ui.toast('验证码加载失败，请稍后重试', 'error');
      }
    }

    document.getElementById('captchaBtn').addEventListener('click', refreshCaptcha);
    refreshCaptcha();

    registerForm.addEventListener('submit', async event => {
      event.preventDefault();
      const username = document.getElementById('regUsername').value.trim();
      const nickname = document.getElementById('regNickname').value.trim();
      const phone = document.getElementById('regPhone').value.trim();
      const password = document.getElementById('regPassword').value;
      const confirm = document.getElementById('regConfirm').value;
      const captcha = document.getElementById('regCaptcha').value.trim();
      if (!/^[A-Za-z0-9_]{4,20}$/.test(username)) {
        YJ.ui.toast('用户名为 4-20 位字母、数字或下划线', 'error');
        return;
      }
      if (!nickname) {
        YJ.ui.toast('请填写昵称', 'error');
        return;
      }
      if (!/^1[3-9]\d{9}$/.test(phone)) {
        YJ.ui.toast('请输入 11 位手机号', 'error');
        return;
      }
      if (password.length < 6 || password.length > 20) {
        YJ.ui.toast('密码长度为 6-20 位', 'error');
        return;
      }
      if (password !== confirm) {
        YJ.ui.toast('两次输入的密码不一致', 'error');
        return;
      }
      if (!captchaId || captcha.length !== 4) {
        YJ.ui.toast('请输入 4 位图形验证码', 'error');
        return;
      }
      if (!document.getElementById('agreeTerms').checked) {
        YJ.ui.toast('请先阅读并同意用户服务说明', 'error');
        return;
      }
      submit.classList.add('is-loading');
      submit.innerHTML = '<span class="yj-spinner"></span> 创建中';
      try {
        const data = await YJ.api.post('/auth/register', {
          username,
          password,
          nickname,
          phone,
          email: document.getElementById('regEmail').value.trim(),
          captchaId,
          captchaCode: captcha
        }, false);
        YJ.api.saveAuth(data);
        YJ.ui.toast('账号创建成功，正在进入个人中心');
        setTimeout(() => { location.href = 'me.html'; }, 600);
      } catch (e) {
        YJ.ui.toast(e.message, 'error');
        submit.classList.remove('is-loading');
        submit.textContent = '创建账号';
        refreshCaptcha();
      }
    });
  }
})();
