/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * config.js：前端运行配置（接口地址、站点信息、本地缓存键）
 */
window.YJ_CONFIG = {
  API_BASE: (window.localStorage.getItem('yj_api_base') || 'http://localhost:8080/api').replace(/\/$/, ''),
  WEB_NAME: '悦居 · 大连租房',
  STUDENT: '高亚妮',
  STUDENT_NO: '24001010432',
  TOKEN_KEY: 'yj_token',
  USER_KEY: 'yj_user',
  ROLE_KEY: 'yj_role',
  FAV_KEY: 'yj_favorites_guest'
};

window.YJ = window.YJ || {};
YJ.config = window.YJ_CONFIG;
