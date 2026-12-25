import { RELEASES_URL, REPO_URL } from './Header';

export default function Download() {
  return (
    <section className="section" id="download">
      <div className="container">
        <div className="download">
          <span className="overline">Download · v1.7.2</span>
          <h2>Put your phone on the line</h2>
          <p>
            Grab the latest signed APK (~840 KB) for Android 6.0+ from GitHub
            Releases. No Google Play listing yet, and the F-Droid submission is
            in review.
          </p>
          <div className="download__actions">
            <a
              className="btn btn--primary"
              href={RELEASES_URL}
              target="_blank"
              rel="noreferrer"
            >
              Download v1.7.2 APK
            </a>
            <a
              className="btn btn--outline"
              href={REPO_URL}
              target="_blank"
              rel="noreferrer"
            >
              Browse the repository
            </a>
          </div>
          <ul className="download__chips">
            <li className="chip">Android 6.0+</li>
            <li className="chip">~840 KB APK</li>
            <li className="chip">Signed releases</li>
            <li className="chip">No third-party libs</li>
            <li className="chip">Zero network permission</li>
          </ul>
          <p className="download__note">
            Both the app and this website make zero third-party tracking or font
            requests. Verify release APKs using GitHub Releases checksums.
          </p>
        </div>
      </div>
    </section>
  );
}
