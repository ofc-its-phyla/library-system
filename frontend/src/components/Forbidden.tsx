import { Link } from 'react-router';
import { strings } from '../lib/strings';

export function Forbidden() {
  return (
    <div className="mx-auto max-w-md rounded border border-gray-200 bg-surface p-6 text-center">
      <h1 className="text-xl font-semibold text-primary">{strings.forbidden.title}</h1>
      <p className="mt-2 text-gray-700">{strings.forbidden.body}</p>
      <Link to="/app" className="mt-4 inline-block font-medium text-primary underline">
        {strings.forbidden.back}
      </Link>
    </div>
  );
}
