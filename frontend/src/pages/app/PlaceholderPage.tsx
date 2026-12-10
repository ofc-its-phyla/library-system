import { strings } from '../../lib/strings';

/** Stand-in for pages built in later phases. */
export function PlaceholderPage({ title }: { title: string }) {
  return (
    <section>
      <h1 className="text-2xl font-semibold text-primary">{title}</h1>
      <div className="mt-4 rounded border border-gray-200 bg-surface p-6 text-gray-700">
        {strings.placeholder.comingSoon}
      </div>
    </section>
  );
}
