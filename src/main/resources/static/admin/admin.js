const state = { merchants: [], editingId: null };

const elements = {
  adminKey: document.querySelector("#adminKeyInput"),
  toggleKey: document.querySelector("#toggleKeyButton"),
  newButton: document.querySelector("#newMerchantButton"),
  merchantMetric: document.querySelector("#merchantMetric"),
  categoryMetric: document.querySelector("#categoryMetric"),
  completionMetric: document.querySelector("#completionMetric"),
  search: document.querySelector("#searchInput"),
  category: document.querySelector("#categorySelect"),
  tableBody: document.querySelector("#merchantTableBody"),
  emptyState: document.querySelector("#emptyState"),
  drawer: document.querySelector("#merchantDrawer"),
  backdrop: document.querySelector("#drawerBackdrop"),
  closeButton: document.querySelector("#closeDrawerButton"),
  cancelButton: document.querySelector("#cancelButton"),
  drawerTitle: document.querySelector("#drawerTitle"),
  drawerEyebrow: document.querySelector("#drawerEyebrow"),
  form: document.querySelector("#merchantForm"),
  merchantId: document.querySelector("#merchantId"),
  saveButton: document.querySelector("#saveMerchantButton"),
  categoryOptions: document.querySelector("#categoryOptions"),
  toastRegion: document.querySelector("#toastRegion")
};

const inputs = {
  name: document.querySelector("#nameInput"),
  category: document.querySelector("#categoryInput"),
  phone: document.querySelector("#phoneInput"),
  address: document.querySelector("#addressInput"),
  openHours: document.querySelector("#openHoursInput"),
  description: document.querySelector("#descriptionInput"),
  promotion: document.querySelector("#promotionInput")
};

elements.adminKey.value = sessionStorage.getItem("localLifeAdminKey") || "";

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

async function api(path, options = {}) {
  const response = await fetch(path, options);
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(body.message || `请求失败（${response.status}）`);
    error.code = body.code;
    error.status = response.status;
    throw error;
  }
  return body.data;
}

async function loadMerchants() {
  try {
    state.merchants = await api("/api/v1/merchants");
    refreshCategories();
    renderMetrics();
    renderTable();
  } catch (error) {
    elements.tableBody.innerHTML = `<tr class="loading-row"><td colspan="6">${escapeHtml(error.message)}</td></tr>`;
    showToast("商家资料加载失败，请确认服务已启动", true);
  }
}

function refreshCategories() {
  const categories = [...new Set(state.merchants.map(item => item.category).filter(Boolean))]
    .sort((a, b) => a.localeCompare(b, "zh-CN"));
  const selected = elements.category.value;
  elements.category.innerHTML = `<option value="">全部分类</option>${categories
    .map(category => `<option value="${escapeHtml(category)}">${escapeHtml(category)}</option>`).join("")}`;
  elements.category.value = categories.includes(selected) ? selected : "";
  elements.categoryOptions.innerHTML = categories
    .map(category => `<option value="${escapeHtml(category)}"></option>`).join("");
}

function renderMetrics() {
  const categories = new Set(state.merchants.map(item => item.category).filter(Boolean));
  const complete = state.merchants.filter(item =>
    item.name && item.category && item.address && item.phone && item.description && item.openHours
  ).length;
  const completion = state.merchants.length ? Math.round(complete / state.merchants.length * 100) : 0;
  elements.merchantMetric.textContent = state.merchants.length;
  elements.categoryMetric.textContent = categories.size;
  elements.completionMetric.textContent = `${completion}%`;
}

function visibleMerchants() {
  const keyword = elements.search.value.trim().toLocaleLowerCase("zh-CN");
  const category = elements.category.value;
  return state.merchants.filter(item => {
    const searchable = [item.name, item.category, item.address, item.description]
      .filter(Boolean).join(" ").toLocaleLowerCase("zh-CN");
    return (!keyword || searchable.includes(keyword)) && (!category || item.category === category);
  });
}

function renderTable() {
  const merchants = visibleMerchants();
  elements.emptyState.hidden = merchants.length > 0;
  elements.tableBody.hidden = merchants.length === 0;
  elements.tableBody.innerHTML = merchants.map(item => `
    <tr>
      <td><div class="merchant-cell"><span class="merchant-avatar">${escapeHtml(item.name?.slice(0, 1) || "商")}</span><span><strong>${escapeHtml(item.name)}</strong><small>${escapeHtml(item.address)}</small></span></div></td>
      <td><span class="category-tag">${escapeHtml(item.category)}</span></td>
      <td class="muted-cell">${escapeHtml(item.phone || "未填写")}</td>
      <td class="muted-cell">${escapeHtml(item.openHours || "未填写")}</td>
      <td class="muted-cell promotion-cell" title="${escapeHtml(item.promotion || "")}">${escapeHtml(item.promotion || "暂无优惠")}</td>
      <td><button class="edit-button" type="button" data-edit-id="${item.id}">编辑资料</button></td>
    </tr>`).join("");
}

