'use client'

export function Toggle({
  label,
  hint,
  on,
  onChange,
}: {
  label: string
  hint?: string
  on: boolean
  onChange: (on: boolean) => void
}) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={on}
      onClick={() => onChange(!on)}
      className="mb-2 flex min-h-14 w-full items-center justify-between gap-4 rounded-2xl border border-edge bg-felt-700 px-4 py-2 text-left"
    >
      <span>
        <span className="block text-[15px] font-bold">{label}</span>
        {hint && <span className="mt-0.5 block text-[11.5px] text-cream-faint">{hint}</span>}
      </span>
      <span
        className={`flex h-7 w-12 shrink-0 items-center rounded-full px-0.5 transition-colors ${
          on ? 'bg-brass' : 'bg-felt-950'
        }`}
      >
        <span
          className={`size-6 rounded-full bg-cream transition-transform ${
            on ? 'translate-x-5' : ''
          }`}
        />
      </span>
    </button>
  )
}
