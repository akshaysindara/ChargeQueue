const auth = {
  getToken() {
    return sessionStorage.getItem('cq_token');
  },
  getUser() {
    const raw = sessionStorage.getItem('cq_user');
    try { return raw ? JSON.parse(raw) : null; } catch { return null; }
  },
  isLoggedIn() {
    return !!this.getToken();
  },
  isAdmin() {
    const u = this.getUser();
    return u && u.role === 'ROLE_ADMIN';
  },
  saveSession(authResponse) {
    sessionStorage.setItem('cq_token', authResponse.token);
    sessionStorage.setItem('cq_user', JSON.stringify({
      userId: authResponse.userId,
      fullName: authResponse.fullName,
      email: authResponse.email,
      role: authResponse.role
    }));
  },
  logout() {
    sessionStorage.removeItem('cq_token');
    sessionStorage.removeItem('cq_user');
    window.location.href = '/login.html';
  },
  requireAuth(adminOnly = false) {
    if (!this.isLoggedIn()) {
      window.location.href = '/login.html';
      return false;
    }
    if (adminOnly && !this.isAdmin()) {
      window.location.href = '/dashboard.html';
      return false;
    }
    return true;
  }
};
