export default function PhoneMockup() {
  return (
    <div className="phone" aria-hidden="true">
      <div className="phone__notch" />
      <div className="phone__screen">
        <div className="phone__status">
          <span>9:41</span>
          <span className="phone__status-icons">
            <i className="sig" />
            <i className="wifi" />
            <i className="batt" />
          </span>
        </div>

        <div className="phone__header">
          <svg width="20" height="20" viewBox="0 0 108 108">
            <path
              d="M67.3,23.5 A31.5,31.5 0 1 1 40.7,23.5"
              fill="none"
              stroke="#00DFA0"
              strokeWidth="6"
              strokeLinecap="round"
            />
            <path d="M47.9,20.1 L42.2,26.8 L39.2,20.2 Z" fill="#00DFA0" />
            <g transform="translate(35.4 33) scale(1.55)">
              <path
                fill="#FFFFFF"
                d="M6.62,10.79c1.44,2.83 3.76,5.14 6.59,6.59l2.2,-2.2c0.27,-0.27 0.67,-0.36 1.02,-0.24 1.12,0.37 2.33,0.57 3.57,0.57 0.55,0 1,0.45 1,1v3.5c0,0.55 -0.45,1 -1,1 -9.39,0 -17,-7.61 -17,-17 0,-0.55 0.45,-1 1,-1h3.5c0.55,0 1,0.45 1,1 0,1.25 0.2,2.45 0.57,3.57 0.11,0.35 0.03,0.74 -0.24,1.02l-2.2,2.2z"
              />
            </g>
          </svg>
          <span className="phone__title">Self Calling</span>
          <span className="phone__menu">&#8942;</span>
        </div>

        <div className="phone__body">
          <div className="phone__chips">
            <span className="chip chip--active">Identities</span>
            <span className="chip">Voice</span>
            <span className="chip">Schedule</span>
            <span className="chip">History</span>
          </div>

          <div className="phone__card">
            <span className="phone__avatar">A</span>
            <span className="phone__card-text">
              <strong>Personal</strong>
              <small>+1 555 0100</small>
            </span>
            <span className="phone__chevron">&#8250;</span>
          </div>

          <div className="phone__sched">
            <span className="phone__pulse" />
            <span className="phone__card-text">
              <strong>Next self call</strong>
              <small>Today, 18:30 &middot; exact</small>
            </span>
          </div>

          <div className="phone__fab">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="#052E22">
              <path d="M6.62,10.79c1.44,2.83 3.76,5.14 6.59,6.59l2.2,-2.2c0.27,-0.27 0.67,-0.36 1.02,-0.24 1.12,0.37 2.33,0.57 3.57,0.57 0.55,0 1,0.45 1,1v3.5c0,0.55 -0.45,1 -1,1 -9.39,0 -17,-7.61 -17,-17 0,-0.55 0.45,-1 1,-1h3.5c0.55,0 1,0.45 1,1 0,1.25 0.2,2.45 0.57,3.57 0.11,0.35 0.03,0.74 -0.24,1.02l-2.2,2.2z" />
            </svg>
            Start Self Call
          </div>
        </div>
      </div>
    </div>
  );
}
