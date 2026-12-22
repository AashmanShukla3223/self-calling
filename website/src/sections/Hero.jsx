import PhoneMockup from '../components/PhoneMockup';
import { REPO_URL, RELEASES_URL } from './Header';

export default function Hero() {
  return (
    <section className="hero" id="top">
      <div className="container hero__grid">
        <div className="hero__copy">
          <span className="eyebrow-chip">
            <span className="eyebrow-chip__dot" />
            Open source &middot; Android &middot; No account
          </span>
          <h1>
            Call yourself.
            <br />
            <span className="accent">Yes, really.</span>
          </h1>
          <p className="hero__lead">
            Self Calling makes your phone call itself through Android&rsquo;s
            real calling system, so the call shows up in your actual dialer
            instead of some fake popup. Schedule a ring, auto-reply to a text,
            or play a voice clip, a recording or a simulated FM radio station
            into the call. No account, no cloud, no internet permission.
          </p>
          <div className="hero__actions">
            <a className="btn btn--primary" href={RELEASES_URL}>
              Get Self Calling
            </a>
            <a
              className="btn btn--outline"
              href={REPO_URL}
              target="_blank"
              rel="noreferrer"
            >
              Read the source
            </a>
          </div>
          <ul className="hero__meta">
            <li>Free &amp; open source</li>
            <li>Android 6.0+</li>
            <li>Signed releases</li>
          </ul>
        </div>
        <div className="hero__phone">
          <div className="hero__glow" />
          <PhoneMockup />
        </div>
      </div>
    </section>
  );
}
