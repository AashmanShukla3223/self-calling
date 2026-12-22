import FeatureCard from '../components/FeatureCard';

const FEATURES = [
  {
    icon: 'call',
    title: 'Self-call identities',
    text: 'Save identities with their own name, number and voice. The active one is what your dialer shows when the call comes in.',
  },
  {
    icon: 'clock',
    title: 'Scheduled calls',
    text: 'Ring after a delay, or at a specific date and time. Future rings come back after a reboot; a ring time that passed while the phone was off is dropped, not rung late. Exact timing needs exact-alarm access - otherwise Android may ring up to ~15 seconds late.',
  },
  {
    icon: 'message',
    title: 'SMS auto-reply',
    text: "Auto-reply to incoming texts, for everyone or per contact via matching identities, with optional keyword triggers. Replies show as pending, then sent or failed; 'delivered' only appears if your carrier sends a delivery report.",
  },
  {
    icon: 'mic',
    title: 'Voice in call',
    text: 'Pick what plays into a connected call: live mic, a looping audio file, a recorded clip or a radio station. Each identity remembers its own choice.',
  },
  {
    icon: 'radio',
    title: 'FM-style radio',
    text: 'Build your own stations from an intro, five ads, a company song and a pool of songs. The show plays into the call, with controls in the notification.',
  },
  {
    icon: 'bolt',
    title: 'Shortcuts & presets',
    text: 'Chain incoming calls, SMS messages and outgoing calls with delays between steps. Run the whole thing with one tap.',
  },
  {
    icon: 'widget',
    title: 'Home-screen widgets',
    text: 'Pin a shortcut set to your home screen and run the chain with one tap.',
  },
  {
    icon: 'record',
    title: 'Call recording',
    text: "Auto-record answered self-calls as 48 kHz WAV files in the app. Live mic mode records your voice; Audio file and Radio modes record the other side. It pauses on hold. It's the app's own recorder, by the way - an app like this can't flip the dialer's Record button.",
  },
  {
    icon: 'video',
    title: 'Video self-calls',
    text: "Add live video to a self-call; a full-screen video view opens when the call connects. That depends on the dialer asking for video: Google and AOSP dialers do, Samsung's InCallUI doesn't.",
  },
  {
    icon: 'timer',
    title: 'Auto-answer & auto-end',
    text: 'Auto-answer an incoming simulated call after a delay (Android 8+), and end a connected call by itself after 30 seconds, 1 minute or 5 minutes.',
  },
  {
    icon: 'backup',
    title: 'Backup & restore',
    text: 'Export presets, shortcut sets, FM stations and your active selections to a JSON file, and restore them later. Imports are checked before anything gets replaced.',
  },
  {
    icon: 'shield',
    title: 'Private by design',
    text: "No account, no ads, no trackers, and no network permission in the Android app. Numbers, logs, recordings, radio audio and settings stay in the app's own storage.",
  },
];

export default function Features() {
  return (
    <section className="section" id="features">
      <div className="container">
        <header className="section__head">
          <span className="overline">Features</span>
          <h2>What a self call can do</h2>
          <p>
            Made for testing, recording, demos, and the simple joy of a phone
            talking to itself. Everything stays in the app on your device.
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
