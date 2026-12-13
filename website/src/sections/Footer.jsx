import Logo from '../components/Logo';
import { REPO_URL } from './Header';

export default function Footer() {
  return (
    <footer className="footer">
      <div className="container footer__inner">
        <div className="footer__brand">
          <Logo size={24} />
          <span>Self Calling</span>
        </div>
        <p className="footer__note">
          Made for Android. Everything stays on your device.
        </p>
        <nav className="footer__links" aria-label="Footer">
          <a href={REPO_URL} target="_blank" rel="noreferrer">
            GitHub
          </a>
          <a href={`${REPO_URL}/releases`} target="_blank" rel="noreferrer">
            Releases
          </a>
          <a href={`${REPO_URL}/issues`} target="_blank" rel="noreferrer">
            Issues
          </a>
        </nav>
      </div>
    </footer>
  );
}
