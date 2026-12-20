import FeatureCard from '../components/FeatureCard';

const FEATURES = [
  {
    icon: 'call',
    title: 'Self-call identities',
    text: 'Save caller identities with a display name, number and voice source. The active identity is what the native dialer shows when the call comes in.',
  },
  {
    icon: 'clock',
    title: 'Scheduled calls',
    text: 'Ring after a delay or at a chosen date and time. Future rings are restored after a reboot; exact timing needs exact-alarm access, otherwise Android may ring up to ~15 seconds late. A time that passed while the phone was off is dropped, not rung late.',
  },
  {
    icon: 'message',
    title: 'SMS auto-reply',
    text: 'Reply automatically to incoming texts, for every sender or per contact through matching identities, with optional keyword triggers. Replies are logged as pending, then sent or failed; delivered or delivery failed appears only when the carrier provides a delivery report.',
  },
  {
    icon: 'mic',
    title: 'Voice in call',
    text: 'Choose what plays into a connected call: live microphone, a looping audio file, a recorded clip or a radio station. The choice is stored per identity.',
  },
  {
    icon: 'radio',
    title: 'FM-style radio',
    text: 'Build simulated stations from an intro, five ads, a company song and a song pool. The show plays into the call with notification controls.',
  },
  {
    icon: 'bolt',
    title: 'Shortcuts & presets',
    text: 'Chain simulated incoming calls, SMS messages and outgoing calls with per-step delays. Run a chain with one tap and reuse identities as presets.',
  },
  {
    icon: 'widget',
    title: 'Home-screen widgets',
    text: 'Pin a shortcut set to the home screen and run the whole chain with one tap.',
  },
  {
    icon: 'record',
    title: 'Call recording',
    text: "Auto-record answered self-calls as 48 kHz WAV files in the app. Live microphone mode records your voice; Audio file and Radio modes record the other side's audio. It pauses on hold, and it is the app's own recorder - the dialer's Record button is not something the app can enable.",
  },
  {
    icon: 'video',
    title: 'Video self-calls',
    text: "Add live video to a self-call; a full-screen video view opens when the call connects. Video depends on the dialer querying the video provider - Google/AOSP dialers do, Samsung's InCallUI does not.",
  },
  {
    icon: 'timer',
    title: 'Auto-answer & auto-end',
    text: 'Auto-answer a simulated incoming call after a delay (Android 8+), and end a connected call automatically after 30 seconds, 1 minute or 5 minutes.',
  },
  {
    icon: 'backup',
    title: 'Backup & restore',
    text: 'Export presets, shortcut sets, FM stations and the active selections to a JSON file, then restore them later. The import is validated before anything is replaced.',
  },
  {
    icon: 'shield',
    title: 'Private by design',
    text: "No account, no ads, no trackers and no network permission in the Android app. Numbers, logs, recordings, radio audio and settings stay in the app's local storage.",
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
            to itself - with the data kept in the app on your device.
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
