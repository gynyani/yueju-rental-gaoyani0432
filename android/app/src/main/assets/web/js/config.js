/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * config.js：前端运行配置（接口地址、站点信息、本地缓存键）
 */
const apiFromUrl = new URLSearchParams(window.location.search).get('api');
if (apiFromUrl) {
  try { window.localStorage.setItem('yj_api_base', apiFromUrl); } catch (e) { /* WebView 首次启动 */ }
}
window.YJ_CONFIG = {
  API_BASE: (apiFromUrl || window.localStorage.getItem('yj_api_base') ||
    (window.location.protocol === 'file:' ? 'http://10.0.2.2:8080/api' : 'http://localhost:8080/api')).replace(/\/$/, ''),
  WEB_NAME: '悦居 · 全国租房',
  STUDENT: '高亚妮',
  STUDENT_NO: '24001010432',
  TOKEN_KEY: 'yj_token',
  USER_KEY: 'yj_user',
  ROLE_KEY: 'yj_role',
  FAV_KEY: 'yj_favorites_guest'
};

window.YJ = window.YJ || {};
YJ.config = window.YJ_CONFIG;

