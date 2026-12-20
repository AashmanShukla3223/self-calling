import homeShot from '../assets/screenshots/home.png';
import presetsShot from '../assets/screenshots/presets.png';
import settingsShot from '../assets/screenshots/settings.png';
import logShot from '../assets/screenshots/log.png';
import shortcutsShot from '../assets/screenshots/shortcuts.png';

const SHOTS = [
  {
    src: homeShot,
    title: 'Home',
    caption: 'Active identity and system status at a glance.',
    alt: 'Self Calling home screen showing the active identity card and the status of the Telecom account, place-call permission and microphone.',
  },
  {
    src: presetsShot,
    title: 'Presets',
    caption: 'Identities with their own names and numbers.',
    alt: 'Presets list with several caller identities, each showing a name and phone number, and a check mark on the active one.',
  },
  {
    src: settingsShot,
    title: 'Settings',
    caption: 'Call timing, auto-end, auto-answer and more.',
    alt: 'Settings screen with caller identity controls, call timing options and auto-end options.',
  },
  {
    src: logShot,
    title: 'Self-call log',
    caption: 'Incoming and outgoing self-calls, with durations.',
    alt: 'Self-call log listing outgoing and incoming self-calls with their dates and durations.',
  },
  {
    src: shortcutsShot,
    title: 'Shortcut sets',
    caption: 'Chain calls, SMS and outgoing steps. Shown here in its empty state.',
    alt: 'Shortcut sets screen in its empty state with the message “No shortcut sets yet” and a New Set button.',
  },
];

export default function Screenshots() {
  return (
    <section className="section shots" id="screenshots" aria-labelledby="shots-title">
      <div className="container">
        <header className="section__head">
          <span className="overline">Screenshots</span>
          <h2 id="shots-title">Inside the app</h2>
          <p>
            Real screens from the Android application &mdash; no mockups passing
            as the product.
          </p>
        </header>

        <div className="shots__grid">
          {SHOTS.map((shot) => (
            <figure className="shot" key={shot.title}>
              <img
                src={shot.src}
                alt={shot.alt}
                width="720"
                height="1280"
                loading="lazy"
                decoding="async"
              />
              <figcaption>
                <strong>{shot.title}</strong>
                <span>{shot.caption}</span>
              </figcaption>
            </figure>
          ))}
        </div>
        <p className="shots__note">
          Captured from the Android app. The interface keeps evolving, so small
          details may differ from the latest release.
        </p>
      </div>
    </section>
  );
}
