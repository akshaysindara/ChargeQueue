const API_BASE = '/api';

const api = {
  async request(path, options = {}) {
    const token = sessionStorage.getItem('cq_token');
    const headers = {
      'Content-Type': 'application/json',
      ...(options.headers || {})
    };
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const res = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers
    });

    if (res.status === 204) {
      return null;
    }

    const text = await res.text();
    let data = null;
    try {
      data = text ? JSON.parse(text) : null;
    } catch {
      data = { message: text };
    }

    if (!res.ok) {
      if (res.status === 401 && !path.startsWith('/auth/')) {
        sessionStorage.removeItem('cq_token');
        sessionStorage.removeItem('cq_user');
      }
      const msg = (data && data.message) || `Request failed (${res.status})`;
      const err = new Error(msg);
      err.status = res.status;
      err.validationErrors = data && data.validationErrors ? data.validationErrors : null;
      throw err;
    }
    return data;
  },

  get(path) {
    return this.request(path, { method: 'GET' });
  },
  post(path, body) {
    return this.request(path, { method: 'POST', body: JSON.stringify(body) });
  },
  put(path, body) {
    return this.request(path, { method: 'PUT', body: JSON.stringify(body) });
  },
  patch(path, body) {
    return this.request(path, { method: 'PATCH', body: JSON.stringify(body) });
  },
  del(path) {
    return this.request(path, { method: 'DELETE' });
  }
};

function showAlert(containerId, message, type = 'info') {
  const el = document.getElementById(containerId);
  if (!el) return;
  el.className = `alert alert-${type}`;
  el.textContent = message;
  el.classList.remove('hidden');
}

function hideAlert(containerId) {
  const el = document.getElementById(containerId);
  if (el) el.classList.add('hidden');
}

function statusBadge(status) {
  const s = (status || '').toUpperCase();
  if (['OPEN', 'AVAILABLE', 'CONFIRMED', 'COMPLETED'].includes(s)) return `<span class="badge badge-success">${s}</span>`;
  if (['RESERVED', 'WAITING', 'PENDING', 'ALLOCATED', 'MAINTENANCE'].includes(s)) return `<span class="badge badge-warning">${s}</span>`;
  if (['OCCUPIED', 'IN_PROGRESS'].includes(s)) return `<span class="badge badge-info">${s}</span>`;
  return `<span class="badge badge-danger">${s}</span>`;
}
