'use strict';

// 复用现有请求、弹窗和错误处理。角色按钮由页面控制，实际授权由后端拦截器完成。
function changePassword() {
  modal(
    '修改密码',
    `
    <p class="notice">当前账号 ${e(state.user.username)}。修改后所有已登录设备都需重新登录。</p>
    <form id="password-form">
      <label>原密码<input name="oldPassword" type="password" required maxlength="64" autocomplete="current-password"></label>
      <label>新密码<input name="newPassword" type="password" required minlength="10" maxlength="64" autocomplete="new-password" placeholder="10 至 64 个字符，最多 72 个 UTF-8 字节"></label>
      <label>确认新密码<input name="repeat" type="password" required minlength="10" maxlength="64" autocomplete="new-password"></label>
      <button class="primary wide">保存并重新登录</button>
    </form>`,
  );
  $('#password-form').onsubmit = (ev) => {
    ev.preventDefault();
    formTask(ev.target, async () => {
      const { oldPassword, newPassword, repeat } = Object.fromEntries(new FormData(ev.target));
      if (newPassword !== repeat) throw new Error('两次输入的新密码不一致');
      if (newPassword === oldPassword) throw new Error('新密码不能与原密码相同');
      if (new TextEncoder().encode(newPassword).length > 72)
        throw new Error('新密码超出 72 字节，请缩短后重试');
      await api('/auth/password', { method: 'PUT', body: { oldPassword, newPassword } });
      ev.target.reset();
      logoutLocal();
      $('#password').focus();
      toast('密码已修改，请用新密码登录');
    });
  };
}
$('#change-password').onclick = changePassword;
$('#modal').addEventListener('close', () => {
  const form = $('#password-form');
  if (form) form.reset();
});

function categoryManager() {
  modal(
    '分类管理',
    `
    <form id="category-form" class="library-inline">
      <label>分类名称<input name="name" required maxlength="40" placeholder="输入新分类名称"></label>
      <button type="submit" class="primary">新增分类</button>
      <button type="button" id="category-reset" hidden>取消编辑</button>
    </form>
    <p class="library-hint">已有 ${state.categories.length} 个分类。改名后，原分类下的书目将显示新名称。</p>
    <div class="library-list">${state.categories.map((c) => `<div><strong>${e(c.name)}</strong><button data-rename="${c.id}">重命名</button></div>`).join('')}</div>`,
  );
  const form = $('#category-form'),
    field = form.elements.namedItem('name');
  const save = form.querySelector('button[type=submit]'),
    reset = $('#category-reset');
  let editing = null;
  function edit(c) {
    editing = c;
    field.value = c?.name || '';
    field.placeholder = c ? '输入修改后的分类名称' : '输入新分类名称';
    save.textContent = c ? '保存名称' : '新增分类';
    reset.hidden = !c;
    $('#dialog-message')?.remove();
    field.focus();
    field.select();
    $('#modal-body').scrollTop = 0;
  }
  reset.onclick = () => edit(null);
  document.querySelectorAll('[data-rename]').forEach((b) => {
    b.onclick = () => edit(state.categories.find((c) => c.id === Number(b.dataset.rename)));
  });
  form.onsubmit = (ev) => {
    ev.preventDefault();
    formTask(form, async () => {
      const name = field.value.trim();
      if (!name) throw new Error('请填写分类名称');
      if (state.categories.some((c) => c.name === name && c.id !== editing?.id))
        throw new Error('该分类已存在');
      const id = editing?.id;
      await api(id ? '/categories/' + id : '/categories', { method: id ? 'PUT' : 'POST', body: { name } });
      closeModal();
      await render();
      toast(id ? '分类名称已更新' : '分类已添加');
    });
  };
}

function courseForm(previous) {
  modal(
    '新增课程',
    `
    <form id="course-form"><div class="form-grid">
      <label>课程编号<input name="code" maxlength="30" required placeholder="如 CS101"></label>
      <label>课程名称<input name="name" maxlength="80" required></label>
      <label>适用专业<input name="major" maxlength="80" required></label>
      <label>学期<input name="semester" maxlength="30" required placeholder="如 2026 秋季"></label>
    </div><div class="form-actions"><button type="button" id="back-courses">返回课程</button>
    <button class="primary">保存课程</button></div></form>`,
  );
  $('#back-courses').onclick = () => courseManager(previous);
  $('#course-form').onsubmit = (ev) => {
    ev.preventDefault();
    formTask(ev.target, async () => {
      const body = Object.fromEntries([...new FormData(ev.target)].map(([k, v]) => [k, v.trim()]));
      const course = await api('/courses', { method: 'POST', body });
      state.courses.push(course);
      await render();
      if ($('#modal').open) courseManager(course.id, '课程已创建，可继续关联教材。');
    });
  };
}

