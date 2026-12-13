import Logo from '../components/Logo';

export const REPO_URL = 'https://github.com/AashmanShukla3223/self-calling';
export const RELEASES_URL = `${REPO_URL}/releases`;

export default function Header() {
  return (
    <header className="appbar">
      <div className="container appbar__inner">
        <a className="brand" href="#top">
          <Logo size={28} />
          <span className="brand__name">Self Calling</span>
        </a>
        <nav className="appbar__nav" aria-label="Main">
          <a href="#features">Features</a>
          <a href="#how">How it works</a>
          <a href="#download">Download</a>
        </nav>
        <a
          className="btn btn--ghost btn--small"
          href={REPO_URL}
          target="_blank"
          rel="noreferrer"
        >
          GitHub
        </a>
      </div>
    </header>
  );
}
