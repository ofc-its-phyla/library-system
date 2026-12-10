import { z } from 'zod';
import { strings } from '../../lib/strings';

export const loginSchema = z.object({
  email: z.string().trim().email(strings.login.emailInvalid),
  password: z.string().min(1, strings.login.passwordRequired),
});

export type LoginForm = z.infer<typeof loginSchema>;
