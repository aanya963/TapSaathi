
import { useState } from "react";
import "./App.css";

const CONFIG = {
  github: "https://github.com/aanya963/TapSaathi",
  apk: "https://github.com/aanya963/tapsaath-web/releases/download/v0.1.0/tapsaath.apk",
  youtube: "",
  apkReady: true,
};

const features = [
  {
    icon: "◎",
    title: "AI-powered screen understanding",
    description:
      "Understands what's on your phone screen and guides you through the next step, one action at a time.",
  },
  {
    icon: "♬",
    title: "Voice-first assistance",
    description:
      "Simply tell TapSaath what you want to do. Listen to instructions instead of struggling with unfamiliar menus.",
  },
  {
    icon: "▣",
    title: "Floating phone companion",
    description:
      "Stay supported while navigating other Android applications without constantly switching between apps.",
  },
  {
    icon: "अ",
    title: "Hindi & Hinglish",
    description:
      "Understand instructions in a familiar language, without complicated technical terminology.",
  },
  {
    icon: "◉",
    title: "Hands-free interaction",
    description:
      "Activate assistance using a wake word and receive spoken guidance throughout your task.",
  },
  {
    icon: "◇",
    title: "You're always in control",
    description:
      "TapSaath provides guidance rather than performing actions on your behalf. Screen sharing requires your permission.",
  },
];

const workflows = [
  {
    icon: "▧",
    title: "Send a photo",
    steps: [
      {
        instruction: "Open WhatsApp on your phone.",
        hindi: "अपने फोन में WhatsApp खोलें।",
        screen: "Locate the WhatsApp icon on your home screen.",
      },
      {
        instruction: "Open the conversation of the person you want to send a photo to.",
        hindi: "जिस व्यक्ति को फोटो भेजना है, उनकी चैट खोलें।",
        screen: "Choose a conversation from your chat list.",
      },
      {
        instruction: "Tap the attachment icon.",
        hindi: "अटैचमेंट वाले आइकन पर टैप करें।",
        screen: "Look for the paperclip or attachment icon.",
      },
      {
        instruction: "Select Gallery.",
        hindi: "गैलरी का विकल्प चुनें।",
        screen: "Your phone may display several attachment options.",
      },
      {
        instruction: "Choose the photo you want to share.",
        hindi: "वह फोटो चुनें जिसे आप भेजना चाहते हैं।",
        screen: "Select a photo from your gallery.",
      },
      {
        instruction: "Review your photo and tap Send.",
        hindi: "फोटो देखकर भेजने वाले बटन पर टैप करें।",
        screen: "Make sure the selected photo is correct.",
      },
    ],
  },
  {
    icon: "Aa",
    title: "Change phone text size",
    steps: [
      {
        instruction: "Open Settings on your phone.",
        hindi: "अपने फोन की सेटिंग्स खोलें।",
        screen: "Look for the gear-shaped Settings icon.",
      },
      {
        instruction: "Search for font size in Settings.",
        hindi: "सेटिंग्स में फ़ॉन्ट साइज़ खोजें।",
        screen: "Use the search bar in your Settings app.",
      },
      {
        instruction: "Open the font size option.",
        hindi: "फ़ॉन्ट साइज़ का विकल्प खोलें।",
        screen: "Your phone should display text size controls.",
      },
      {
        instruction: "Adjust the slider to a comfortable text size.",
        hindi: "स्लाइडर से अक्षरों का आकार अपनी सुविधा के अनुसार बदलें।",
        screen: "Preview the text before confirming your preference.",
      },
    ],
  },
  {
    icon: "◎",
    title: "Understand this screen",
    steps: [
      {
        instruction: "Look at the options currently visible on your screen.",
        hindi: "स्क्रीन पर दिख रहे विकल्पों को देखें।",
        screen: "TapSaath can explain unfamiliar interface elements.",
      },
      {
        instruction: "Choose the option that matches what you want to do.",
        hindi: "अपनी ज़रूरत के अनुसार सही विकल्प चुनें।",
        screen: "In the Android app, AI guidance uses the shared screen to suggest the next action.",
      },
    ],
  },
];

