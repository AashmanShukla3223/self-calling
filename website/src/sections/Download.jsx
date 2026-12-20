import { RELEASES_URL, REPO_URL } from './Header';

export default function Download() {
  return (
    <section className="section" id="download">
      <div className="container">
        <div className="download">
          <span className="overline">Download</span>
          <h2>Put your phone on the line</h2>
          <p>
            Grab the latest signed release for Android 6.0 and newer from
            GitHub Releases. Self Calling is not on Google Play. The F-Droid
            submission is pending review, so it is not available there yet.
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
            <li className="chip">No ads or trackers</li>
            <li className="chip">App data stays local</li>
          </ul>
          <p className="download__note">
            The Android app has no network permission; its data stays on your
            device. This website is a separate thing and loads Google Fonts.
          </p>
        </div>
      </div>
    </section>
  );
}
