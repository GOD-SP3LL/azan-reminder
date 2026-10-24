/**
 * Bottom Navigation Component
 * 4-tab persistent navigation bar (Times, Qibla, Calendar, Settings)
 * with active indicators, SVG icons, and iOS home indicator bar.
 */

export const NAV_TABS = Object.freeze([
  {
    id: 'times',
    label: 'Times',
    svgIcon: `
      <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <circle cx="12" cy="12" r="9"/>
        <path d="M12 7v5l3 2"/>
      </svg>
    `
  },
  {
    id: 'qibla',
    label: 'Qibla',
    svgIcon: `
      <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <circle cx="12" cy="12" r="9"/>
        <path d="M15.5 8.5l-2 5-5 2 2-5z"/>
      </svg>
    `
  },
  {
    id: 'calendar',
    label: 'Calendar',
    svgIcon: `
      <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <rect x="4" y="5" width="16" height="15" rx="3"/>
        <path d="M4 10h16M9 3v4M15 3v4"/>
      </svg>
    `
  },
  {
    id: 'settings',
    label: 'Settings',
    svgIcon: `
      <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M4 7h9M19 7h1M4 17h1M11 17h9"/>
        <circle cx="16" cy="7" r="2.5"/>
        <circle cx="8" cy="17" r="2.5"/>
      </svg>
    `
  }
]);

/**
 * Renders the bottom navigation bar markup.
 *
 * @param {'times'|'qibla'|'calendar'|'settings'|string} activeTab
 * @returns {string} HTML markup
 */
export function renderBottomNav(activeTab = 'times') {
  // If activeTab is calculation or location, those are sub-screens originating from times or settings
  // The bottom navigation highlights the corresponding root tab (defaulting to 'times')
  let resolvedActive = activeTab;
  if (!NAV_TABS.some(t => t.id === resolvedActive)) {
    resolvedActive = 'times';
  }

  const tabsMarkup = NAV_TABS.map(tab => {
    const isActive = tab.id === resolvedActive;
    return `
      <button type="button" class="nav-tab-item ${isActive ? 'active' : ''}" data-tab="${tab.id}" aria-label="${tab.label} tab" aria-selected="${isActive}">
        ${tab.svgIcon.trim()}
        <span>${tab.label}</span>
      </button>
    `;
  }).join('');

  return `
    <nav class="bottom-nav-bar" aria-label="Main application tabs">
      ${tabsMarkup}
      <div class="home-indicator-pill"></div>
    </nav>
  `.trim();
}

/**
 * Attaches click handlers to the navigation bar.
 *
 * @param {HTMLElement} container
 * @param {Function} onSelectTab
 */
export function attachNavigationListeners(container, onSelectTab) {
  if (!container || typeof onSelectTab !== 'function') return;

  const tabButtons = container.querySelectorAll('.nav-tab-item');
  tabButtons.forEach(btn => {
    btn.onclick = (e) => {
      e.preventDefault();
      const tabId = btn.getAttribute('data-tab');
      if (tabId) {
        onSelectTab(tabId);
      }
    };
  });
}
