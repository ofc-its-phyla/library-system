import { screen, within } from '@testing-library/react';
import { renderApp, signedInAs } from './renderApp';

const ADMIN_ITEMS = ['Users', 'Settings', 'Zones', 'Devices', 'Audit log'];
const STAFF_ITEMS = ['Dashboard', 'Circulation', 'Catalog', 'Members', 'Occupancy', 'Reports'];

describe('sidebar', () => {
  it('hides admin-only items from a librarian', async () => {
    renderApp('/app', signedInAs('LIBRARIAN'));
    const nav = await screen.findByRole('navigation', { name: 'Main' });

    for (const label of STAFF_ITEMS) {
      expect(within(nav).getByRole('link', { name: label })).toBeInTheDocument();
    }
    for (const label of ADMIN_ITEMS) {
      expect(within(nav).queryByRole('link', { name: label })).not.toBeInTheDocument();
    }
    expect(within(nav).queryByText('Administration')).not.toBeInTheDocument();
  });

  it('shows every item to an admin', async () => {
    renderApp('/app', signedInAs('ADMIN'));
    const nav = await screen.findByRole('navigation', { name: 'Main' });

    for (const label of [...STAFF_ITEMS, ...ADMIN_ITEMS]) {
      expect(within(nav).getByRole('link', { name: label })).toBeInTheDocument();
    }
  });
});
