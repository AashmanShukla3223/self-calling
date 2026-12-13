const STEPS = [
  {
    title: 'Allow what you use',
    text: 'Permissions are asked per feature, only when it needs them - calling, microphone, SMS, notifications.',
  },
  {
    title: 'Pick an identity',
    text: 'Choose the number, the voice source and any presets for this call.',
  },
  {
    title: 'Start or schedule',
    text: 'Tap Start Self Call now, or let a schedule ring you later. Every scheduled call is restored after a reboot.',
  },
];

export default function HowItWorks() {
  return (
    <section className="section section--alt" id="how">
      <div className="container">
        <header className="section__head">
          <span className="overline">How it works</span>
          <h2>Three steps to a self call</h2>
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
      </div>
    </section>
  );
}
