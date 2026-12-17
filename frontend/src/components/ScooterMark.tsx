/** The WorkWheels scooter. Decorative: the text next to it always says the same. */
export function ScooterMark({ className }: { className?: string }) {
  return (
    <svg
      className={className}
      viewBox="0 0 64 64"
      fill="none"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      <path d="M16 50h20l9-6-7-34" className="mark-frame" strokeWidth="5" />
      <path d="M29 12l9-2 6-4" className="mark-detail" strokeWidth="4" />
      <circle cx="14" cy="51" r="7" className="mark-detail" strokeWidth="4" />
      <circle cx="48" cy="51" r="7" className="mark-detail" strokeWidth="4" />
    </svg>
  )
}
