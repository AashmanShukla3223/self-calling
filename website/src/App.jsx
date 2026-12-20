import Header from './sections/Header';
import Hero from './sections/Hero';
import Story from './sections/Story';
import Features from './sections/Features';
import Radio from './sections/Radio';
import Screenshots from './sections/Screenshots';
import HowItWorks from './sections/HowItWorks';
import Download from './sections/Download';
import Footer from './sections/Footer';

export default function App() {
  return (
    <>
      <a className="skip-link" href="#main">
        Skip to content
      </a>
      <Header />
      <main id="main" tabIndex={-1}>
        <Hero />
        <Story />
        <Features />
        <Radio />
        <Screenshots />
        <HowItWorks />
        <Download />
      </main>
      <Footer />
    </>
  );
}
