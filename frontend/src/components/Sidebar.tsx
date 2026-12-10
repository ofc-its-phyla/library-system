import { NavLink } from 'react-router';
import { navItems, type NavItem } from '../lib/navigation';
import { hasRole, type Role } from '../lib/roles';
import { strings } from '../lib/strings';
import { Logo } from './Logo';

function Item({ item }: { item: NavItem }) {
  return (
    <li>
      <NavLink
        to={item.to}
        end={item.to === '/app'}
        className={({ isActive }) =>
          `block rounded px-3 py-2 text-sm font-medium ${
            isActive ? 'bg-accent text-gray-900' : 'text-white hover:bg-white/10'
          }`
        }
      >
        {item.label}
      </NavLink>
    </li>
  );
}

/** Shows only the items the role can use. Admin-only items are hidden for Librarians. */
export function Sidebar({ role }: { role: Role }) {
  const visible = navItems.filter((i) => hasRole(role, i.roles));
  const main = visible.filter((i) => i.section === 'main');
  const admin = visible.filter((i) => i.section === 'admin');

  return (
    <nav aria-label="Main" className="flex w-60 shrink-0 flex-col bg-primary p-4">
      <div className="mb-6 flex items-center gap-3 px-1">
        <Logo className="h-12 w-12 shrink-0 rounded bg-surface" />
        <span className="text-lg font-semibold text-white">{strings.appName}</span>
      </div>
      <ul className="space-y-1">
        {main.map((item) => (
          <Item key={item.to} item={item} />
        ))}
      </ul>
      {admin.length > 0 && (
        <>
          <div className="mb-2 mt-6 px-3 text-xs font-semibold uppercase tracking-wide text-white/80">
            {strings.nav.adminSection}
          </div>
          <ul className="space-y-1">
            {admin.map((item) => (
              <Item key={item.to} item={item} />
            ))}
          </ul>
        </>
      )}
    </nav>
  );
}
