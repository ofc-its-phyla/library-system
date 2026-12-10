// All user-facing text lives here (CLAUDE.md section 13), ready for an Amharic version later.
export const strings = {
  appName: 'TVTI Library',
  logoAlt: 'Ethiopian Technical Excellence Institute logo',
  loading: 'Loading…',

  login: {
    title: 'Staff login',
    subtitle: 'For library staff only. Guests can search books without logging in.',
    email: 'Email',
    password: 'Password',
    submit: 'Log in',
    submitting: 'Logging in…',
    emailInvalid: 'Enter a valid email address.',
    passwordRequired: 'Enter your password.',
  },

  nav: {
    dashboard: 'Dashboard',
    circulation: 'Circulation',
    catalog: 'Catalog',
    members: 'Members',
    occupancy: 'Occupancy',
    reports: 'Reports',
    adminSection: 'Administration',
    users: 'Users',
    settings: 'Settings',
    zones: 'Zones',
    devices: 'Devices',
    audit: 'Audit log',
    logout: 'Log out',
  },

  roles: {
    ADMIN: 'Admin',
    LIBRARIAN: 'Librarian',
  },

  dashboard: {
    greeting: (name: string) => `Welcome, ${name}`,
    empty: 'The dashboard will show stat cards, today’s occupancy and overdue loans here.',
  },

  placeholder: {
    comingSoon: 'This page is coming in a later phase.',
  },

  publicHome: {
    title: 'TVTI Library',
    subtitle: 'Free seats and book search will appear here.',
    staffLogin: 'Staff login',
  },

  forbidden: {
    title: 'Not allowed',
    body: 'Your account does not have permission to open this page.',
    back: 'Back to dashboard',
  },

  // Friendly text for every backend error code (CLAUDE.md section 10).
  errors: {
    VALIDATION_FAILED: 'Some fields are not valid. Check them and try again.',
    NOT_FOUND: 'We could not find that.',
    UNAUTHORIZED: 'Wrong email or password.',
    FORBIDDEN: 'You do not have permission to do this.',
    MEMBER_INACTIVE: 'This member is suspended.',
    MEMBER_EXPIRED: 'This member’s library card has expired.',
    LOAN_LIMIT_REACHED: 'This member has reached their loan limit.',
    UNPAID_FINES: 'This member has unpaid fines.',
    COPY_NOT_AVAILABLE: 'This copy is not available.',
    NO_OPEN_LOAN: 'This copy is not on loan.',
    RENEW_LIMIT_REACHED: 'This loan cannot be renewed again.',
    LOAN_OVERDUE: 'Overdue loans cannot be renewed.',
    BOOK_HAS_HISTORY: 'This book has loan history and cannot be deleted.',
    DUPLICATE_BARCODE: 'A copy with this barcode already exists.',
    DUPLICATE_ISBN: 'A book with this ISBN already exists.',
    DEVICE_UNKNOWN: 'Unknown device.',
    ACCOUNT_LOCKED: 'Too many failed logins. Try again in 15 minutes.',
    NETWORK: 'Cannot reach the server. Check the connection.',
    UNKNOWN: 'Something went wrong. Please try again.',
  },
} as const;

export type ErrorCode = keyof typeof strings.errors;
