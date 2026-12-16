import { Link } from 'react-router-dom';
import BrandLogo from '../components/BrandLogo';
import {
  ArrowRightIcon,
  AwardIcon,
  BriefcaseIcon,
  BuildingIcon,
  CheckCircleIcon,
  CompassIcon,
  MicIcon,
  MusicNoteIcon,
  SparklesIcon
} from '../components/Icons';

function Landing() {
  return (
    <div className="landing">
      <div className="site-nav-wrap">
        <header className="site-nav">
          <BrandLogo to="/" variant="dark" subtitle="Singing Platform" />
          <nav className="nav-links" aria-label="Landing navigation">
            <a href="#portals">Portals</a>
            <a href="#how">How it works</a>
            <a href="#why">Why UDAAN</a>
          </nav>
          <div className="nav-actions">
            <Link className="btn btn-ghost" to="/auth/singer">
              I&apos;m a Singer
            </Link>
            <Link className="btn btn-primary" to="/auth/organizer">
              I&apos;m an Opportunity Provider
            </Link>
          </div>
        </header>
      </div>

      <main>
        <section className="hero">
          <div>
            <span className="hero-badge">
              <MusicNoteIcon size={14} />
              Exclusively built for singing talent &amp; vocal opportunities
            </span>
            <h1>
              Where voices take flight and find their <em>next stage.</em>
            </h1>
            <p className="hero-copy">
              UDAAN connects aspiring and accomplished singers with verified music organizers,
              auditions, playback calls, fellowships, and live singing competitions through two
              dedicated portals.
            </p>
            <div className="hero-actions">
              <Link className="btn btn-primary" to="/auth/singer">
                <MicIcon size={17} />
                <span>I&apos;m a Singer</span>
                <ArrowRightIcon size={16} />
              </Link>
              <Link className="btn btn-ghost" to="/auth/organizer">
                <BuildingIcon size={17} />
                <span>I&apos;m an Opportunity Provider</span>
              </Link>
            </div>
            <div className="hero-highlights">
              <span>
                <CheckCircleIcon size={15} />
                Classical, Bollywood, Playback, Folk, Ghazal, Pop &amp; Indie
              </span>
              <span>
                <CheckCircleIcon size={15} />
                Direct audition applications &amp; shortlist tracking
              </span>
            </div>
          </div>

          <div className="hero-showcase" aria-hidden="true">
            <div className="stage-card">
              <div className="stage-card-top">
                <span className="stage-pill">
                  <SparklesIcon size={13} />
                  Dual-Portal Singing Platform
                </span>
                <MusicNoteIcon size={22} />
              </div>
              <h3>One stage built for vocalists and music organizers.</h3>
              <p>
                Singers showcase their vocal style and apply directly. Organizers publish singing
                opportunities, discover voices, and shortlist candidates in one place.
              </p>
            </div>

            <div className="stage-mini-grid">
              <div className="stage-mini-card">
                <strong>
                  <MicIcon size={15} />
                  Singer Portal
                </strong>
                <span>Create your singing profile, bookmark auditions, and track every application.</span>
              </div>
              <div className="stage-mini-card">
                <strong>
                  <BuildingIcon size={15} />
                  Organizer Portal
                </strong>
                <span>Host singing opportunities, scout vocal genres, and review submissions.</span>
              </div>
            </div>
          </div>
        </section>

        <section className="section" id="portals">
          <div className="section-heading">
            <p className="eyebrow">
              <SparklesIcon size={14} />
              Choose your portal
            </p>
            <h2>Separate experiences tailored to Singers and Opportunity Providers.</h2>
            <p>
              Enter your dedicated portal to register a new account or sign in to your existing
              UDAAN workspace.
            </p>
          </div>

          <div className="portal-choice-grid">
            <article className="portal-choice-card singer-card">
              <div>
                <span className="portal-icon-box">
                  <MicIcon size={24} />
                </span>
                <h3>I&apos;m a Singer</h3>
                <p>
                  Build a focused singing profile highlighting your vocal style, genres, and
                  stage achievements, then apply directly to singing opportunities.
                </p>
                <ul className="portal-bullets">
                  <li>
                    <CheckCircleIcon size={15} />
                    Create &amp; manage your Singing Profile across vocal genres
                  </li>
                  <li>
                    <CheckCircleIcon size={15} />
                    Explore competitions, auditions, playback &amp; live stage calls
                  </li>
                  <li>
                    <CheckCircleIcon size={15} />
                    Save opportunities and track application status in real time
                  </li>
                </ul>
              </div>
              <div className="portal-card-actions">
                <Link className="btn btn-primary" to="/auth/singer?mode=register">
                  Register as Singer
                </Link>
                <Link className="btn btn-ghost" to="/auth/singer?mode=login">
                  Singer Sign in
                </Link>
              </div>
            </article>

            <article className="portal-choice-card organizer-card">
              <div>
                <span className="portal-icon-box">
                  <BuildingIcon size={24} />
                </span>
                <h3>I&apos;m an Opportunity Provider</h3>
                <p>
                  Set up your music organization profile, publish singing opportunities, discover
                  singers by vocal style, and manage applications received.
                </p>
                <ul className="portal-bullets">
                  <li>
                    <CheckCircleIcon size={15} />
                    Publish &amp; manage singing competitions, auditions, and gigs
                  </li>
                  <li>
                    <CheckCircleIcon size={15} />
                    Discover singers by vocal genre, style, and achievements
                  </li>
                  <li>
                    <CheckCircleIcon size={15} />
                    Review vocal sample links and shortlist or accept applicants
                  </li>
                </ul>
              </div>
              <div className="portal-card-actions">
                <Link className="btn btn-warm" to="/auth/organizer?mode=register">
                  Register as Provider
                </Link>
                <Link className="btn btn-ghost" to="/auth/organizer?mode=login">
                  Provider Sign in
                </Link>
              </div>
            </article>
          </div>
        </section>

        <section className="section" id="how">
          <div className="section-heading">
            <p className="eyebrow">
              <CompassIcon size={14} />
              How UDAAN works
            </p>
            <h2>From practice room to center stage in three steps.</h2>
            <p>
              Designed exclusively around vocalists and music casting teams—without clutter or
              distractions.
            </p>
          </div>

          <div className="feature-grid">
            <article className="feature-card">
              <span className="feature-icon-box">
                <MicIcon size={22} />
              </span>
              <h3>1. Craft your vocal identity</h3>
              <p>
                Singers showcase their singing style, vocal genres, training background, and key
                musical milestones.
              </p>
            </article>
            <article className="feature-card">
              <span className="feature-icon-box">
                <BriefcaseIcon size={22} />
              </span>
              <h3>2. Connect with real auditions</h3>
              <p>
                Opportunity providers publish verified competitions, playback calls, scholarships,
                and live stage opportunities.
              </p>
            </article>
            <article className="feature-card">
              <span className="feature-icon-box">
                <AwardIcon size={22} />
              </span>
              <h3>3. Apply &amp; shortlist cleanly</h3>
              <p>
                Singers attach their singing profile and sample links while organizers review,
                shortlist, and update statuses.
              </p>
            </article>
          </div>
        </section>

        <section className="section" id="why">
          <div className="why-banner">
            <div>
              <p className="eyebrow">Why UDAAN</p>
              <h2>Every voice deserves a chance to be discovered.</h2>
              <p>
                Whether you are preparing for your first classical or Bollywood audition or casting
                vocalists for an upcoming live concert or recording, UDAAN keeps discovery,
                applications, and shortlisting simple and transparent.
              </p>
            </div>
            <div className="why-actions">
              <Link className="btn btn-warm" to="/auth/singer?mode=register">
                Join as a Singer
                <ArrowRightIcon size={16} />
              </Link>
              <Link className="btn btn-ghost" to="/auth/organizer?mode=register">
                Join as an Opportunity Provider
              </Link>
            </div>
          </div>
        </section>
      </main>

      <footer className="site-footer" id="footer">
        <div className="site-footer-inner">
          <div>
            <BrandLogo to="/" variant="light" subtitle="Singing Talent & Opportunities" />
            <p style={{ marginTop: 10, fontSize: 13, color: '#94a3b8' }}>
              © 2026 UDAAN. Empowering singers and music organizers.
            </p>
          </div>
          <div className="footer-links">
            <Link to="/auth/singer?mode=login">Singer Sign in</Link>
            <Link to="/auth/singer?mode=register">Singer Register</Link>
            <Link to="/auth/organizer?mode=login">Provider Sign in</Link>
            <Link to="/auth/organizer?mode=register">Provider Register</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}

export default Landing;
