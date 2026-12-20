const STEPS = [
  {
    title: 'Allow what you use',
    text: 'Calling, microphone, SMS and notification permissions are requested only when a feature needs them. Long scheduled rings also need exact-alarm access; without it, Android may ring up to ~15 seconds late.',
  },
  {
    title: 'Choose identity and voice',
    text: 'Pick a preset with its name and number, then decide what the call should play: live microphone, an audio file, a radio station or silence.',
  },
  {
    title: 'Start or schedule',
    text: 'Tap Start Self Call, simulate an incoming ring, or schedule it for later. Future rings are restored after a reboot; a ring time that passed while the phone was off is dropped.',
  },
];

export default function HowItWorks() {
  return (
    <section className="section section--alt" id="how">
      <div className="container">
        <header className="section__head">
          <span className="overline">How it works</span>
          <h2>Three steps to a self call</h2>
          <p>
            On Android 6&ndash;7 you also enable the calling account once under
            Settings &rarr; Calling accounts. Android 8 and newer need no
            manual toggle.
          </p>
        </header>
        <ol className="steps">
          {STEPS.map((step, index) => (
            <li className="step" key={step.title}>
              <span className="step__num">{index + 1}</span>
              <h3>{step.title}</h3>
              <p>{step.text}</p>
            </li>
          ))}
        </ol>
        <p className="steps__note">
          Calls render in your phone&rsquo;s own dialer, so the exact call screen
          depends on the dialer app. Older Samsung and MIUI dialers are the most
          quirky.
        </p>
      </div>
    </section>
  );
}
