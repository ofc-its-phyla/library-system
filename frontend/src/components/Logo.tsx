import { strings } from '../lib/strings';

/** Ethiopian Technical Excellence Institute logo (public/tvti-logo.png, white background). */
export function Logo({ className = '' }: { className?: string }) {
  return <img src="/tvti-logo.png" alt={strings.logoAlt} className={className} />;
}
