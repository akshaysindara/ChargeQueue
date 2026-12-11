// Real-time update helper with polling fallback when STOMP/SockJS is not loaded
const realtime = {
  pollTimer: null,

  subscribePolling(callback, intervalMs = 15000) {
    if (this.pollTimer) clearInterval(this.pollTimer);
    this.pollTimer = setInterval(() => {
      try { callback(); } catch (e) { console.warn('Polling refresh failed', e); }
    }, intervalMs);
  },

  stop() {
    if (this.pollTimer) {
      clearInterval(this.pollTimer);
      this.pollTimer = null;
    }
  }
};
