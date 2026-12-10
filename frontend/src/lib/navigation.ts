import { ADMIN_ONLY, STAFF_ROLES, type Role } from './roles';
import { strings } from './strings';

export interface NavItem {
  to: string;
  label: string;
  roles: readonly Role[];
  section: 'main' | 'admin';
}

// Sidebar items. Hiding is only for convenience: the server checks every role (CLAUDE.md section 2).
export const navItems: readonly NavItem[] = [
  { to: '/app', label: strings.nav.dashboard, roles: STAFF_ROLES, section: 'main' },
  { to: '/app/circulation', label: strings.nav.circulation, roles: STAFF_ROLES, section: 'main' },
  { to: '/app/catalog', label: strings.nav.catalog, roles: STAFF_ROLES, section: 'main' },
  { to: '/app/members', label: strings.nav.members, roles: STAFF_ROLES, section: 'main' },
  { to: '/app/occupancy', label: strings.nav.occupancy, roles: STAFF_ROLES, section: 'main' },
  { to: '/app/reports', label: strings.nav.reports, roles: STAFF_ROLES, section: 'main' },
  { to: '/app/admin/users', label: strings.nav.users, roles: ADMIN_ONLY, section: 'admin' },
  { to: '/app/admin/settings', label: strings.nav.settings, roles: ADMIN_ONLY, section: 'admin' },
  { to: '/app/admin/zones', label: strings.nav.zones, roles: ADMIN_ONLY, section: 'admin' },
  { to: '/app/admin/devices', label: strings.nav.devices, roles: ADMIN_ONLY, section: 'admin' },
  { to: '/app/admin/audit', label: strings.nav.audit, roles: ADMIN_ONLY, section: 'admin' },
];