function Logo() {
  return (
    <a href="#home" className="logo">
      <span className="logo-mark">S</span>
      <span>TapSaath<span className="logo-dot">.</span></span>
    </a>
  );
}

function DownloadButton({ className = "" }) {
  if (!CONFIG.apkReady) {
    return (
      <button
        className={`button button-primary ${className}`}
        disabled
      >
        ↓ Android APK coming soon
      </button>
    );
  }

  return (
    <a
      href={CONFIG.apk}
      download="TapSaath.apk"
      className={`button button-primary ${className}`}
    >
      ↓ Download Android APK
    </a>
  );
}

function PhoneMockup() {
  return (
    <div className="phone-scene">
      <div className="phone-glow" />

      <div className="phone">
        <div className="phone-camera" />

        <div className="phone-screen">
          <div className="phone-status">
            <span>9:41</span>
            <span>● ▰ ▮</span>
          </div>

          <div className="phone-header">
            <span className="phone-logo">S</span>
            <strong>TapSaath</strong>
            <span className="phone-settings">⚙</span>
          </div>

          <p className="phone-eyebrow">YOUR PHONE COMPANION</p>

          <h2>What would you<br />like to do?</h2>

          <p className="phone-description">
            Tell me what you need help with.
          </p>

          <div className="phone-mic-area">
            <div className="phone-mic-ring">
              <div className="phone-mic">
                <svg
                  width="34"
                  height="34"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.8"
                  strokeLinecap="round"
                >
                  <rect x="9" y="2" width="6" height="12" rx="3" />
                  <path d="M5 10v2a7 7 0 0 0 14 0v-2M12 19v3M9 22h6" />
                </svg>
              </div>
            </div>

            <strong>Tap to speak</strong>
            <span className="phone-language">हिन्दी / Hinglish</span>
          </div>

          <p className="phone-small-label">TRY A TASK</p>

          {workflows.map((item) => (
            <div className="phone-task" key={item.title}>
              <span className="phone-task-icon">{item.icon}</span>
              <span>{item.title}</span>
              <span className="phone-chevron">›</span>
            </div>
          ))}

          <div className="phone-feature-box">
            <strong>Stay with you</strong>
            <div className="phone-feature-row">
              <span>▣<small>Floating</small></span>
              <span>◎<small>Screen</small></span>
              <span>♬<small>Hands-free</small></span>
            </div>
          </div>

          <div className="phone-bottom-bar" />
        </div>
      </div>

      <div className="floating-note note-top">
        <span className="note-icon">✦</span>
        <div>
          <strong>AI-powered guidance</strong>
          <small>Understands your screen</small>
        </div>
      </div>

      <div className="floating-note note-bottom">
        <span className="note-icon note-icon-green">✓</span>
        <div>
          <strong>One step at a time</strong>
          <small>At your own pace</small>
        </div>
      </div>

      <span className="mockup-caption">
        Illustrative Android app preview
      </span>
    </div>
  );
}

