const state = {
  merchants: [],
  vouchers: [],
  activeCategory: '',
  conversationId: localStorage.getItem('localLifeConversationId') || createConversationId()
};

const elements = {
  merchantGrid: document.querySelector('#merchantGrid'),
  voucherList: document.querySelector('#voucherList'),
  categoryFilters: document.querySelector('#categoryFilters'),
  merchantCount: document.querySelector('#merchantCount'),
  offerCount: document.querySelector('#offerCount'),
  userId: document.querySelector('#userIdInput'),
  chatPanel: document.querySelector('#chatPanel'),
  chatBackdrop: document.querySelector('#chatBackdrop'),
  chatMessages: document.querySelector('#chatMessages'),
  chatForm: document.querySelector('#chatForm'),
  chatInput: document.querySelector('#chatInput'),
  sendChat: document.querySelector('#sendChatButton'),
  toastRegion: document.querySelector('#toastRegion')
};

localStorage.setItem('localLifeConversationId', state.conversationId);
elements.userId.value = localStorage.getItem('localLifeUserId') || elements.userId.value;

function createConversationId() {
  const id = globalThis.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`;
  return `web-${id}`.replace(/[^A-Za-z0-9_-]/g, '').slice(0, 64);
}

function currentUserId() {
  const value = elements.userId.value.trim();
  if (!/^\d+$/.test(value) || Number(value) <= 0) throw new Error('请输入有效的正整数用户 ID');
  return value;
}

async function api(path, options = {}) {
  const response = await fetch(path, { ...options, headers: { Accept: 'application/json', ...(options.headers || {}) } });
  let payload;
  try { payload = await response.json(); } catch { throw new Error(`服务返回异常（HTTP ${response.status}）`); }
  if (!response.ok || payload.success === false) {
    const error = new Error(payload.message || '请求失败');
    error.code = payload.code;
    error.status = response.status;
    throw error;
  }
  return payload.data;
}

function escapeHtml(value = '') {
  return String(value).replace(/[&<>'"]/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', "'": '&#39;', '"': '&quot;' }[char]));
}

function merchantById(id) {
  return state.merchants.find(merchant => Number(merchant.id) === Number(id));
}

function renderFilters() {
  const categories = [...new Set(state.merchants.map(merchant => merchant.category).filter(Boolean))];
  elements.categoryFilters.innerHTML = [
    '<button class="filter active" data-category="">全部</button>',
    ...categories.map(category => `<button class="filter" data-category="${escapeHtml(category)}">${escapeHtml(category)}</button>`)
  ].join('');
}

function renderMerchants() {
  const visible = state.activeCategory ? state.merchants.filter(merchant => merchant.category === state.activeCategory) : state.merchants;
  if (!visible.length) {
    elements.merchantGrid.innerHTML = '<div class="empty-state">这个分类还没有商家，换一个看看吧。</div>';
    return;
  }
  const tones = ['sage', 'clay', 'sand'];
  elements.merchantGrid.innerHTML = visible.map((merchant, index) => `
    <article class="merchant-card tone-${tones[index % tones.length]}">
      <div class="merchant-art" aria-hidden="true"><span>${escapeHtml(merchant.name.slice(0, 1))}</span><i></i></div>
      <div class="merchant-meta"><span>0${index + 1}</span><span>${escapeHtml(merchant.category)}</span></div>
      <h3>${escapeHtml(merchant.name)}</h3>
      <p>${escapeHtml(merchant.description || '这家店正在准备自己的故事。')}</p>
      <div class="merchant-details"><small>${escapeHtml(merchant.address)}</small><strong>${escapeHtml(merchant.openHours || '营业时间待确认')}</strong></div>
      <button class="merchant-ask" type="button" data-ask="${escapeHtml(merchant.name)}有什么优惠？">问 AI <span>↗</span></button>
    </article>`).join('');
}

function voucherState(voucher) {
  const now = Date.now(), starts = new Date(voucher.beginTime).getTime(), ends = new Date(voucher.endTime).getTime();
  if (now < starts) return { label: '即将开始', disabled: true };
  if (now > ends) return { label: '已结束', disabled: true };
  if (Number(voucher.stock) <= 0) return { label: '已抢完', disabled: true };
  return { label: '立即抢购', disabled: false };
}

function renderVouchers() {
  elements.offerCount.textContent = state.vouchers.length;
  if (!state.vouchers.length) {
    elements.voucherList.innerHTML = '<div class="offer-placeholder">今天还没有秒杀活动，晚点再来看看。</div>';
    return;
  }
  elements.voucherList.innerHTML = state.vouchers.map((voucher, index) => {
    const merchant = merchantById(voucher.merchantId);
    const status = voucherState(voucher);
    const originalPrice = Math.max(Math.ceil(Number(voucher.price) * 2.5), Number(voucher.price) + 20);
    return `
      <article class="voucher-row">
        <div class="voucher-index">${String(index + 1).padStart(2, '0')}</div>
        <div class="voucher-main"><small>${escapeHtml(merchant?.name || '平台精选')} · ${escapeHtml(merchant?.category || '限时优惠')}</small><h3>${escapeHtml(voucher.title)}</h3><p>${escapeHtml(merchant?.address || '')}</p></div>
        <div class="voucher-stock"><span>剩余</span><strong>${Number(voucher.stock)}</strong><small>数据库库存</small></div>
        <div class="voucher-price"><span>¥</span><strong>${Number(voucher.price).toFixed(2)}</strong><del>¥${originalPrice.toFixed(2)}</del></div>
        <button class="seckill-button" type="button" data-voucher-id="${voucher.id}" ${status.disabled ? 'disabled' : ''}>${status.label}<span>↗</span></button>
      </article>`;
  }).join('');
}

function openChat(prefill = '') {
  elements.chatPanel.classList.add('open');
  elements.chatBackdrop.classList.add('open');
  elements.chatPanel.setAttribute('aria-hidden', 'false');
  document.body.style.overflow = 'hidden';
  if (prefill) elements.chatInput.value = prefill;
  setTimeout(() => elements.chatInput.focus(), 250);
}

function closeChat() {
  elements.chatPanel.classList.remove('open');
  elements.chatBackdrop.classList.remove('open');
  elements.chatPanel.setAttribute('aria-hidden', 'true');
  document.body.style.overflow = '';
}

function appendMessage(role, content, pending = false) {
  const wrapper = document.createElement('div');
  wrapper.className = `message ${role}${pending ? ' pending' : ''}`;
  const avatar = role === 'assistant' ? '<span class="message-avatar">邻</span>' : '';
  wrapper.innerHTML = `${avatar}<div><p>${pending ? '<span class="typing"><i></i><i></i><i></i></span>' : escapeHtml(content)}</p><time>${new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })}</time></div>`;
  elements.chatMessages.appendChild(wrapper);
  elements.chatMessages.scrollTop = elements.chatMessages.scrollHeight;
  return wrapper;
}

async function sendChat(message) {
  const trimmed = message.trim();
  if (!trimmed) return;
  let userId;
  try { userId = currentUserId(); } catch (error) { showToast(error.message, true); return; }
  appendMessage('user', trimmed);
  elements.chatInput.value = '';
  elements.chatInput.style.height = '';
  elements.sendChat.disabled = true;
  const pending = appendMessage('assistant', '', true);
  try {
    const reply = await api('/api/v1/chat', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json; charset=utf-8', 'X-User-Id': userId },
      body: JSON.stringify({ conversationId: state.conversationId, message: trimmed })
    });
    pending.remove();
    appendMessage('assistant', reply.answer);
  } catch (error) {
    pending.remove();
    appendMessage('assistant', `抱歉，${error.message}`);
  } finally {
    elements.sendChat.disabled = false;
    elements.chatInput.focus();
  }
}

async function clearChat() {
  try {
    const userId = currentUserId();
    await api(`/api/v1/chat/${encodeURIComponent(state.conversationId)}`, { method: 'DELETE', headers: { 'X-User-Id': userId } });
    state.conversationId = createConversationId();
    localStorage.setItem('localLifeConversationId', state.conversationId);
    elements.chatMessages.innerHTML = '<div class="message assistant"><span class="message-avatar">邻</span><div><p>新的对话开始了。今天想了解哪家店？</p><time>现在</time></div></div>';
    showToast('对话记忆已清空');
  } catch (error) { showToast(error.message, true); }
}

async function seckill(voucherId, button) {
  let userId;
  try { userId = currentUserId(); } catch (error) { showToast(error.message, true); return; }
  const original = button.innerHTML;
  button.disabled = true;
  button.innerHTML = '正在排队<span class="button-spinner"></span>';
  try {
    const accepted = await api(`/api/v1/vouchers/${voucherId}/seckill`, { method: 'POST', headers: { 'X-User-Id': userId } });
    showToast(`已进入队列，订单 ${accepted.orderId}`);
    button.textContent = '等待落单…';
    const order = await pollOrder(accepted.orderId, userId);
    button.textContent = order.status === 'CREATED' ? '抢购成功 ✓' : order.status;
    button.classList.add('success');
  } catch (error) {
    button.disabled = false;
    button.innerHTML = original;
    showToast(error.message, true);
  }
}

async function pollOrder(orderId, userId) {
  for (let attempt = 0; attempt < 16; attempt += 1) {
    try { return await api(`/api/v1/orders/${orderId}`, { headers: { 'X-User-Id': userId } }); }
    catch (error) {
      if (error.status !== 404) throw error;
      await new Promise(resolve => setTimeout(resolve, 500));
    }
  }
  throw new Error('订单仍在处理中，请稍后通过订单号查询');
}

function showToast(message, isError = false) {
  const toast = document.createElement('div');
  toast.className = `toast${isError ? ' error' : ''}`;
  toast.textContent = message;
  elements.toastRegion.appendChild(toast);
  setTimeout(() => toast.remove(), 3500);
}

function bindEvents() {
  ['#openChatButton', '#heroChatButton', '#inviteChatButton'].forEach(selector => document.querySelector(selector)?.addEventListener('click', () => openChat()));
  document.querySelector('#closeChatButton').addEventListener('click', closeChat);
  elements.chatBackdrop.addEventListener('click', closeChat);
  document.addEventListener('keydown', event => { if (event.key === 'Escape') closeChat(); });
  elements.userId.addEventListener('change', () => localStorage.setItem('localLifeUserId', elements.userId.value.trim()));
  elements.categoryFilters.addEventListener('click', event => {
    const button = event.target.closest('[data-category]');
    if (!button) return;
    state.activeCategory = button.dataset.category;
    elements.categoryFilters.querySelectorAll('.filter').forEach(item => item.classList.toggle('active', item === button));
    renderMerchants();
  });
  elements.merchantGrid.addEventListener('click', event => {
    const button = event.target.closest('[data-ask]');
    if (button) openChat(button.dataset.ask);
  });
  elements.voucherList.addEventListener('click', event => {
    const button = event.target.closest('[data-voucher-id]');
    if (button) seckill(button.dataset.voucherId, button);
  });
  elements.chatForm.addEventListener('submit', event => { event.preventDefault(); sendChat(elements.chatInput.value); });
  elements.chatInput.addEventListener('keydown', event => {
    if (event.key === 'Enter' && !event.shiftKey) { event.preventDefault(); elements.chatForm.requestSubmit(); }
  });
  elements.chatInput.addEventListener('input', () => {
    elements.chatInput.style.height = 'auto';
    elements.chatInput.style.height = `${Math.min(elements.chatInput.scrollHeight, 120)}px`;
  });
  document.querySelector('#quickPrompts').addEventListener('click', event => {
    if (event.target.matches('button')) sendChat(event.target.textContent);
  });
  document.querySelector('#clearChatButton').addEventListener('click', clearChat);
}

async function bootstrap() {
  bindEvents();
  try {
    [state.merchants, state.vouchers] = await Promise.all([api('/api/v1/merchants'), api('/api/v1/vouchers')]);
    elements.merchantCount.textContent = state.merchants.length;
    renderFilters();
    renderMerchants();
    renderVouchers();
  } catch (error) {
    elements.merchantGrid.innerHTML = '<div class="empty-state">商家暂时走丢了，请稍后刷新。</div>';
    elements.voucherList.innerHTML = '<div class="offer-placeholder">优惠信息暂时不可用。</div>';
    showToast(error.message, true);
  }
}

bootstrap();