// 课程页分两种视图。均使用已有的书目分页接口，不为每本书逐一请求关联关系。
function courseManager(id, message = '') {
  const course = state.courses.find((c) => c.id === Number(id)) || state.courses[0];
  const selector = state.courses
    .map(
      (c) =>
        `<option value="${c.id}" ${c.id === course.id ? 'selected' : ''}>${e(c.name)} · ${e(c.code)}</option>`,
    )
    .join('');
  modal(
    '课程管理',
    `
    <div class="library-inline">
      <label>选择课程<select id="selected-course" ${course ? '' : 'disabled'}>${selector || '<option>还没有课程</option>'}</select></label>
      <button id="new-course" class="primary">${icon('plus')}新增课程</button>
    </div>
    <p class="library-hint" role="status" id="course-info">${e(message)}</p>
    <div id="course-books"></div>`,
  );
  $('#new-course').onclick = () => courseForm(course?.id);
  if (!course) return;
  $('#selected-course').onchange = (ev) => courseManager(Number(ev.target.value));
  const host = $('#course-books');
  host.innerHTML = `
    <div class="course-meta">${icon('graduation-cap')}<span>${e(course.major)}　·　${e(course.semester)}</span></div>
    <div class="course-modes" role="group" aria-label="课程教材维护">
      <button data-mode="linked">已关联教材</button><button data-mode="search">关联教材</button>
    </div>
    <form id="course-search" class="library-inline" hidden>
      <input type="search" name="q" maxlength="100" placeholder="教材名称、作者或 ISBN" aria-label="搜索可关联教材">
      <button>搜索</button>
    </form>
    <div id="course-result" aria-live="polite"></div>`;
  const result = host.querySelector('#course-result'),
    search = host.querySelector('form');
  let mode = 'linked',
    keyword = '',
    request = 0;
  async function load(page = 1) {
    const serial = ++request;
    const linked = mode === 'linked';
    search.hidden = linked;
    host
      .querySelectorAll('[data-mode]')
      .forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.mode === mode)));
    result.innerHTML = '<p class="library-hint">正在读取教材…</p>';
    try {
      const params = new URLSearchParams({ kind: 'TEXTBOOK', page, size: 5 });
      if (linked) params.set('courseId', course.id);
      else if (keyword) params.set('q', keyword);
      const data = await api('/books?' + params);
      if (serial !== request || !host.isConnected) return;
      if (!data.records.length && page > 1) return load(page - 1);
      result.innerHTML = `<div class="library-list">${data.records.map((b) => `<div><div><strong>${e(b.title)}</strong><small>${e(b.edition)} · ${e(b.isbn)}${b.enabled ? '' : ' · 已下架'}</small></div><button data-textbook="${b.id}">${linked ? '解除关联' : '关联'}</button></div>`).join('')}</div>`;
      if (!data.total)
        result.innerHTML =
          '<p class="library-hint">' +
          (linked ? '暂未关联教材。点击上方「关联教材」选择书目。' : '未找到匹配的课程教材。') +
          '</p>';
      if (data.total > 5) {
        result.insertAdjacentHTML(
          'beforeend',
          `<div class="pager"><span>共 ${data.total} 种</span><button data-step="-1" ${page === 1 ? 'disabled' : ''}>上一页</button><button data-step="1" ${page * 5 >= data.total ? 'disabled' : ''}>下一页</button></div>`,
        );
        result
          .querySelectorAll('[data-step]')
          .forEach((b) => (b.onclick = () => load(page + Number(b.dataset.step))));
      }
      result.querySelectorAll('[data-textbook]').forEach((button) => {
        button.onclick = () => {
          const bookId = Number(button.dataset.textbook),
            book = data.records.find((b) => b.id === bookId);
          const title = linked ? '解除关联' : '关联教材';
          const prompt = `${linked ? '从' : '为'}「${course.name}」${linked ? '移除' : '关联'}《${book.title}》${linked ? '？书目和借阅记录将保留。' : '？'}`;
          button.closest('.library-list > div').innerHTML =
            `<div class="relation-confirm"><strong>${e(prompt)}</strong><div><button type="button" id="cancel-link">取消</button> <button id="confirm-link" class="primary">确认${title}</button></div></div>`;
          const box = result.querySelector('.relation-confirm');
          result.querySelectorAll('[data-textbook]').forEach((other) => (other.disabled = true));
          box.querySelector('#cancel-link').onclick = () => load(page);
          box.querySelector('#confirm-link').onclick = () =>
            formTask(box, async () => {
              const url = '/courses/' + course.id + '/books';
              await api(
                linked ? url + '/' + bookId : url,
                linked ? { method: 'DELETE' } : { method: 'POST', body: { bookId } },
              );
              const active = host.isConnected && $('#modal').open;
              if (active)
                courseManager(course.id, linked ? '已解除教材关联。' : '已关联《' + book.title + '》。');
              if (state.course === String(course.id)) await render();
            });
        };
      });
    } catch (err) {
      if (serial === request) result.innerHTML = '<p class="error">' + e(err.message) + '</p>';
    }
  }
  host.querySelectorAll('[data-mode]').forEach(
    (b) =>
      (b.onclick = () => {
        mode = b.dataset.mode;
        $('#dialog-message')?.remove();
        $('#course-info').textContent =
          mode === 'search' ? '按书名或 ISBN 搜索课程教材。普通图书不可关联。' : '';
        load();
      }),
  );
  search.onsubmit = (ev) => {
    ev.preventDefault();
    keyword = search.elements.namedItem('q').value.trim();
    load();
  };
  load();
}
