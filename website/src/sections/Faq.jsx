const ITEMS = [
  {
    q: 'Why does the app ask for phone, microphone, or SMS permissions?',
    a: 'Permissions are requested only when you use the feature that needs them: phone permissions for native Telecom calls, microphone for live-mic loopback or call recording, and SMS only for SMS auto-reply. There is no internet permission.',
  },
  {
    q: 'Does it work on Android 6 or 7?',
    a: 'Yes, Android 6.0 (API 23) and newer are supported. On Android 6–7 only, you must enable the calling account once under Settings → Calling accounts → Self Calling. Android 8+ requires no manual toggle.',
  },
  {
    q: 'Why does video calling look different on Samsung phones?',
    a: 'Samsung One UI InCallUI does not drive third-party video providers, so video calls open the app’s own video screen on top of the call. Google/AOSP dialers use the native video UI.',
  },
  {
    q: 'Can I record calls with the dialer’s built-in Record button?',
    a: 'Android does not let a ConnectionService enable the system dialer’s Record button. Instead, enable Settings → Auto-record calls to save answered calls locally as 48 kHz WAV files.',
  },
  {
    q: 'How accurate are long delayed calls?',
    a: 'Short waits fire immediately. For long delays, the app asks for exact-alarm access; if you decline, Android falls back to an inexact alarm that may ring up to ~15 seconds late.',
  },
];

export default function Faq() {
  return (
    <section className="section" id="faq">
      <div className="container">
        <div className="section__head">
          <span className="overline">Permissions &amp; compatibility</span>
          <h2>Good to know before you install</h2>
        </div>
        <div className="faq-grid">
          {ITEMS.map((item) => (
            <details className="faq-item" key={item.q}>
              <summary>{item.q}</summary>
              <p>{item.a}</p>
            </details>
          ))}
        </div>
      </div>
    </section>
  );
}
