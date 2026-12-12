'use strict';
const $ = (s) => document.querySelector(s);
const e = (v) =>
  String(v ?? '').replace(
    /[&<>"']/g,
    (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c],
  );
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
  page: 'catalog',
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
  return `<div class="empty"><b>⌑</b>${e(text)}</div>`;
}
function pager(data) {
  return `<div class="pager"><span>共 ${data.total} 条 · 第 ${data.page} 页</span><button data-page="${data.page - 1}" ${data.page <= 1 ? 'disabled' : ''}>上一页</button><button data-page="${data.page + 1}" ${data.page * data.size >= data.total ? 'disabled' : ''}>下一页</button></div>`;
}
function heading(title, text, action = '') {
  return `<div class="page-heading"><div><h1>${e(title)}</h1><p>${e(text)}</p></div>${action}</div>`;
}
async function init() {
  state.user = await api('/auth/me');
  [state.categories, state.courses] = await Promise.all([api('/categories'), api('/courses')]);
  $('#login-screen').classList.add('hidden');
  $('#app').classList.remove('hidden');
  $('#profile-name').textContent = state.user.displayName;
  $('#profile-role').textContent = roles[state.user.role];
  $('#avatar').textContent = state.user.displayName[0];
  $('#today').textContent = new Date().toLocaleDateString('zh-CN', { month: 'long', day: 'numeric' });
  const links = [
    ['catalog', '▤', '馆藏发现'],
    ['reservations', '▱', staff() ? '借阅工作台' : '我的借阅'],
  ];
  if (staff()) links.push(['statistics', '▥', '借阅统计']);
  if (state.user.role === 'ADMIN') links.push(['users', '♙', '用户管理'], ['logs', '☷', '操作日志']);
  $('#navigation').innerHTML = links
    .map(
      ([p, i, t]) =>
        `<button data-nav="${p}" title="${t}"><span class="nav-icon">${i}</span><span class="nav-text">${t}</span></button>`,
    )
    .join('');
  state.page = staff() ? 'reservations' : 'catalog';
  await render();
}
async function render() {
  document
    .querySelectorAll('[data-nav]')
    .forEach((b) => b.classList.toggle('active', b.dataset.nav === state.page));
  $('#content').innerHTML = '<div class="loading">正在读取馆藏与借阅数据…</div>';
  const names = {
    catalog: '馆藏发现',
    reservations: staff() ? '借阅工作台' : '我的借阅',
    statistics: '借阅统计',
    users: '用户管理',
    logs: '操作日志',
  };
  $('#breadcrumb').textContent = '书循 / ' + names[state.page];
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
  } catch (err) {
    if (content.isConnected) {
      content.innerHTML = empty(err.message);
      toast(err.message);
    }
  }
}
async function renderCatalog(content) {
  const q = new URLSearchParams({ page: state.number, size: 12, q: state.query, kind: state.kind });
  if (state.category) q.set('categoryId', state.category);
  if (state.course) q.set('courseId', state.course);
  const data = await api('/books?' + q);
  if (!content.isConnected) return;
  const colors = [
    ['#e8eddf', '#6c8264', '#f5f6ed'],
    ['#eee7d8', '#bb9c6b', '#fff9ee'],
    ['#e0e9e8', '#527a77', '#f0f8f5'],
    ['#ece3dd', '#986e58', '#fff4eb'],
    ['#e4e8f0', '#697d9c', '#f6f9ff'],
  ];
  content.innerHTML =
    heading(
      '馆藏发现',
      '按课程找教材，或用书名、作者和 ISBN 检索馆藏。',
      staff() ? '<button class="primary" id="add-book">＋ 新增书目</button>' : '',
    ) +
    `<div class="hero"><div><h2>预约通过后，凭借阅单到馆取书</h2><p>提交预约 → 馆员审核并分配副本 → 到馆领取 → 按时归还</p></div><button data-nav="reservations">${staff() ? '借阅工作台' : '我的借阅'} ↗</button></div>
 <form id="search-books" class="toolbar"><input name="q" aria-label="搜索书名作者" maxlength="100" placeholder="搜索书名、作者或 ISBN…" value="${e(state.query)}"><select name="category" aria-label="分类"><option value="">全部分类</option>${state.categories.map((c) => `<option value="${c.id}" ${String(c.id) === state.category ? 'selected' : ''}>${e(c.name)}</option>`).join('')}</select><select name="kind" aria-label="图书类型"><option value="">全部类型</option><option value="TEXTBOOK" ${state.kind === 'TEXTBOOK' ? 'selected' : ''}>课程教材</option><option value="GENERAL" ${state.kind === 'GENERAL' ? 'selected' : ''}>普通图书</option></select><select name="course" aria-label="关联课程"><option value="">全部课程</option>${state.courses.map((c) => `<option value="${c.id}" ${String(c.id) === state.course ? 'selected' : ''}>${e(c.name)}</option>`).join('')}</select><button class="primary">检索</button></form>
 <div class="section-title"><h3>馆藏书架</h3><span>共找到 ${data.total} 种书目</span></div>` +
    (data.records.length
      ? `<div class="book-grid">${data.records
          .map((b) => {
            const c = colors[b.id % colors.length];
            return `<article class="book-card"><div class="cover-wrap" style="--cover-bg:${c[0]};--cover:${c[1]};--cover-fg:${c[2]}"><span class="cover-tag">${e(b.categoryName)}</span><div class="book-cover"><b>${e(b.title)}</b><small>SHUXUN · CAMPUS EDITION</small></div></div><div class="book-info"><h3 title="${e(b.title)}">${e(b.title)}</h3><p>${e(b.author)} · ${e(b.edition)}</p><div class="book-footer"><span>${!b.enabled ? '已下架' : b.availableCopies ? '● 可借 ' + b.availableCopies + ' / ' + b.totalCopies + ' 册' : '○ 暂无可借副本'}</span><button data-book="${b.id}">查看详情 ↗</button></div></div></article>`;
          })
          .join('')}</div>`
      : empty('没有找到匹配的图书，请调整筛选条件。')) +
    pager(data);
  $('#search-books').onsubmit = (ev) => {
    ev.preventDefault();
    const f = new FormData(ev.target);
    state.query = f.get('q');
    state.category = f.get('category');
    state.kind = f.get('kind');
    state.course = f.get('course');
    state.number = 1;
    render();
  };
  if ($('#add-book')) $('#add-book').onclick = addBook;
}
async function bookDetail(id) {
  const [b, copies] = await Promise.all([api('/books/' + id), api('/books/' + id + '/copies')]);
  modal(
    b.title,
    `<p class="muted">${e(b.author)} / ${e(b.publisher)} / ${e(b.edition)}</p><div class="detail-grid"><div><span>馆藏类型</span>${b.kind === 'TEXTBOOK' ? '课程教材' : '普通图书'}</div><div><span>ISBN / 模拟书目标识</span>${e(b.isbn)}</div><div><span>可借数量</span>${b.availableCopies} / ${b.totalCopies} 册</div><div><span>书目定价</span>¥${Number(b.price).toFixed(2)}</div></div><p class="notice">${e(b.description || '在线提交借阅申请，审核通过后在规定时间内到馆领取。')}</p><h3>馆藏位置</h3><table><thead><tr><th>条码</th><th>位置</th><th>状态</th></tr></thead><tbody>${copies.map((c) => `<tr><td>${e(c.barcode)}</td><td>${e(c.location)}</td><td>${e({ AVAILABLE: '可借', RESERVED: '已保留', ON_LOAN: '已借出', REPAIR: '维修中', LOST: '遗失', RETIRED: '已报废' }[c.status])}${staff() && c.status === 'REPAIR' ? ` <button data-repair="${c.id}">维修完成</button>` : ''}</td></tr>`).join('')}</tbody></table>${staff() ? `<div class="form-actions"><button id="toggle-book">${b.enabled ? '下架书目' : '重新上架'}</button><button id="add-copy" class="primary">登记新副本</button></div>` : `<form id="reserve-form"><label style="margin-top:20px">预约备注<textarea name="note" maxlength="300" placeholder="选填，例如：希望用于本学期课程学习"></textarea></label><div class="form-actions"><button class="primary" ${!b.enabled ? 'disabled' : ''}>提交预约</button></div></form><p class="small muted">提交后等待审核，审核通过才会为你保留具体副本。</p>`}`,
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
        state.page = 'reservations';
        await render();
      });
    };
  }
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
  <td>${e(r.title)}<span class="sub">${reservationNumber(r.id)} · ${fmt(r.createdAt)}</span></td>
  ${staff() ? `<td>${e(r.displayName)}</td>` : ''}
  <td>${badge(r.status)} ${r.overdue ? '<span class="pill EXPIRED">已逾期</span>' : ''}
  ${r.openIncidents ? `<span class="sub attention">${r.openIncidents} 项异常待处理</span>` : ''}</td>
  <td>${fmt(deadline)}${r.barcode ? `<span class="sub">${e(r.barcode)}</span>` : ''}</td>
  <td><button data-detail="${r.id}">${r.openIncidents && staff() ? '处理异常' : '查看'}</button>${rowAction(r)}</td>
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
      '<button data-refresh>刷新记录</button>',
    ) +
    `<div class="queue-grid">${queues.map(([key, label, count]) => `<button data-status="${key}" aria-pressed="${key === state.status}"><span>${label}</span><strong>${count}</strong></button>`).join('')}</div>
 <form id="order-search" class="toolbar"><input aria-label="查找借阅记录" name="q" maxlength="100" placeholder="书名、单号、条码${staff() ? '或读者姓名' : ''}" value="${e(state.orderQuery)}"><button class="primary">查询</button><button type="button" id="reset-orders">重置</button></form>
 <div class="tabs">${tabs.map(([s, t]) => `<button data-status="${s}" class="${state.status === s ? 'active' : ''}">${t}</button>`).join('')}</div>
 <div class="panel">` +
    (data.records.length
      ? `<table><thead><tr><th>预约单 / 书目</th>${staff() ? '<th>申请人</th>' : ''}<th>当前状态</th><th>取书 / 应还时间</th><th>操作</th></tr></thead><tbody>${data.records.map(reservationRow).join('')}</tbody></table>`
      : empty('没有匹配的借阅单。')) +
    '</div>' +
    pager(data);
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
    `<div class="stats-grid">${metrics.map(([label, v, desc]) => `<div class="stat"><label>${label}</label><strong>${v}</strong><small>${desc}</small></div>`).join('')}</div>
 <div class="panel turnover"><div class="section-title"><h3>借阅周转率</h3><span>近 ${days} 天 · 次 / 册</span></div>
 <div class="turn-grid"><div class="turn-main"><span>全馆</span><strong>${turn.turnover ?? '—'}</strong><small>${turn.borrowCount} 次借出 ÷ ${turn.currentCirculatingCopies} 册有效馆藏</small></div>
 <table><thead><tr><th>馆藏类型</th><th>借出次数</th><th>有效册数</th><th>周转率</th></tr></thead><tbody>
 ${turn.byKind.map((row) => `<tr><td>${kinds[row.kind]}</td><td>${row.borrowCount}</td><td>${row.currentCirculatingCopies}</td><td><b>${row.turnover ?? '—'}</b></td></tr>`).join('')}</tbody></table></div>
 <p class="small muted">${e(turn.definition)}</p></div>
 <div class="two-column"><div class="panel"><div class="section-title"><h3>借出趋势</h3><span>${unit}汇总 · 次</span></div>
 <div class="chart">${buckets.map((d) => `<div class="bar" style="height:${Math.max(1, (d.count / max) * 85)}%" title="${d.first} 至 ${d.last}，借出 ${d.count} 次" data-label="${d.first.slice(5)}" data-value="${d.count}"></div>`).join('')}</div>
 <p class="small muted trend-note">横轴标注每段的起始日期，末段统计至 ${to}。</p></div>
 <div class="panel"><h3>本期热门书目</h3>${p.length ? `<table><tbody>${p.map((b, i) => `<tr><td><span class="muted">${String(i + 1).padStart(2, '0')}</span>　${e(b.title)}</td><td>${b.borrowCount} 次</td></tr>`).join('')}</tbody></table>` : empty('本期暂无借出记录')}</div></div>`;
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
      '<button data-refresh>刷新记录</button>',
    ) +
    `<div class="panel"><table><thead><tr><th>时间</th><th>操作人</th><th>操作对象</th><th>操作内容</th></tr></thead><tbody>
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
  const data = await api('/admin/users?page=' + state.number + '&size=12');
  content.innerHTML =
    heading('用户管理', '角色权限在后端校验，账号状态变更后旧凭证自动失效。') +
    `<div class="panel"><table><thead><tr><th>用户</th><th>账号</th><th>角色</th><th>状态</th><th>操作</th></tr></thead><tbody>${data.records.map((u) => `<tr><td>${e(u.displayName)}</td><td>${e(u.username)}</td><td>${roles[u.role]}</td><td>${u.enabled ? '正常' : '已停用'}</td><td>${u.id === state.user.id ? '<span class="muted">当前账号</span>' : `<button data-user="${u.id}" data-role="${u.role}" data-enabled="${u.enabled}">修改权限</button>`}</td></tr>`).join('')}</tbody></table></div>` +
    pager(data);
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
function addBook() {
  modal(
    '新增馆藏书目',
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
      )}<label>定价<input type="number" name="price" min="0" max="99999.99" step="0.01" required></label><label>分类<select name="categoryId">${state.categories.map((c) => `<option value="${c.id}">${e(c.name)}</option>`).join('')}</select></label><label>类型<select name="kind"><option value="TEXTBOOK">课程教材</option><option value="GENERAL">普通图书</option></select></label></div><label>简介<textarea name="description" maxlength="1000"></textarea></label><button class="primary wide">创建书目</button></form>`,
  );
  $('#book-form').onsubmit = (ev) => {
    ev.preventDefault();
    formTask(ev.target, async () => {
      const d = Object.fromEntries(new FormData(ev.target));
      d.categoryId = Number(d.categoryId);
      d.price = Number(d.price);
      await api('/books', { method: 'POST', body: d });
      closeModal();
      render();
      toast('书目已创建，请进入详情登记副本');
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
      state.page = b.dataset.nav;
      state.number = 1;
      await render();
    }
    if (b.dataset.page) {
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