function openDrawer(merchant = null) {
  clearErrors();
  state.editingId = merchant?.id ?? null;
  elements.form.reset();
  elements.merchantId.value = merchant?.id ?? "";
  for (const [field, input] of Object.entries(inputs)) input.value = merchant?.[field] ?? "";
  elements.drawerTitle.textContent = merchant ? "编辑商家" : "新增商家";
  elements.drawerEyebrow.textContent = merchant ? "EDIT MERCHANT" : "NEW MERCHANT";
  elements.drawer.classList.add("open");
  elements.backdrop.classList.add("open");
  elements.drawer.setAttribute("aria-hidden", "false");
  document.body.style.overflow = "hidden";
  setTimeout(() => inputs.name.focus(), 100);
}

function closeDrawer() {
  elements.drawer.classList.remove("open");
  elements.backdrop.classList.remove("open");
  elements.drawer.setAttribute("aria-hidden", "true");
  document.body.style.overflow = "";
  state.editingId = null;
}

function clearErrors() {
  Object.values(inputs).forEach(input => input.classList.remove("invalid"));
  document.querySelectorAll("[data-error-for]").forEach(item => item.textContent = "");
}

function validateForm() {
  clearErrors();
  let valid = true;
  for (const field of ["name", "category", "address"]) {
    if (!inputs[field].value.trim()) {
      inputs[field].classList.add("invalid");
      document.querySelector(`[data-error-for="${field}"]`).textContent = "此项为必填项";
      valid = false;
    }
  }
  if (!valid) document.querySelector(".invalid")?.focus();
  return valid;
}

function formPayload() {
  return Object.fromEntries(Object.entries(inputs).map(([field, input]) => [field, input.value.trim() || null]));
}

async function saveMerchant(event) {
  event.preventDefault();
  const adminKey = elements.adminKey.value.trim();
  if (!adminKey) {
    showToast("请先输入管理口令", true);
    elements.adminKey.focus();
    return;
  }
  if (!validateForm()) return;

  elements.saveButton.disabled = true;
  elements.saveButton.classList.add("loading");
  sessionStorage.setItem("localLifeAdminKey", adminKey);
  try {
    const editing = Boolean(state.editingId);
    const merchant = await api(editing ? `/api/v1/merchants/${state.editingId}` : "/api/v1/merchants", {
      method: editing ? "PUT" : "POST",
      headers: { "Content-Type": "application/json", "X-Admin-Key": adminKey },
      body: JSON.stringify(formPayload())
    });
    const index = state.merchants.findIndex(item => item.id === merchant.id);
    if (index >= 0) state.merchants[index] = merchant;
    else state.merchants.push(merchant);
    state.merchants.sort((a, b) => a.id - b.id);
    refreshCategories();
    renderMetrics();
    renderTable();
    closeDrawer();
    showToast(editing ? "商家资料已更新，AI 已同步" : "商家创建成功，AI 现在即可查询");
  } catch (error) {
    if (error.status === 401) {
      showToast("管理口令不正确，请重新输入", true);
      elements.adminKey.focus();
      elements.adminKey.select();
    } else {
      showToast(error.message, true);
    }
  } finally {
    elements.saveButton.disabled = false;
    elements.saveButton.classList.remove("loading");
  }
}

function showToast(message, isError = false) {
  const toast = document.createElement("div");
  toast.className = `toast${isError ? " error" : ""}`;
  toast.textContent = message;
  elements.toastRegion.append(toast);
  setTimeout(() => toast.remove(), 3600);
}

elements.toggleKey.addEventListener("click", () => {
  const show = elements.adminKey.type === "password";
  elements.adminKey.type = show ? "text" : "password";
  elements.toggleKey.textContent = show ? "隐藏" : "显示";
});
elements.adminKey.addEventListener("change", () => sessionStorage.setItem("localLifeAdminKey", elements.adminKey.value.trim()));
elements.newButton.addEventListener("click", () => openDrawer());
elements.closeButton.addEventListener("click", closeDrawer);
elements.cancelButton.addEventListener("click", closeDrawer);
elements.backdrop.addEventListener("click", closeDrawer);
elements.form.addEventListener("submit", saveMerchant);
elements.search.addEventListener("input", renderTable);
elements.category.addEventListener("change", renderTable);
elements.tableBody.addEventListener("click", event => {
  const button = event.target.closest("[data-edit-id]");
  if (!button) return;
  const merchant = state.merchants.find(item => item.id === Number(button.dataset.editId));
  if (merchant) openDrawer(merchant);
});
document.addEventListener("keydown", event => {
  if (event.key === "Escape" && elements.drawer.classList.contains("open")) closeDrawer();
});

loadMerchants();
