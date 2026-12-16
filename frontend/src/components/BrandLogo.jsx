import { Link } from 'react-router-dom';

function BrandLogo({ to = '/', variant = 'dark', subtitle = '', onClick }) {
  return (
    <Link
      className={`brand-lockup brand-${variant}`}
      to={to}
      onClick={onClick}
    >
      <span className="brand-emblem" aria-hidden="true">
        <span className="wave-bar b1" />
        <span className="wave-bar b2" />
        <span className="wave-bar b3" />
      </span>
      <span className="brand-text-group">
        <span className="brand-wordmark">
          UDAAN<span className="brand-dot">.</span>
        </span>
        {subtitle && <span className="brand-subtitle">{subtitle}</span>}
      </span>
    </Link>
  );
}

export default BrandLogo;
