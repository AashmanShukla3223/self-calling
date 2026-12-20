export default function Logo({ size = 32, withBackground = false, decorative = false }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 108 108"
      role={decorative ? undefined : 'img'}
      aria-label={decorative ? undefined : 'Self Calling'}
      aria-hidden={decorative ? 'true' : undefined}
      focusable="false"
    >
      {withBackground && <rect width="108" height="108" rx="24" fill="#101923" />}
      {/* return-to-self loop arrow */}
      <path
        d="M67.3,23.5 A31.5,31.5 0 1 1 40.7,23.5"
        fill="none"
        stroke="#00DFA0"
        strokeWidth="5"
        strokeLinecap="round"
      />
      <path d="M47.9,20.1 L42.2,26.8 L39.2,20.2 Z" fill="#00DFA0" />
      {/* handset */}
      <g transform="translate(35.4 33) scale(1.55)">
        <path
          fill="#FFFFFF"
          d="M6.62,10.79c1.44,2.83 3.76,5.14 6.59,6.59l2.2,-2.2c0.27,-0.27 0.67,-0.36 1.02,-0.24 1.12,0.37 2.33,0.57 3.57,0.57 0.55,0 1,0.45 1,1v3.5c0,0.55 -0.45,1 -1,1 -9.39,0 -17,-7.61 -17,-17 0,-0.55 0.45,-1 1,-1h3.5c0.55,0 1,0.45 1,1 0,1.25 0.2,2.45 0.57,3.57 0.11,0.35 0.03,0.74 -0.24,1.02l-2.2,2.2z"
        />
      </g>
    </svg>
  );
}
