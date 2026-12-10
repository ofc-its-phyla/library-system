import type { Role } from '../lib/roles';
import type { ErrorCode } from '../lib/strings';

export interface User {
  id: number;
  fullName: string;
  email: string;
  role: Role;
  active: boolean;
  lastLoginAt: string | null;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: 'Bearer';
  expiresIn: number;
  user: User;
}

/** Error body from the backend GlobalExceptionHandler (CLAUDE.md section 10). */
export interface ApiErrorBody {
  status: number;
  code: string;
  message: string;
  path: string;
  timestamp: string;
}

export interface AppError {
  code: ErrorCode;
  /** Friendly text from strings.ts, safe to show to the user. */
  message: string;
  status?: number;
}
