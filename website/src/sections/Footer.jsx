import Logo from '../components/Logo';
import { REPO_URL } from './Header';

export default function Footer() {
  return (
    <footer className="footer">
      <div className="container footer__inner">
        <div className="footer__brand">
          <Logo size={24} decorative />
          <span>Self Calling</span>
        </div>
        <p className="footer__note">Made for Android. Your app data stays on your device.</p>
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
        <p className="footer__privacy">
          The Self Calling Android app stores its data locally and has no
          network permission. This website loads the Roboto typeface from Google
          Fonts, which requests files from Google&rsquo;s servers.
        </p>
      </div>
    </footer>
  );
}
