import { RELEASES_URL, REPO_URL } from './Header';

export default function Download() {
  return (
    <section className="section" id="download">
      <div className="container">
        <div className="download">
          <span className="overline">Download</span>
          <h2>Put your phone on the line</h2>
          <p>
            Grab the latest signed release for Android 6.0 and newer. The source
            is on GitHub, with a separate F-Droid flavor for reproducible builds.
          </p>
          <div className="download__actions">
            <a
              className="btn btn--primary"
              href={RELEASES_URL}
              target="_blank"
              rel="noreferrer"
            >
              Download from GitHub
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
            <li className="chip">Signed APKs</li>
            <li className="chip">No account</li>
            <li className="chip">Data stays on device</li>
          </ul>
        </div>
      </div>
    </section>
  );
}
