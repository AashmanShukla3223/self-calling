const PHILOSOPHY = [
  {
    label: 'Input',
    title: 'Dissatisfaction',
    text: 'Self-calling apps already existed, but their interfaces and overall execution did not deliver the experience that was wanted.',
  },
  {
    label: 'Process',
    title: 'Experiment & refine',
    text: 'Experimentation, AI-assisted development, implementation, testing and repeated refinement.',
  },
  {
    label: 'Output',
    title: 'Self Calling',
    text: 'An Android application that places self-calls through the native Telecom stack and keeps growing.',
  },
];

const EVOLUTION = [
  {
    title: 'Self-call identities',
    text: 'Presets with their own name, number and voice source.',
  },
  {
    title: 'Scheduled calls',
    text: 'Ring after a delay or at a chosen date and time.',
  },
  {
    title: 'SMS auto-replies',
    text: 'Per-identity replies with optional keyword triggers.',
  },
  {
    title: 'Audio in call',
    text: 'Live microphone, looping audio files or recorded clips.',
  },
  {
    title: 'Simulated FM radio',
    text: 'Broadcast-style stations assembled from your own audio.',
  },
  {
    title: 'Call recording',
    text: '48 kHz WAV recordings of answered self-calls.',
  },
  {
    title: 'Shortcuts & presets',
    text: 'Chained call, SMS and outgoing steps, saved for reuse.',
  },
  {
    title: 'Home-screen widgets',
    text: 'Run a shortcut set with a single tap.',
  },
];

const IMPROVEMENTS = [
  'Bug fixing',
  'Testing',
  'Android compatibility',
  'UI refinement',
  'Reliability',
  'The overall user experience',
];

export default function Story() {
  return (
    <section className="section section--alt story" id="story" aria-labelledby="story-title">
      <div className="container">
        <header className="section__head">
          <span className="overline">Origin story</span>
          <h2 id="story-title">The Story Behind Self Calling</h2>
          <p>
            Self Calling exists because the available self-calling apps were not
            good enough. What began as a reaction to those limits grew into a
            much larger Android application.
          </p>
        </header>

        <ol className="story__chapters">
          <li className="story__chapter">
            <span className="story__marker" aria-hidden="true">
              01
            </span>
            <div className="story__body">
              <span className="story__kicker">Chapter 1 &middot; Dissatisfaction</span>
              <h3>Better was possible, so it was built</h3>
              <p>
                The project began with dissatisfaction. The self-calling apps
                available to the developer did not provide the experience they
                wanted: the interfaces were disappointing, and the overall
                execution fell short of the idea.
              </p>
              <p>
                Instead of accepting those limitations, the developer decided
                to create a better solution.
              </p>
            </div>
          </li>

          <li className="story__chapter">
            <span className="story__marker" aria-hidden="true">
              02
            </span>
            <div className="story__body">
              <span className="story__kicker">
                Chapter 2 &middot; The development approach
              </span>
              <h3>AI as a development tool and collaborator</h3>
              <p>
                AI became part of the process as a development tool and
                collaborator. AI-assisted development helped turn the original
                idea into an actual Android application: exploring approaches,
                drafting code and iterating through implementation.
              </p>
              <p>
                AI did not independently invent the entire product, and it did
                not make every product decision. The result is a product shaped
                by the original idea, the developer behind it and the assisted
                development process.
              </p>
            </div>
          </li>

          <li className="story__chapter">
            <span className="story__marker" aria-hidden="true">
              03
            </span>
            <div className="story__body">
              <span className="story__kicker">
                Chapter 3 &middot; Input &rarr; Process &rarr; Output
              </span>
              <h3>The project in three stages</h3>
              <p>
                The developer&rsquo;s product philosophy is easiest to describe
                as a sequence: a problem goes in, a working Android app comes
                out.
              </p>
              <div className="philosophy">
                {PHILOSOPHY.map((step) => (
                  <div className="philosophy__step" key={step.label}>
                    <span className="philosophy__label">{step.label}</span>
                    <h4>{step.title}</h4>
                    <p>{step.text}</p>
                  </div>
                ))}
              </div>
            </div>
          </li>

          <li className="story__chapter">
            <span className="story__marker" aria-hidden="true">
              04
            </span>
            <div className="story__body">
              <span className="story__kicker">Chapter 4 &middot; Evolution</span>
              <h3>The concept expanded far beyond one call</h3>
              <p>
                The original concept grew into a feature-rich application. The
                same foundation now covers scheduled calls, messaging, audio
                playback, radio, recording, automation and home-screen tools.
              </p>
              <ul className="evolution">
                {EVOLUTION.map((item) => (
                  <li className="evolution__item" key={item.title}>
                    <strong>{item.title}</strong>
                    <span>{item.text}</span>
                  </li>
                ))}
              </ul>
            </div>
          </li>

          <li className="story__chapter">
            <span className="story__marker" aria-hidden="true">
              05
            </span>
            <div className="story__body">
              <span className="story__kicker">
                Chapter 5 &middot; Continuous improvement
              </span>
              <h3>Still being tested, fixed and refined</h3>
              <p>Development did not stop at the first working version. The ongoing focus is:</p>
              <ul className="improvements">
                {IMPROVEMENTS.map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>
              <p className="story__aside">
                The December 15, 2026 Material 2015 &times; 2018 redesign
                (v1.7.0) and the reliability pass that followed are part of
                this ongoing work.
              </p>
            </div>
          </li>
        </ol>

        <p className="story__placeholder">
          Editable placeholder: personal details such as the first apps that
          fell short, the first device and the date the project began.
        </p>
      </div>
    </section>
  );
}
