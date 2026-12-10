export type Role = 'ADMIN' | 'LIBRARIAN';

export const STAFF_ROLES: readonly Role[] = ['ADMIN', 'LIBRARIAN'];
export const ADMIN_ONLY: readonly Role[] = ['ADMIN'];

export function hasRole(role: Role | undefined, allowed: readonly Role[]): boolean {
  return role !== undefined && allowed.includes(role);
}
