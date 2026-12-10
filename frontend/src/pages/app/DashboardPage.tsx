import { useAuth } from '../../hooks/useAuth';
import { strings } from '../../lib/strings';

export function DashboardPage() {
  const { user } = useAuth();
  return (
    <section>
      <h1 className="text-2xl font-semibold text-primary">
        {strings.dashboard.greeting(user?.fullName ?? '')}
      </h1>
      <div className="mt-4 rounded border border-gray-200 bg-surface p-6 text-gray-700">
        {strings.dashboard.empty}
      </div>
    </section>
  );
}
