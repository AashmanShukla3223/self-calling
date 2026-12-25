import Header from './sections/Header';
import Hero from './sections/Hero';
import Features from './sections/Features';
import Screenshots from './sections/Screenshots';
import Radio from './sections/Radio';
import HowItWorks from './sections/HowItWorks';
import Faq from './sections/Faq';
import Story from './sections/Story';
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
        <Features />
        <Screenshots />
        <Radio />
        <HowItWorks />
        <Faq />
        <Story />
        <Download />
      </main>
      <Footer />
    </>
  );
}
