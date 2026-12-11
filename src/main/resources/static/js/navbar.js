function renderNavbar(activePath = '') {
  const nav = document.getElementById('navbar');
  if (!nav) return;

  const user = auth.getUser();
  const loggedIn = auth.isLoggedIn();
  const isAdmin = auth.isAdmin();

  const driverLinks = loggedIn ? `
    <a href="/dashboard.html" class="${activePath === 'dashboard' ? 'active' : ''}">Dashboard</a>
    <a href="/map.html" class="${activePath === 'map' ? 'active' : ''}">Find Stations</a>
    <a href="/route-planner.html" class="${activePath === 'route' ? 'active' : ''}">Route Planner</a>
    <a href="/compare.html" class="${activePath === 'compare' ? 'active' : ''}">Compare</a>
    <a href="/vehicles.html" class="${activePath === 'vehicles' ? 'active' : ''}">Vehicles</a>
    <a href="/bookings.html" class="${activePath === 'bookings' ? 'active' : ''}">My Bookings</a>
    <a href="/queue.html" class="${activePath === 'queue' ? 'active' : ''}">Queue</a>
    <a href="/session.html" class="${activePath === 'session' ? 'active' : ''}">Sessions</a>
  ` : `
    <a href="/map.html" class="${activePath === 'map' ? 'active' : ''}">Station Map</a>
    <a href="/route-planner.html" class="${activePath === 'route' ? 'active' : ''}">Route Planner</a>
  `;

  const adminLinks = isAdmin ? `
    <a href="/admin-dashboard.html" class="${activePath === 'admin' ? 'active' : ''}">Admin</a>
    <a href="/admin-stations.html" class="${activePath === 'admin-stations' ? 'active' : ''}">Manage Stations</a>
    <a href="/admin-chargers.html" class="${activePath === 'admin-chargers' ? 'active' : ''}">Chargers</a>
    <a href="/admin-operations.html" class="${activePath === 'admin-ops' ? 'active' : ''}">Operations</a>
  ` : '';

  const actions = loggedIn ? `
    <a href="/profile.html" class="btn btn-secondary btn-sm">${user.fullName}</a>
    <button type="button" class="btn btn-danger btn-sm" onclick="auth.logout()">Logout</button>
  ` : `
    <a href="/login.html" class="btn btn-secondary btn-sm">Login</a>
    <a href="/register.html" class="btn btn-primary btn-sm">Register</a>
  `;

  nav.innerHTML = `
    <div class="navbar">
      <div class="navbar-inner">
        <a href="/index.html" class="brand">
          <span class="brand-badge">EV</span>
          <span>ChargeQueue</span>
        </a>
        <div class="nav-links">
          ${driverLinks}
          ${adminLinks}
        </div>
        <div class="nav-actions">
          ${actions}
        </div>
      </div>
    </div>
  `;
}

function renderFooter() {
  const footer = document.getElementById('footer');
  if (!footer) return;
  footer.innerHTML = `
    <div class="footer">
      ChargeQueue – Intelligent EV Charging Discovery, Navigation &amp; Resource Allocation Platform (Tamil Nadu Sample Network).
      Map data &copy; OpenStreetMap contributors | Routing via OSRM.
    </div>
  `;
}
