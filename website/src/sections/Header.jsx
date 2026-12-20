import { useEffect, useRef, useState } from 'react';
import Logo from '../components/Logo';

export const REPO_URL = 'https://github.com/AashmanShukla3223/self-calling';
export const RELEASES_URL = `${REPO_URL}/releases`;

const NAV_LINKS = [
  { href: '#story', label: 'Story' },
  { href: '#features', label: 'Features' },
  { href: '#radio', label: 'FM Radio' },
  { href: '#screenshots', label: 'Screenshots' },
  { href: '#how', label: 'How it works' },
  { href: '#download', label: 'Download' },
];

export default function Header() {
  const [open, setOpen] = useState(false);
  const toggleRef = useRef(null);

  useEffect(() => {
    if (!open) return undefined;
    const onKeyDown = (event) => {
      if (event.key === 'Escape') {
        setOpen(false);
        toggleRef.current?.focus();
      }
    };
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [open]);

  const close = () => setOpen(false);

  return (
    <header className="appbar">
      <div className="container appbar__inner">
        <a className="brand" href="#top" onClick={close}>
          <Logo size={28} decorative />
          <span className="brand__name">Self Calling</span>
        </a>
        <nav className="appbar__nav" aria-label="Main">
          {NAV_LINKS.map((link) => (
            <a href={link.href} key={link.href}>
              {link.label}
            </a>
          ))}
        </nav>
        <a
          className="btn btn--ghost btn--small appbar__github"
          href={REPO_URL}
          target="_blank"
          rel="noreferrer"
        >
          GitHub
        </a>
        <button
          className="appbar__toggle"
          type="button"
          ref={toggleRef}
          aria-expanded={open}
          aria-controls="mobile-nav"
          aria-label={open ? 'Close navigation menu' : 'Open navigation menu'}
          onClick={() => setOpen((value) => !value)}
        >
          <svg viewBox="0 0 24 24" width="22" height="22" fill="currentColor" aria-hidden="true">
            {open ? (
              <path d="M18.3 5.71 12 12l6.3 6.29-1.41 1.42-6.3-6.3-6.3 6.3-1.41-1.42 6.3-6.29-6.3-6.3 1.41-1.42 6.3 6.3 6.3-6.3z" />
            ) : (
              <path d="M3 6h18v2H3V6zm0 5h18v2H3v-2zm0 5h18v2H3v-2z" />
            )}
          </svg>
        </button>
      </div>
      <div id="mobile-nav" className="appbar__mobile" hidden={!open}>
        <nav aria-label="Mobile main">
          {NAV_LINKS.map((link) => (
            <a href={link.href} key={link.href} onClick={close}>
              {link.label}
            </a>
          ))}
          <a
            className="appbar__mobile-github"
            href={REPO_URL}
            target="_blank"
            rel="noreferrer"
          >
            GitHub repository <span aria-hidden="true">&#8599;</span>
          </a>
        </nav>
      </div>
    </header>
  );
}
