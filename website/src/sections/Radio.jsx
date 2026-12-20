const QUEUE = [
  ['Intro', 'station ident'],
  ['Songs ×5', 'shuffled from the pool'],
  ['Ads ×5', 'five ad slots'],
  ['Intro', 'station ident'],
  ['Songs ×5', 'shuffled again'],
  ['Company song', 'the station anthem'],
  ['Next station', 'tunes in automatically'],
];

export default function Radio() {
  return (
    <section className="section section--alt radio" id="radio" aria-labelledby="radio-title">
      <div className="container radio__grid">
        <div className="radio__copy">
          <header className="section__head section__head--flush">
            <span className="overline">FM Radio</span>
            <h2 id="radio-title">A radio station inside your call</h2>
            <p>
              FM Radio is one of Self Calling&rsquo;s most distinctive features:
              a simulated broadcast assembled from your own audio and played
              into the self-call. It is an FM-style experience, not a hardware
              FM tuner.
            </p>
          </header>

          <ul className="radio__facts">
            <li>
              <strong>Stations are &ldquo;FM companies&rdquo;.</strong> Each one
              keeps an intro, five ad slots, a company song and a pool of songs.
            </li>
            <li>
              <strong>The show follows a script.</strong> Intro, five shuffled
              songs, five ads, another intro, five more songs, the company song
              &mdash; then the next station tunes in.
            </li>
            <li>
              <strong>You supply the audio.</strong> Import songs,
              announcements and ads. Optional text fallbacks can be rendered to
              speech with Android&rsquo;s text-to-speech engine.
            </li>
            <li>
              <strong>It lives in the call.</strong> Playback starts when a
              self-call connects and uses the call&rsquo;s voice audio path. The
              ongoing notification keeps play/pause, next track and next station
              within reach.
            </li>
            <li>
              <strong>No antenna required.</strong> There is no FM receiver, no
              antenna and no internet streaming &mdash; just local audio arranged
              like a radio broadcast.
            </li>
          </ul>
        </div>

        <aside className="radio__board" aria-label="Diagram of the FM broadcast order">
          <div className="radio__board-top">
            <span className="radio__onair">
              <span className="radio__dot" aria-hidden="true" />
              On air
            </span>
            <span className="radio__band" aria-hidden="true">
              FM &middot; SIMULATED
            </span>
          </div>
          <p className="radio__station">
            Your FM company <span>tuned</span>
          </p>
          <ol className="radio__queue">
            {QUEUE.map(([label, note], index) => (
              <li key={`${label}-${index}`}>
                <span className="radio__queue-num" aria-hidden="true">
                  {String(index + 1).padStart(2, '0')}
                </span>
                <span className="radio__queue-label">{label}</span>
                <small>{note}</small>
              </li>
            ))}
          </ol>
          <p className="radio__board-note">
            A diagram of the broadcast order &mdash; not an app screenshot.
          </p>
        </aside>
      </div>
    </section>
  );
}
