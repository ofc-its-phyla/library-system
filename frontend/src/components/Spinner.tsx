import { strings } from '../lib/strings';

export function Spinner() {
  return (
    <div role="status" className="flex min-h-[40vh] items-center justify-center text-gray-600">
      {strings.loading}
    </div>
  );
}
