import FeatureCard from '../components/FeatureCard';

const FEATURES = [
  {
    icon: 'call',
    title: 'Self-call identities',
    text: 'Keep several calling profiles, each with its own number, voice and presets.',
  },
  {
    icon: 'clock',
    title: 'Scheduled calls',
    text: 'Ring yourself at an exact time or inside a window. Schedules survive reboots and fire exactly once.',
  },
  {
    icon: 'message',
    title: 'SMS auto-reply',
    text: 'Answer incoming texts automatically, with sent and delivered status for every reply.',
  },
  {
    icon: 'mic',
    title: 'Voice in call',
    text: 'Hear your live microphone, a looping audio file or a recorded clip during the call.',
  },
  {
    icon: 'radio',
    title: 'Radio stations',
    text: 'Chain songs into stations and play them into the call, hands free.',
  },
  {
    icon: 'bolt',
    title: 'Shortcuts & presets',
    text: 'One-tap flows, reusable presets and a home-screen widget for your favourite setups.',
  },
  {
    icon: 'record',
    title: 'Call recording',
    text: 'Record calls at 48 kHz, then replay, share or clear them whenever you like.',
  },
  {
    icon: 'shield',
    title: 'Private by design',
    text: 'No account and no cloud. Your numbers, logs and recordings stay on your device.',
  },
];

export default function Features() {
  return (
    <section className="section" id="features">
      <div className="container">
        <header className="section__head">
          <span className="overline">Features</span>
          <h2>Everything a self call needs</h2>
          <p>
            Built for testing, recording, demos and just having your phone talk
            to itself - without handing your data to anyone.
          </p>
        </header>
        <div className="features">
          {FEATURES.map((feature) => (
            <FeatureCard key={feature.title} icon={feature.icon} title={feature.title}>
              {feature.text}
            </FeatureCard>
          ))}
        </div>
      </div>
    </section>
  );
}