function InteractiveDemo() {
  const [selected, setSelected] = useState(0);
  const [step, setStep] = useState(0);
  const [language, setLanguage] = useState("en");
  const [completed, setCompleted] = useState(false);

  const workflow = workflows[selected];
  const current = workflow.steps[step];

  function selectTask(index) {
    setSelected(index);
    setStep(0);
    setCompleted(false);
  }

  function nextStep() {
    if (step === workflow.steps.length - 1) {
      setCompleted(true);
    } else {
      setStep((previous) => previous + 1);
    }
  }

  function reset() {
    setStep(0);
    setCompleted(false);
  }

  return (
    <section className="section demo-section" id="experience">
      <div className="container">
        <div className="section-heading centered">
          <span className="eyebrow">TRY IT YOURSELF</span>
          <h2>Experience guided assistance.</h2>
          <p>
            Explore how TapSaath breaks everyday smartphone
            tasks into simple, manageable steps.
          </p>
        </div>

        <div className="demo-layout">
          <div className="demo-sidebar">
            <span className="small-label">CHOOSE A TASK</span>

            {workflows.map((item, index) => (
              <button
                key={item.title}
                onClick={() => selectTask(index)}
                className={`demo-task ${
                  index === selected ? "active" : ""
                }`}
              >
                <span className="demo-task-icon">
                  {item.icon}
                </span>
                {item.title}
                <span className="demo-arrow">›</span>
              </button>
            ))}

            <div className="demo-disclaimer">
              <strong>Browser demonstration</strong>
              <p>
                This is a simulated guidance workflow.
                Live screen understanding, floating overlays
                and hands-free assistance are available in
                the native Android application.
              </p>
              <span>No API key required</span>
            </div>
          </div>

          <div className="demo-panel" aria-live="polite">
            <div className="demo-panel-header">
              <span className="demo-badge">
                ● Sample guidance
              </span>

              <div className="language-toggle">
                <button
                  className={language === "en" ? "active" : ""}
                  onClick={() => setLanguage("en")}
                >
                  EN
                </button>
                <button
                  className={language === "hi" ? "active" : ""}
                  onClick={() => setLanguage("hi")}
                >
                  हिंदी
                </button>
              </div>
            </div>

            <h3>{workflow.title}</h3>

            {completed ? (
              <div className="completion">
                <div className="completion-icon">✓</div>
                <h2>Well done!</h2>
                <p>You've completed this sample workflow.</p>
                <button
                  className="button button-primary"
                  onClick={reset}
                >
                  Try again
                </button>
              </div>
            ) : (
              <>
                <div className="progress-label">
                  <span>Step {step + 1} of {workflow.steps.length}</span>
                  <span>{Math.round(((step + 1) / workflow.steps.length) * 100)}%</span>
                </div>

                <div className="progress-track">
                  <div
                    className="progress-fill"
                    style={{
                      width: `${((step + 1) / workflow.steps.length) * 100}%`,
                    }}
                  />
                </div>

                <div className="instruction-card">
                  <span className="small-label">
                    YOUR NEXT STEP
                  </span>
                  <h3>
                    {language === "hi"
                      ? current.hindi
                      : current.instruction}
                  </h3>
                  <span className="waiting">
                    ● Waiting for your action
                  </span>
                </div>

                <div className="observation-card">
                  <span className="small-label">
                    SAMPLE SCREEN CONTEXT
                  </span>
                  <p>{current.screen}</p>
                </div>

                <div className="demo-controls">
                  <button
                    className="button button-outline"
                    disabled={step === 0}
                    onClick={() => setStep(step - 1)}
                  >
                    ← Previous
                  </button>

                  <button
                    className="button button-primary"
                    onClick={nextStep}
                  >
                    {step === workflow.steps.length - 1
                      ? "Finish"
                      : "Next step →"}
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}

function App() {
  const [menuOpen, setMenuOpen] = useState(false);

  return (
    <>
      <header className="header">
        <div className="container navbar">
          <Logo />

          <button
            className="mobile-menu"
            aria-label="Toggle navigation"
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen(!menuOpen)}
          >
            {menuOpen ? "✕" : "☰"}
          </button>

          <nav className={menuOpen ? "nav-links open" : "nav-links"}>
            <a href="#about" onClick={() => setMenuOpen(false)}>
              About
            </a>
            <a href="#features" onClick={() => setMenuOpen(false)}>
              Features
            </a>
            <a href="#how-it-works" onClick={() => setMenuOpen(false)}>
              How it works
            </a>
            <a href="#experience" onClick={() => setMenuOpen(false)}>
              Try demo
            </a>
          </nav>

          <a href="#download" className="button nav-button">
            Get the app ↗
          </a>
        </div>
      </header>

      <main>
        <section className="hero" id="home">
          <div className="container hero-grid">
            <div className="hero-content">
              <div className="hero-tag">
                <span className="status-dot" />
                An AI-powered Android companion
              </div>

              <h1>
                Every tap,<br />
                a little <span>easier.</span>
              </h1>

              <p className="hero-description">
                Technology should bring people closer,
                not leave them behind.
              </p>

              <p className="hero-subdescription">
                Meet TapSaath — an AI-powered phone assistant
                that understands your screen and guides you
                through everyday smartphone tasks, one step
                at a time, in your own language.
              </p>

              <div className="hero-actions">
                <DownloadButton />
                <a
                  className="button button-outline"
                  href="#experience"
                >
                  <span>▷</span> Experience a demo
                </a>
              </div>

              <div className="hero-meta">
                <span>✓ Android-first</span>
                <span>✓ Hindi & Hinglish</span>
                <span>✓ Voice-first</span>
              </div>
            </div>

            <PhoneMockup />
          </div>
        </section>

        <section className="audience-strip">
          <div className="container audience-content">
            <span>BUILT FOR</span>
            <strong>Older adults</strong>
            <i />
            <strong>First-time smartphone users</strong>
            <i />
            <strong>Anyone who needs a helping hand</strong>
          </div>
        </section>

        <section className="section" id="about">
          <div className="container problem-grid">
            <div className="section-heading">
              <span className="eyebrow">WHY TAPSAATH?</span>

              <h2>
                A smartphone shouldn't feel complicated.
              </h2>

              <p>
                For many people, sending a photo, changing
                a setting or understanding a new screen
                can become a frustrating experience.
              </p>

              <p>
                They often depend on family members for
                help with tasks that others take for granted.
              </p>

              <p>
                TapSaath is designed to make that experience
                more independent, accessible and human.
              </p>
            </div>

            <div className="conversation-card">
              <div className="conversation-top">
                <span className="small-label">
                  A LITTLE HELP GOES A LONG WAY
                </span>
                <span className="conversation-status">●</span>
              </div>

              <div className="message user-message">
                मुझे एक फोटो भेजनी है।
                <small>I want to send a photo.</small>
              </div>

              <div className="assistant-message">
                <span className="assistant-avatar">S</span>
                <div className="message">
                  ज़रूर! पहले WhatsApp खोलिए।
                  <small>
                    Sure! First, open WhatsApp.
                  </small>
                </div>
              </div>

              <div className="message user-message">
                अब क्या करना है?
                <small>What should I do now?</small>
              </div>

              <div className="assistant-message">
                <span className="assistant-avatar">S</span>
                <div className="message">
                  जिस व्यक्ति को फोटो भेजनी है, उनकी चैट खोलिए।
                  <small>
                    Open the chat of the person you want
                    to send the photo to.
                  </small>
                </div>
              </div>

              <div className="conversation-footer">
                <span>♬</span>
                Guidance at your own pace.
              </div>
            </div>
          </div>
        </section>

        <section className="section features-section" id="features">
          <div className="container">
            <div className="section-heading centered">
              <span className="eyebrow">MADE TO HELP</span>
              <h2>More than a voice assistant.</h2>
              <p>
                A companion that stays with you while
                you navigate your phone.
              </p>
            </div>

            <div className="feature-grid">
              {features.map((feature) => (
                <article className="feature-card" key={feature.title}>
                  <div className="feature-icon">{feature.icon}</div>
                  <h3>{feature.title}</h3>
                  <p>{feature.description}</p>
                </article>
              ))}
            </div>
          </div>
        </section>

        <section className="section" id="how-it-works">
          <div className="container">
            <div className="section-heading centered">
              <span className="eyebrow">HOW IT WORKS</span>
              <h2>Ask. Understand. Act.</h2>
              <p>Three simple steps towards digital independence.</p>
            </div>

            <div className="steps-grid">
              <article className="step-card">
                <span className="step-number">01</span>
                <h3>Tell us what you need.</h3>
                <p>
                  Open TapSaath and speak naturally about
                  the task you want to complete.
                </p>
              </article>

              <article className="step-card">
                <span className="step-number">02</span>
                <h3>Let AI understand your screen.</h3>
                <p>
                  With your permission, TapSaath analyzes
                  your shared screen and identifies the
                  next appropriate action.
                </p>
              </article>

              <article className="step-card">
                <span className="step-number">03</span>
                <h3>Follow one step at a time.</h3>
                <p>
                  Receive simple spoken instructions while
                  navigating your phone. You remain in
                  control of every action.
                </p>
              </article>
            </div>
          </div>
        </section>

        <InteractiveDemo />

        <section className="section technology-section">
          <div className="container technology-grid">
            <div className="section-heading">
              <span className="eyebrow">BUILT WITH PURPOSE</span>
              <h2>Native technology. Human experience.</h2>
              <p>
                TapSaath combines native Android capabilities
                with multimodal AI to provide screen-aware
                guidance beyond the boundaries of a single app.
              </p>

              <div className="tech-tags">
                {[
                  "Kotlin",
                  "Jetpack Compose",
                  "Gemini AI",
                  "Cloudflare Workers",
                  "Vosk",
                  "Android MediaProjection",
                  "Android Speech & TTS",
                ].map((tech) => (
                  <span key={tech}>{tech}</span>
                ))}
              </div>
            </div>

            <div className="architecture">
              <div className="architecture-box">
                <span>01 / USER INPUT</span>
                <strong>Voice + shared screen</strong>
              </div>
              <div className="architecture-arrow">↓</div>

              <div className="architecture-box">
                <span>02 / NATIVE ANDROID</span>
                <strong>TapSaath application</strong>
              </div>
              <div className="architecture-arrow">↓</div>

              <div className="architecture-box">
                <span>03 / AI PROCESSING</span>
                <strong>Cloudflare Worker + Gemini</strong>
              </div>
              <div className="architecture-arrow">↓</div>

              <div className="architecture-box architecture-result">
                <span>04 / GUIDANCE</span>
                <strong>One simple next instruction</strong>
              </div>
            </div>
          </div>
        </section>

        <section className="section download-section" id="download">
          <div className="container">
            <div className="download-card">
              <div className="download-logo">S</div>
              <span className="eyebrow">MEET YOUR PHONE COMPANION</span>

              <h2>
                A little guidance.<br />
                A lot more independence.
              </h2>

              <p>
                Experience TapSaath on an Android phone
                and discover a more approachable way
                to use technology.
              </p>

              <div className="download-actions">
                <DownloadButton />

                {CONFIG.youtube ? (
                  <a
                    href={CONFIG.youtube}
                    target="_blank"
                    rel="noreferrer"
                    className="button button-light"
                  >
                    ▷ Watch full demo
                  </a>
                ) : (
                  <a
                    href="#experience"
                    className="button button-light"
                  >
                    ▷ Try sample demo
                  </a>
                )}
              </div>

              <div className="download-note">
                Native Android prototype · Live AI features
                require a configured AI connection.
              </div>
            </div>

            <div className="submission-note">
              <strong>About this website</strong>
              <p>
                TapSaath is a native Android application.
                This website is its product companion and
                includes a simulated interactive demonstration.
                The complete experience, including system-wide
                floating assistance and screen capture,
                requires an Android device.
              </p>
            </div>
          </div>
        </section>
      </main>

      <footer className="footer">
        <div className="container footer-content">
          <div>
            <Logo />
            <p>Making technology a little more human.</p>
          </div>

          <div className="footer-links">
            <a href="#about">About</a>
            <a href="#experience">Demo</a>
            <a
              href={CONFIG.github}
              target="_blank"
              rel="noreferrer"
            >
              GitHub ↗
            </a>
          </div>

          <span className="copyright">
            © {new Date().getFullYear()} TapSaath
          </span>
        </div>
      </footer>
    </>
  );
}

export default App;
