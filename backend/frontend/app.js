'use strict';
const $ = (s) => document.querySelector(s);
const e = (v) =>
  String(v ?? '').replace(
    /[&<>"']/g,
    (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c],
  );
function icon(name) {
  return `<svg class="icon" aria-hidden="true"><use href="/assets/icons.svg#${name}"></use></svg>`;
}
const statuses = {
  PENDING: '待审核',
  READY: '待领取',
  BORROWED: '借阅中',
  RETURNED: '已归还',
  ARCHIVED: '已归档',
  REJECTED: '已驳回',
  CANCELLED: '已取消',
  EXPIRED: '已失效',
  LOST_PENDING: '遗失待处理',
};
const roles = { STUDENT: '学生读者', LIBRARIAN: '图书馆员', ADMIN: '系统管理员' };
const state = {
  token: sessionStorage.getItem('sx_token'),
  user: null,
  userQuery: '',
  page: 'catalog',
  view: 'grid',
  number: 1,
  query: '',
  category: '',
  kind: '',
  course: '',
  status: '',
  orderQuery: '',
  period: 90,
  categories: [],
  courses: [],
};
let toastTimer;
function toast(text) {
  if ($('#modal').open) {
    let notice = $('#dialog-message');
    if (!notice) {
      notice = document.createElement('p');
      notice.id = 'dialog-message';
      notice.setAttribute('role', 'alert');
      $('#modal-body').prepend(notice);
    }
    notice.textContent = text;
    $('#modal-body').scrollTop = 0;
    return;
  }
  $('#toast').textContent = text;
  $('#toast').classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => $('#toast').classList.remove('show'), 4000);
}
async function api(path, { method = 'GET', body, key } = {}) {
  const session = state.token;
  const headers = {};
  if (state.token) headers.Authorization = 'Bearer ' + state.token;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (key) headers['Idempotency-Key'] = key;
  const res = await fetch('/api' + path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const payload = await res.json();
  if (session !== state.token) throw new Error('登录状态已更新，请重试');
  if (!res.ok) {
    if (res.status === 401 && path != '/auth/login') {
      logoutLocal();
    }
    throw new Error(payload.message || '请求失败');
  }
  return payload.data;
}
function modal(title, html) {
  $('#modal-title').textContent = title;
  $('#modal-body').innerHTML = html;
  $('#modal-body').scrollTop = 0;
  if (!$('#modal').open) $('#modal').showModal();
}
function closeModal() {
  $('#modal').close();
}
function logoutLocal() {
  Object.assign(state, {
    number: 1,
    userQuery: '',
    query: '',
    category: '',
    kind: '',
    course: '',
    status: '',
    orderQuery: '',
    period: 90,
  });
  $('#content').replaceChildren();
  $('#modal-body').replaceChildren();
  state.token = null;
  state.user = null;
  sessionStorage.removeItem('sx_token');
  document.title = '书循 · 校园借阅';
  window.scrollTo(0, 0);
  $('#app').classList.add('hidden');
  $('#login-screen').classList.remove('hidden');
  closeModal();
}
function staff() {
  return state.user?.role !== 'STUDENT';
}
function badge(status) {
  return `<span class="pill ${e(status)}">${e(statuses[status] || status)}</span>`;
}
function fmt(value) {
  return value ? e(value.replace('T', ' ').substring(0, 16)) : '—';
}
function empty(text) {
  return `<div class="empty">${icon('inbox')}${e(text)}</div>`;
}
function pager(data) {
  return `<div class="pager"><span>共 ${data.total} 条 · 第 ${data.page} 页</span><button data-page="${data.page - 1}" ${data.page <= 1 ? 'disabled' : ''}>上一页</button><button data-page="${data.page + 1}" ${data.page * data.size >= data.total ? 'disabled' : ''}>下一页</button></div>`;
}
function heading(title, text, action = '') {
  return `<div class="page-heading"><div><h1>${e(title)}</h1><p>${e(text)}</p></div>${action}</div>`;
}
async function init() {
  state.user = await api('/auth/me');
  $('#login-screen').classList.add('hidden');
  $('#app').classList.remove('hidden');
  $('#profile-name').textContent = state.user.displayName;
  $('#profile-role').textContent = roles[state.user.role];
  $('#avatar').textContent = [...state.user.displayName][0];
  $('#profile-name').title = state.user.displayName;
  window.scrollTo(0, 0);
  const links = [
    ['catalog', 'library-big', '馆藏发现'],
    ['reservations', 'book-open-check', staff() ? '借阅工作台' : '我的借阅'],
  ];
  if (staff()) links.push(['statistics', 'chart-column', '借阅统计']);
  if (state.user.role === 'ADMIN') links.push(['users', 'users', '用户管理'], ['logs', 'logs', '操作日志']);
  $('#navigation').innerHTML = links
    .map(
      ([p, i, t]) =>
        `<button data-nav="${p}" title="${t}">${icon(i)}<span class="nav-text">${t}</span></button>`,
    )
    .join('');
  state.page = staff() ? 'reservations' : 'catalog';
  await render();
}
async function render() {
  document.querySelectorAll('[data-nav]').forEach((b) => {
    const active = b.dataset.nav === state.page;
    b.classList.toggle('active', active);
    if (active) b.setAttribute('aria-current', 'page');
    else b.removeAttribute('aria-current');
  });
  $('#content').innerHTML = '<div class="loading">正在读取馆藏与借阅数据…</div>';
  const names = {
    catalog: '馆藏发现',
    reservations: staff() ? '借阅工作台' : '我的借阅',
    statistics: '借阅统计',
    users: '用户管理',
    logs: '操作日志',
  };
  document.title = names[state.page] + ' · 书循';
  // 每次导航绑定一个新的内容节点，较慢的旧查询无法覆盖当前页面。
  const content = $('#content').cloneNode(true);
  $('#content').replaceWith(content);
  try {
    await {
      catalog: renderCatalog,
      reservations: renderReservations,
      statistics: renderStatistics,
      users: renderUsers,
      logs: renderLogs,
    }[state.page](content);
    // 小屏把数据表转换为逐条排列的记录，保留每一列的含义。
    content.querySelectorAll('table.orders, table.records').forEach((table) => {
      const headers = Array.from(table.querySelectorAll('th'), (th) => th.textContent);
      table
        .querySelectorAll('tbody tr')
        .forEach((row) => Array.from(row.cells).forEach((cell, i) => (cell.dataset.label = headers[i])));
    });
  } catch (err) {
    if (content.isConnected) {
      content.innerHTML = empty(err.message);
      toast(err.message);
    }
  }
}
// 预置馆藏的封面与书目 ID 一一对应。新增书目使用稳定的通用插画。
const coverSubtitles = [
  'Artificial Intelligence',
  'Campus Reading Guide',
  'Discrete Mathematics',
  'Information Security',
  'Python Programming',
  'Engineering Drawing',
  'Philosophy',
  'English Reading',
  'Natural Science',
  'Economics',
  'Advanced Mathematics',
  'Design and Color',
  'Chinese History',
  'Modern Literature',
  'Operating Systems',
  'Software Engineering',
  'Computer Networks',
  'Data Structures',
  'Database Systems',
  'Web Development',
];
const lightCovers = new Set([1, 4, 7, 8, 10, 11, 12, 15, 17, 21, 22]);
function bookCover(id, title) {
  const index = id >= 1 && id <= 20 ? 20 - id : 20 + ((Number(id) || 0) % 4);
  const large = [...title].length > 7;
  return `<span aria-hidden="true" class="book-cover ${lightCovers.has(index) ? 'light' : ''} ${large ? 'long' : ''}" style="background-image:url('/assets/cover-${index}.webp')">
    <b>${e(title).replace(/（([^（）]{1,6})）$/, '<br>（$1）')}</b><small>${coverSubtitles[index] || 'Shuxun Library'}</small></span>`;
}
function bookCard(b) {
  const available = b.enabled && b.availableCopies > 0;
  const stock = !b.enabled
    ? '已下架'
    : available
      ? `可借 ${b.availableCopies} / ${b.totalCopies} 册`
      : '暂无可借副本';
  return `<button class="book-card" data-book="${b.id}" title="查看《${e(b.title)}》">
     <span class="cover-wrap">${bookCover(b.id, b.title)}</span>
     <span class="book-info">
       <strong>${e(b.title)}</strong>
       <span class="metadata">${e(b.categoryName)}<i></i>${b.kind === 'TEXTBOOK' ? '教材' : '图书'}</span>
       <span class="list-extra">${e(b.author)} · ${e(b.publisher)} · ${e(b.edition)}</span>
     </span>
     <span class="book-footer"><span class="stock ${available ? '' : 'unavailable'}">${stock}</span><span class="book-link">${available && !staff() ? '预约' : '详情'}${icon('arrow-right')}</span></span>
   </button>`;
}
function filterOptions(rows, value) {
  return rows
    .map((c) => `<option value="${c.id}" ${String(c.id) === value ? 'selected' : ''}>${e(c.name)}</option>`)
    .join('');
}
async function renderCatalog(content) {
  const q = new URLSearchParams({ page: state.number, size: 12, q: state.query, kind: state.kind });
  if (state.category) q.set('categoryId', state.category);
  if (state.course) q.set('courseId', state.course);
  // 切换角色或重新进入馆藏时同时刷新下拉项，避免沿用旧课程、分类。
  const [data, categories, courses] = await Promise.all([
    api('/books?' + q),
    api('/categories'),
    api('/courses'),
  ]);
  if (!content.isConnected) return;
  state.categories = categories;
  state.courses = courses;
  const kinds = [
    ['', '全部馆藏'],
    ['TEXTBOOK', '课程教材'],
    ['GENERAL', '普通图书'],
  ];
  const filtered = state.query || state.category || state.course || state.kind;
  content.innerHTML =
    `
    <section class="hero">
      <h1>今天，想读点什么？</h1>
      <p>在线预约，审核通过后到馆领取。</p>
      <form id="search-books" role="search">${icon('search')}
        <input type="search" name="q" aria-label="搜索书名、作者或 ISBN" maxlength="100" placeholder="输入书名、作者或 ISBN" value="${e(state.query)}">
        <button class="primary">搜索</button>
      </form>
    </section>
    <div class="catalog-tools">
      <div class="tabs" role="group" aria-label="馆藏类型">
       ${kinds.map(([value, name]) => `<button data-kind="${value}" aria-pressed="${value === state.kind}" class="${value === state.kind ? 'active' : ''}">${name}</button>`).join('')}
      </div>
      <div class="filters">
       <select name="category" form="search-books" aria-label="分类"><option value="">全部分类</option>${filterOptions(state.categories, state.category)}</select>
       <select name="course" form="search-books" aria-label="关联课程"><option value="">全部课程</option>${filterOptions(state.courses, state.course)}</select>
       <div class="view-switch" role="group" aria-label="切换馆藏布局">
       ${[
         ['grid', 'layout-grid', '网格视图'],
         ['list', 'list', '列表视图'],
       ]
         .map(
           ([v, i, t]) =>
             `<button data-view="${v}" class="icon-btn" title="${t}" aria-label="${t}" aria-pressed="${v === state.view}">${icon(i)}</button>`,
         )
         .join('')}
       </div>
      </div>
    </div>
    <div class="catalog-summary">
    <div class="results" role="status"><span>${state.query ? '“' + e(state.query) + '” · ' : ''}共 ${data.total} 种书目</span>
    ${filtered ? `<button class="link" id="clear-books">${icon('rotate-ccw')}清空筛选</button>` : ''}</div>
    ${
      staff()
        ? `<div class="management-tools">
      ${state.user.role === 'ADMIN' ? '<button id="manage-categories">分类管理</button>' : ''}
      <button id="manage-courses">${icon('graduation-cap')}课程管理</button>
      <button class="primary" id="add-book">${icon('plus')}新增书目</button>
    </div>`
        : ''
    }
    </div>` +
    (data.records.length
      ? `<div class="book-grid ${state.view === 'list' ? 'as-list' : ''}">${data.records.map(bookCard).join('')}</div>`
      : empty('没有找到匹配的图书，请调整筛选条件。')) +
    pager(data);
  const search = $('#search-books');
  search.onsubmit = (ev) => {
    ev.preventDefault();
    const form = new FormData(search);
    state.query = form.get('q').trim();
    state.category = form.get('category');
    state.course = form.get('course');
    state.number = 1;
    render();
  };
  content.querySelectorAll('.filters select').forEach((s) => (s.onchange = () => search.requestSubmit()));
  content.querySelectorAll('[data-kind]').forEach(
    (b) =>
      (b.onclick = () => {
        state.kind = b.dataset.kind;
        search.requestSubmit();
      }),
  );
  content.querySelectorAll('[data-view]').forEach(
    (b) =>
      (b.onclick = () => {
        state.view = b.dataset.view;
        content
          .querySelectorAll('[data-view]')
          .forEach((x) => x.setAttribute('aria-pressed', String(x === b)));
        $('.book-grid')?.classList.toggle('as-list', state.view === 'list');
      }),
  );
  if ($('#clear-books'))
    $('#clear-books').onclick = () => {
      Object.assign(state, { query: '', category: '', course: '', kind: '', number: 1 });
      render();
    };
  if ($('#add-book')) $('#add-book').onclick = () => bookForm();
  if ($('#manage-categories')) $('#manage-categories').onclick = categoryManager;
  if ($('#manage-courses')) $('#manage-courses').onclick = () => courseManager(state.course);
}
async function bookDetail(id) {
  const [b, copies] = await Promise.all([api('/books/' + id), api('/books/' + id + '/copies')]);
  modal(
    b.title,
    `<div class="book-intro"><div class="cover-wrap">${bookCover(b.id, b.title)}</div><div><p class="muted">${e(b.author)} · ${e(b.publisher)} · ${e(b.edition)}</p><div class="detail-grid"><div><span>馆藏类型</span>${b.kind === 'TEXTBOOK' ? '课程教材' : '普通图书'}</div><div><span>ISBN / 模拟书目标识</span>${e(b.isbn)}</div><div><span>可借数量</span>${b.availableCopies} / ${b.totalCopies} 册</div><div><span>书目定价</span>¥${Number(b.price).toFixed(2)}</div></div></div></div><p class="notice">${e(b.description || '在线提交借阅申请，审核通过后在规定时间内到馆领取。')}</p><h3>馆藏位置</h3><div class="table-wrap"><table><thead><tr><th>条码</th><th>位置</th><th>状态</th></tr></thead><tbody>${copies.map((c) => `<tr><td>${e(c.barcode)}</td><td>${e(c.location)}</td><td>${e({ AVAILABLE: '可借', RESERVED: '已保留', ON_LOAN: '已借出', REPAIR: '维修中', LOST: '遗失', RETIRED: '已报废' }[c.status])}${staff() && c.status === 'REPAIR' ? ` <button data-repair="${c.id}">维修完成</button>` : staff() && c.status === 'AVAILABLE' ? ` <button class="retire" data-retire="${c.id}">报废</button>` : ''}</td></tr>`).join('')}</tbody></table></div>${staff() ? `<div class="form-actions"><button id="edit-book">编辑书目</button><button id="toggle-book">${b.enabled ? '下架书目' : '重新上架'}</button><button id="add-copy" class="primary">登记新副本</button></div>` : `<form id="reserve-form"><label style="margin-top:20px">预约备注（选填）<textarea name="note" maxlength="300" placeholder="例如，希望用于本学期课程学习"></textarea></label><div class="form-actions"><button class="primary" ${!b.enabled ? 'disabled' : ''}>提交预约</button></div></form><p class="small muted">提交后等待审核，审核通过才会为你保留具体副本。</p>`}`,
  );
  if ($('#reserve-form')) {
    const key = crypto.randomUUID();
    $('#reserve-form').onsubmit = async (ev) => {
      ev.preventDefault();
      await formTask(ev.target, async () => {
        await api('/reservations', {
          method: 'POST',
          key,
          body: { bookId: id, note: new FormData(ev.target).get('note') },
        });
        closeModal();
        toast('预约已提交，请在“我的借阅”查看进度。');
        state.status = 'PENDING';
        state.orderQuery = '';
        state.number = 1;
        window.scrollTo(0, 0);
        state.page = 'reservations';
        await render();
      });
    };
  }
  if ($('#edit-book')) $('#edit-book').onclick = () => bookForm(b);
  document.querySelectorAll('[data-retire]').forEach((button) => {
    const copy = copies.find((c) => c.id === Number(button.dataset.retire));
    button.onclick = () =>
      reasonDialog(
        '确认报废副本',
        `《${b.title}》 · ${copy.barcode} · ${copy.location}。报废后该册永久退出流通，无法撤销。确认要继续吗？`,
        async () => {
          await api('/copies/' + copy.id + '/retire', { method: 'POST' });
          await render();
        },
      );
  });
  if ($('#toggle-book'))
    $('#toggle-book').onclick = () =>
      reasonDialog(
        '书目上架管理',
        b.enabled ? '下架后停止接受新预约，已审核的借阅继续履行。' : '上架后学生可以申请借阅。',
        async () => {
          await api('/books/' + id + '/availability', { method: 'PATCH', body: { enabled: !b.enabled } });
          await render();
        },
      );
  if ($('#add-copy'))
    $('#add-copy').onclick = () => {
      modal(
        '登记馆藏副本',
        `<form id="copy-form"><label>唯一馆藏条码<input name="barcode" required maxlength="40"></label><label>馆藏位置<input name="location" required maxlength="80" placeholder="主馆 2 层 / 03 架"></label><button class="primary wide">保存副本</button></form>`,
      );
      $('#copy-form').onsubmit = (ev) => {
        ev.preventDefault();
        formTask(ev.target, async () => {
          await api('/books/' + id + '/copies', {
            method: 'POST',
            body: Object.fromEntries(new FormData(ev.target)),
          });
          closeModal();
          toast('副本已登记');
          render();
        });
      };
    };
}
function reservationNumber(id) {
  return 'SX-' + String(id).padStart(6, '0');
}

function rowAction(row) {
  if (!staff()) return '';
  const actions = {
    PENDING: ['approval', '审核'],
    READY: ['checkout', '借出'],
    BORROWED: ['return', '归还'],
    RETURNED: ['archive', '归档'],
    LOST_PENDING: ['archive', '归档'],
  };
  const action = actions[row.status];
  if (!action) return '';
  if (action[0] === 'archive' && row.openIncidents) return '';
  return `<button data-action="${action[0]}" data-id="${row.id}">${action[1]}</button>`;
}

function reservationRow(r) {
  const deadline = r.status === 'READY' ? r.pickupDeadline : r.dueAt;
  return `<tr>
  <td><div class="order-title"><span class="cover-wrap">${bookCover(r.bookId, r.title)}</span><span><b>${e(r.title)}</b><span class="sub">${reservationNumber(r.id)} · ${fmt(r.createdAt)}</span></span></div></td>
  ${staff() ? `<td>${e(r.displayName)}</td>` : ''}
  <td>${badge(r.status)} ${r.overdue ? '<span class="pill EXPIRED">已逾期</span>' : ''}
  ${r.openIncidents ? `<span class="sub attention">${r.openIncidents} 项异常待处理</span>` : ''}</td>
  <td class="deadline ${r.overdue ? 'attention' : ''}">${fmt(deadline)}${r.barcode ? `<span class="sub">${e(r.barcode)}</span>` : ''}</td>
  <td class="actions"><button data-detail="${r.id}">${r.openIncidents && staff() ? '处理异常' : '查看'}</button>${rowAction(r)}</td>
 </tr>`;
}

async function renderReservations(content) {
  const params = new URLSearchParams({ page: state.number, size: 12, q: state.orderQuery });
  if (state.status === 'OVERDUE') params.set('overdue', 'true');
  else if (state.status === 'OPEN') params.set('unresolved', 'true');
  else if (state.status) params.set('status', state.status);
  const [data, s] = await Promise.all([api('/reservations?' + params), api('/reservations/summary')]);
  if (!content.isConnected) return;
  if (!data.records.length && data.total && state.number > 1) {
    state.number = Math.ceil(data.total / data.size);
    return render();
  }
  const queueIcons = {
    PENDING: 'clock',
    READY: 'book-check',
    BORROWED: 'book-open',
    OVERDUE: 'calendar-clock',
    OPEN: 'triangle-alert',
  };
  const queues = [
    ['PENDING', '待审核', s.pending],
    ['READY', '待领取', s.ready],
    ['BORROWED', '借阅中', s.borrowed],
    ['OVERDUE', '已逾期', s.overdue],
    ['OPEN', '异常待处理', s.unresolved],
  ];
  const tabs = [
    ['', '全部记录'],
    ['RETURNED', '已归还'],
    ['LOST_PENDING', '遗失待处理'],
    ['ARCHIVED', '已归档'],
    ['REJECTED', '已驳回'],
    ['CANCELLED', '已取消'],
    ['EXPIRED', '已失效'],
  ];
  content.innerHTML =
    heading(
      staff() ? '借阅工作台' : '我的借阅',
      staff() ? '按待办类型筛选借阅单，或输入实物条码查找记录。' : '审核通过后，请在取书截止时间前到馆领取。',
      `<button data-refresh>${icon('refresh-cw')}刷新记录</button>`,
    ) +
    `<div class="queue-grid">${queues.map(([key, label, count]) => `<button data-status="${key}" aria-pressed="${key === state.status}"><span class="metric-icon">${icon(queueIcons[key])}</span><span>${label}</span><strong>${count}</strong></button>`).join('')}</div>
 <div class="panel order-panel">
<form id="order-search" class="toolbar"><div class="input-wrap">${icon('search')}<input aria-label="查找借阅记录" name="q" maxlength="100" placeholder="书名、单号、条码${staff() ? '或姓名' : ''}" value="${e(state.orderQuery)}"></div><button class="primary">查询</button><button type="button" id="reset-orders">重置</button></form>
 <div class="tabs">${tabs.map(([s, t]) => `<button data-status="${s}" aria-pressed="${state.status === s}" class="${state.status === s ? 'active' : ''}">${t}</button>`).join('')}</div>
 ` +
    (data.records.length
      ? `<table class="orders"><thead><tr><th>预约单 / 书目</th>${staff() ? '<th>申请人</th>' : ''}<th>当前状态</th><th>取书 / 应还时间</th><th>操作</th></tr></thead><tbody>${data.records.map(reservationRow).join('')}</tbody></table>`
      : empty('没有匹配的借阅单。')) +
    pager(data) +
    '</div>';
  $('#order-search').onsubmit = (ev) => {
    ev.preventDefault();
    state.orderQuery = new FormData(ev.target).get('q').trim();
    state.number = 1;
    render();
  };
  $('#reset-orders').onclick = () => {
    state.orderQuery = '';
    state.status = '';
    state.number = 1;
    render();
  };
}

function trendBuckets(trend, start, days) {
  // 长区间按连续日期分段求和，保留没有借阅记录的日期。
  const counts = new Map(trend.map((row) => [String(row.day).slice(0, 10), Number(row.count)]));
  const step = days === 7 ? 1 : days === 30 ? 3 : 7;
  const buckets = [];
  for (let i = 0; i < days; i++) {
    const date = new Date(start.getTime() + i * 86400000).toISOString().slice(0, 10);
    if (i % step === 0) buckets.push({ first: date, count: 0 });
    const bucket = buckets.at(-1);
    bucket.last = date;
    bucket.count += counts.get(date) || 0;
  }
  return buckets;
}

async function renderStatistics(content) {
  const days = state.period;
  const end = new Date(Date.now() + 8 * 3600000);
  const start = new Date(end.getTime() - (days - 1) * 86400000);
  const from = start.toISOString().slice(0, 10),
    to = end.toISOString().slice(0, 10);
  const params = new URLSearchParams({ start: from, end: to });
  const [o, t, p, turn] = await Promise.all([
    api('/statistics/overview'),
    api('/statistics/trend?' + params),
    api('/statistics/popular?' + params),
    api('/statistics/turnover?' + params),
  ]);
  if (!content.isConnected) return;
  const buckets = trendBuckets(t, start, days);
  const max = Math.max(1, ...buckets.map((x) => x.count));
  const unit = days === 7 ? '每日' : days === 30 ? '每 3 天' : '每 7 天';
  const metrics = [
    ['馆藏书目', o.books, '种书目'],
    ['当前可借', o.availableCopies, '册实物副本'],
    ['正在借阅', o.onLoan, '笔借阅'],
    ['当前逾期', o.overdue, '笔逾期未还'],
  ];
  const controls = `<div class="period">${[7, 30, 90].map((n) => `<button data-period="${n}" aria-pressed="${n === days}">近 ${n} 天</button>`).join('')}</div>`;
  const kinds = { TEXTBOOK: '课程教材', GENERAL: '普通图书' };
  content.innerHTML =
    heading('借阅统计', `${from} 至 ${to} · 在馆数量与借阅状态取当前值`, controls) +
    `<div class="stats-grid">${metrics.map(([label, v, desc], i) => `<div class="stat"><span class="metric-icon">${icon(['library-big', 'book-check', 'book-open', 'calendar-clock'][i])}</span><span>${label}</span><strong>${v}</strong><small>${desc}</small></div>`).join('')}</div>
 <div class="panel turnover"><div class="section-title"><h3>借阅周转率</h3><span>近 ${days} 天 · 次 / 册</span></div>
 <div class="turn-grid"><div class="turn-main"><span>全馆</span><strong>${turn.turnover ?? '—'}</strong><small>${turn.borrowCount} 次借出 ÷ ${turn.currentCirculatingCopies} 册有效馆藏</small></div>
 <table><thead><tr><th>馆藏类型</th><th>借出次数</th><th>有效册数</th><th>周转率</th></tr></thead><tbody>
 ${turn.byKind.map((row) => `<tr><td>${kinds[row.kind]}</td><td>${row.borrowCount}</td><td>${row.currentCirculatingCopies}</td><td><b>${row.turnover ?? '—'}</b></td></tr>`).join('')}</tbody></table></div>
 <p class="small muted">${e(turn.definition)}</p></div>
 <div class="two-column"><div class="panel"><div class="section-title"><h3>借出趋势</h3><span>${unit}汇总 · 次</span></div>
 <div class="chart">${buckets.map((d) => `<div class="bar" style="height:${Math.max(1, (d.count / max) * 85)}%" title="${d.first} 至 ${d.last}，借出 ${d.count} 次" data-label="${d.first.slice(5)}" data-value="${d.count}"></div>`).join('')}</div>
 <p class="small muted trend-note">横轴标注每段的起始日期，末段统计至 ${to}。</p></div>
 <div class="panel popular"><h3>本期热门书目</h3>${p.length ? `<table><tbody>${p.map((b, i) => `<tr><td><span class="muted">${String(i + 1).padStart(2, '0')}</span>　${e(b.title)}</td><td>${b.borrowCount} 次</td></tr>`).join('')}</tbody></table>` : empty('本期暂无借出记录')}</div></div>`;
}

async function renderLogs(content) {
  const data = await api('/admin/operation-logs?page=' + state.number + '&size=12');
  const targets = {
    user: '用户',
    reservation: '预约单',
    book: '书目',
    copy: '副本',
    course: '课程',
    category: '分类',
    incident: '异常记录',
  };
  content.innerHTML =
    heading(
      '操作日志',
      '按操作时间倒序查看借阅流转、权限与馆藏变更。',
      `<button data-refresh>${icon('refresh-cw')}刷新记录</button>`,
    ) +
    `<div class="panel"><table class="records"><thead><tr><th>时间</th><th>操作人</th><th>操作对象</th><th>操作内容</th></tr></thead><tbody>
 ${data.records
   .map(
     (l) => `<tr><td>${fmt(l.createdAt)}</td><td>${l.operatorId ? '#' + l.operatorId : '系统'}</td>
 <td>${l.targetType === 'reservation' ? `<button data-detail="${l.targetId}">${reservationNumber(l.targetId)}</button>` : e(targets[l.targetType] || l.targetType) + ' #' + l.targetId}</td>
 <td class="log-remark">${e(l.remark)}<span class="sub">${e(l.action)}</span></td></tr>`,
   )
   .join('')}</tbody></table></div>` +
    pager(data);
}
async function reservationDetail(id) {
  const d = await api('/reservations/' + id),
    r = d.reservation;
  modal(
    '借阅详情 · ' + reservationNumber(id),
    `<div class="section-title"><h3>${e(r.title)}</h3>${badge(r.status)}</div><div class="detail-grid"><div><span>申请人</span>${e(r.displayName)}</div><div><span>实物条码</span>${e(r.barcode || '审核后分配')}</div><div><span>馆藏位置</span>${e(r.location || '待分配')}</div><div><span>实际借出</span>${fmt(r.borrowedAt)}</div><div><span>取书截止</span>${fmt(r.pickupDeadline)}</div><div><span>应还时间</span>${fmt(r.dueAt)}</div>${r.returnedAt ? `<div><span>实际归还</span>${fmt(r.returnedAt)}</div>` : ''}</div>${r.note ? `<p class="notice">预约备注：${e(r.note)}</p>` : ''}<h3 style="margin-top:24px">流程时间线</h3><ol class="timeline">${d.timeline.map((l) => `<li><b>${e(statuses[l.toStatus])}</b><small>${fmt(l.createdAt)} · ${l.operatorId ? '操作人 #' + l.operatorId : '系统自动处理'}</small><p>${e(l.remark)}</p></li>`).join('')}</ol>${d.incidents.length ? '<h3>异常处理记录</h3>' + d.incidents.map((x) => `<div class="incident"><b>${e({ OVERDUE: '逾期处罚', LOST: '遗失赔偿', DAMAGE: '损坏赔偿' }[x.type])}</b> · ¥${Number(x.amount).toFixed(2)}（模拟）<p>${e(x.reason)}</p><span>${x.status === 'OPEN' ? '待处理' : '已处理：' + e(x.resolution)}</span>${x.status === 'OPEN' && staff() ? ` <button data-resolve="${x.id}">登记处理结果</button>` : ''}</div>`).join('') : ''}<div class="form-actions">${['PENDING', 'READY'].includes(r.status) ? `<button data-action="cancellation" data-id="${id}">取消预约</button>` : ''}${r.status === 'PENDING' && staff() ? `<button data-action="rejection" data-id="${id}">驳回</button><button class="primary" data-action="approval" data-id="${id}">审核通过</button>` : ''}${r.status === 'BORROWED' ? `<button id="report-incident">登记遗失 / 损坏</button>` : ''}</div>`,
  );
  if ($('#report-incident'))
    $('#report-incident').onclick = () => {
      modal(
        '登记借阅异常',
        `<form id="incident-form"><label>异常类型<select name="type"><option value="LOST">遗失</option><option value="DAMAGE">损坏</option></select></label><label>说明<textarea name="reason" required maxlength="300"></textarea></label><p class="notice">遗失登记后将停止正常归还流程，副本不会恢复为可借。损坏图书归还后进入维修。</p><button class="primary wide">确认登记</button></form>`,
      );
      $('#incident-form').onsubmit = (ev) => {
        ev.preventDefault();
        formTask(ev.target, async () => {
          await api('/reservations/' + id + '/incidents', {
            method: 'POST',
            body: Object.fromEntries(new FormData(ev.target)),
          });
          closeModal();
          toast('异常已登记');
          render();
        });
      };
    };
}
function reasonDialog(title, text, action, requireRemark = false) {
  modal(
    title,
    `<p>${e(text)}</p><form id="confirm-form">${requireRemark ? '<label>处理说明<textarea name="remark" required maxlength="300"></textarea></label>' : ''}<div class="form-actions"><button type="button" id="cancel-modal">取消</button><button class="primary">确认</button></div></form>`,
  );
  $('#cancel-modal').onclick = closeModal;
  $('#confirm-form').onsubmit = (ev) => {
    ev.preventDefault();
    formTask(ev.target, async () => {
      await action(new FormData(ev.target).get('remark'));
      closeModal();
      toast('操作已完成');
    });
  };
}
async function performAction(id, action) {
  const names = {
    approval: '审核通过',
    checkout: '确认借出',
    return: '确认归还',
    archive: '归档',
    cancellation: '取消预约',
    rejection: '驳回预约',
  };
  const descriptions = {
    approval: '系统将检查库存并为申请人保留一本实物副本。',
    checkout: '请确认已核验领取人，并将实物图书交给对方。',
    return: '请确认已收到实物并验收。如有损坏，请先在详情中登记异常。',
    archive: '确认该笔借阅手续及异常处理已完成。',
    cancellation: '取消后释放已经保留的副本。',
    rejection: '请填写驳回原因，申请人可在时间线查看。',
  };
  const { reservation: r } = await api('/reservations/' + id);
  const confirmation = [reservationNumber(id), r.displayName, '《' + r.title + '》', r.barcode]
    .filter(Boolean)
    .join(' · ');
  reasonDialog(
    names[action],
    confirmation + '。' + descriptions[action],
    async (remark) => {
      await api('/reservations/' + id + '/' + action, {
        method: 'POST',
        body: ['cancellation', 'rejection'].includes(action) ? { remark } : undefined,
      });
      await render();
    },
    ['cancellation', 'rejection'].includes(action),
  );
}
async function renderUsers(content) {
  const data = await api(
    '/admin/users?' + new URLSearchParams({ page: state.number, size: 12, q: state.userQuery }),
  );
  content.innerHTML =
    heading('用户管理', '调整用户角色或停用账号。权限变更后，用户需要重新登录。') +
    `<div class="panel">
    <form class="toolbar" id="user-search"><div class="input-wrap">${icon('search')}<input name="q" aria-label="按账号查找用户" type="search" maxlength="100" placeholder="按账号查找用户" value="${e(state.userQuery)}"></div><button class="primary">查询</button><button type="button" id="reset-users">重置</button></form>
    ${data.total ? '' : '<p class="library-hint users-empty">没有找到该账号，请重新查询。</p>'}
    <table class="records"><thead><tr><th>用户</th><th>账号</th><th>角色</th><th>状态</th><th>操作</th></tr></thead><tbody>${data.records.map((u) => `<tr><td>${e(u.displayName)}</td><td>${e(u.username)}</td><td>${roles[u.role]}</td><td><span class="pill ${u.enabled ? 'READY' : 'EXPIRED'}">${u.enabled ? '正常' : '已停用'}</span></td><td>${u.id === state.user.id ? '<span class="muted">当前账号</span>' : `<button data-user="${u.id}" data-role="${u.role}" data-enabled="${u.enabled}">修改权限</button>`}</td></tr>`).join('')}</tbody></table></div>` +
    pager(data);
  const form = content.querySelector('#user-search');
  form.onsubmit = (ev) => {
    ev.preventDefault();
    state.userQuery = new FormData(form).get('q').trim();
    state.number = 1;
    render();
  };
  content.querySelector('#reset-users').onclick = () => {
    state.userQuery = '';
    state.number = 1;
    render();
  };
}
function editUser(id, role, enabled) {
  modal(
    '修改账号权限',
    `<form id="access-form"><label>角色<select name="role">${Object.entries(roles)
      .map(([v, t]) => `<option value="${v}" ${v === role ? 'selected' : ''}>${t}</option>`)
      .join(
        '',
      )}</select></label><label>账号状态<select name="enabled"><option value="true" ${enabled ? 'selected' : ''}>正常</option><option value="false" ${!enabled ? 'selected' : ''}>停用</option></select></label><p class="notice">保存后该用户的旧登录凭证会失效。有未完成借阅时不能切换角色。</p><button class="primary wide">保存</button></form>`,
  );
  $('#access-form').onsubmit = (ev) => {
    ev.preventDefault();
    formTask(ev.target, async () => {
      const f = new FormData(ev.target);
      await api('/admin/users/' + id + '/access', {
        method: 'PATCH',
        body: { role: f.get('role'), enabled: f.get('enabled') === 'true' },
      });
      closeModal();
      render();
      toast('账号权限已更新');
    });
  };
}
function bookForm(book = null) {
  modal(
    book ? '编辑书目' : '新增馆藏书目',
    `<form id="book-form"><div class="form-grid">${[
      ['title', '书名'],
      ['isbn', 'ISBN / 唯一标识'],
      ['author', '作者'],
      ['publisher', '出版社'],
      ['edition', '版次'],
    ]
      .map(
        ([n, t]) =>
          `<label>${t}<input name="${n}" required maxlength="${n === 'isbn' ? 20 : n === 'title' ? 150 : n === 'edition' ? 40 : 80}"></label>`,
      )
      .join(
        '',
      )}<label>定价<input type="number" name="price" min="0" max="99999.99" step="0.01" required></label><label>分类<select name="categoryId">${state.categories.map((c) => `<option value="${c.id}">${e(c.name)}</option>`).join('')}</select></label><label>类型<select name="kind"><option value="TEXTBOOK">课程教材</option><option value="GENERAL">普通图书</option></select></label></div><label>简介<textarea name="description" maxlength="1000"></textarea></label><button class="primary wide">${book ? '保存修改' : '创建书目'}</button></form>`,
  );
  const form = $('#book-form');
  if (book) {
    // 只回填可编辑的字段，类型、分类、版次和简介都沿用原值。
    for (const field of form.elements) {
      if (field.name) field.value = book[field.name] ?? '';
    }
  }
  form.onsubmit = (ev) => {
    ev.preventDefault();
    formTask(ev.target, async () => {
      const d = Object.fromEntries(new FormData(ev.target));
      d.categoryId = Number(d.categoryId);
      d.price = Number(d.price);
      await api(book ? '/books/' + book.id : '/books', { method: book ? 'PUT' : 'POST', body: d });
      closeModal();
      if (!book) Object.assign(state, { number: 1, query: '', category: '', kind: '', course: '' });
      await render();
      toast(book ? '书目信息已更新' : '书目已创建，请进入详情登记副本');
    });
  };
}
async function formTask(form, fn) {
  const buttons = [...form.querySelectorAll('button')];
  buttons.forEach((b) => (b.disabled = true));
  try {
    await fn();
  } catch (err) {
    toast(err.message);
  } finally {
    buttons.forEach((b) => (b.disabled = false));
  }
}
function updateAccount() {
  document.querySelectorAll('[data-account]').forEach((button) => {
    button.setAttribute('aria-pressed', String($('#username').value === button.dataset.account));
  });
  $('#login-error').textContent = '';
}
function showPassword(visible) {
  $('#password').type = visible ? 'text' : 'password';
  $('#show-password').innerHTML = icon(visible ? 'eye-off' : 'eye');
  $('#show-password').setAttribute('aria-label', visible ? '隐藏密码' : '显示密码');
}
$('#show-password').onclick = () => showPassword($('#password').type === 'password');
$('#username').oninput = updateAccount;
$('#login-form').onsubmit = async (ev) => {
  ev.preventDefault();
  $('#login-error').textContent = '';
  await formTask(ev.target, async () => {
    try {
      const d = await api('/auth/login', {
        method: 'POST',
        body: { username: $('#username').value, password: $('#password').value },
      });
      state.token = d.token;
      sessionStorage.setItem('sx_token', state.token);
      $('#password').value = '';
      showPassword(false);
      await init();
    } catch (err) {
      $('#login-error').textContent = err.message;
    }
  });
};
$('#modal-close').onclick = closeModal;
$('#modal').addEventListener('click', (ev) => {
  if (ev.target === $('#modal')) closeModal();
});
$('#logout').onclick = async () => {
  try {
    await api('/auth/logout', { method: 'POST' });
  } finally {
    logoutLocal();
  }
};
$('#rules-open').onclick = async () => {
  try {
    const r = await api('/rules');
    modal(
      '借阅规则与帮助',
      `<h3>预约后，什么时候能拿到书？</h3><p>提交预约后由馆员审核。通过后系统保留一本具体副本，请在 ${r.pickupHours} 小时内到馆领取，超时自动释放。</p><h3>可以借多久？</h3><p>实际领取后可借 ${r.borrowDays} 天，每人最多 ${r.maxActive} 笔有效预约或借阅。</p><h3>逾期或丢失怎么办？</h3><p>逾期按每天 ¥${r.overdueDailyFee} 模拟计费，不足一天按一天计算。有逾期未还图书时暂停预约和领取。遗失按书目定价、损坏按定价的20%登记模拟赔偿。</p><div class="notice">所有处罚和赔偿仅用于教学流程演示，不涉及真实支付。</div>`,
    );
  } catch (err) {
    toast(err.message);
  }
};
$('#register-open').onclick = () => {
  modal(
    '注册学生账号',
    `<form id="register-form"><label>账号<input name="username" required pattern="[A-Za-z0-9_]{4,32}" placeholder="4—32位字母、数字或下划线"></label><label>显示名称<input name="displayName" required maxlength="40" placeholder="请使用模拟昵称"></label><label>密码<input name="password" type="password" required minlength="10" maxlength="64" autocomplete="new-password"></label><button class="primary wide">创建学生账号</button></form>`,
  );
  $('#register-form').onsubmit = (ev) => {
    ev.preventDefault();
    formTask(ev.target, async () => {
      const d = Object.fromEntries(new FormData(ev.target));
      await api('/auth/register', { method: 'POST', body: d });
      $('#username').value = d.username;
      $('#password').value = '';
      showPassword(false);
      updateAccount();
      closeModal();
      toast('注册成功，请使用新账号登录');
    });
  };
};
document.addEventListener('click', async (ev) => {
  const b = ev.target.closest('button');
  if (!b || b.disabled) return;
  try {
    if (b.dataset.account) {
      $('#username').value = b.dataset.account;
      updateAccount();
      $('#password').focus();
    }
    if (b.hasAttribute('data-refresh')) await render();
    if (b.dataset.period) {
      state.period = Number(b.dataset.period);
      await render();
    }
    if (b.dataset.repair)
      reasonDialog('确认维修完成', '确认已验收该副本，完成后恢复可借。', async () => {
        await api('/copies/' + b.dataset.repair + '/repair-completion', { method: 'POST' });
        await render();
      });
    if (b.dataset.nav) {
      window.scrollTo(0, 0);
      state.page = b.dataset.nav;
      state.number = 1;
      await render();
    }
    if (b.dataset.page) {
      window.scrollTo(0, 0);
      state.number = Number(b.dataset.page);
      await render();
    }
    if (b.hasAttribute('data-status')) {
      state.status = state.status === b.dataset.status ? '' : b.dataset.status;
      state.number = 1;
      await render();
    }
    if (b.dataset.book) await bookDetail(Number(b.dataset.book));
    if (b.dataset.detail) await reservationDetail(Number(b.dataset.detail));
    if (b.dataset.action) await performAction(Number(b.dataset.id), b.dataset.action);
    if (b.dataset.resolve)
      reasonDialog(
        '登记异常处理结果',
        '请填写处理说明。本系统仅登记模拟处罚或赔偿。',
        async (remark) => {
          await api('/incidents/' + b.dataset.resolve + '/resolution', { method: 'POST', body: { remark } });
          await render();
        },
        true,
      );
    if (b.dataset.user) editUser(Number(b.dataset.user), b.dataset.role, b.dataset.enabled === 'true');
  } catch (err) {
    toast(err.message);
  }
});
if (state.token) init().catch(() => logoutLocal());
