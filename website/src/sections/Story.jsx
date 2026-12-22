const PHILOSOPHY = [
  {
    label: 'Input',
    title: 'Dissatisfaction',
    text: "Self-calling apps already existed. Their interfaces and overall execution just didn't deliver what I wanted.",
  },
  {
    label: 'Process',
    title: 'Experiment & refine',
    text: 'Try something, build it, test it on a phone, refine it, repeat. AI-assisted development is part of that loop.',
  },
  {
    label: 'Output',
    title: 'Self Calling',
    text: 'An Android app that places self-calls through the native Telecom stack. Still growing.',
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
          <h2 id="story-title">Why I built Self Calling</h2>
          <p>
            Short version: the self-calling apps I tried weren&rsquo;t good
            enough. It started as a reaction to that and somehow turned into a
            much bigger Android app.
          </p>
        </header>

        <ol className="story__chapters">
          <li className="story__chapter">
            <span className="story__marker" aria-hidden="true">
              01
            </span>
            <div className="story__body">
              <span className="story__kicker">Chapter 1 &middot; Dissatisfaction</span>
              <h3>Better was possible, so I built it</h3>
              <p>
                I started this because the self-calling apps I tried
                weren&rsquo;t cutting it. The interfaces felt off, and the
                overall execution fell short of the idea.
              </p>
              <p>
                So instead of living with that, I built my own.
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
              <h3>Built with AI in the loop</h3>
              <p>
                AI is part of how this got made. It helped me explore
                approaches, draft code and iterate until the idea turned into an
                actual Android app. Think of it as a tool and a collaborator.
              </p>
              <p>
                To be clear: AI didn&rsquo;t invent the whole product on its
                own, and it didn&rsquo;t make every decision. I shaped it around
                the original idea, and the assisted development process helped
                me build and refine it.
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
                The easiest way to describe how I build: a problem goes in, a
                working Android app comes out.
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
              <h3>It grew way past one call</h3>
              <p>
                One call was never going to be the whole app. The same
                foundation now covers scheduled calls, messaging, audio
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
              <h3>Still being tested, fixed and tweaked</h3>
              <p>The first working version was the start, not the finish line. Most of the work now goes into:</p>
              <ul className="improvements">
                {IMPROVEMENTS.map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>
              <p className="story__aside">
                The December 15, 2026 Material 2015 &times; 2018 redesign
                (v1.7.0) and the reliability pass that followed (v1.7.1) are
                part of that ongoing work.
              </p>
            </div>
          </li>
        </ol>
      </div>
    </section>
  );
}
