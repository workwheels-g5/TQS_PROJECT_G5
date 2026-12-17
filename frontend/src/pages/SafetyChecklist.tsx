import { useState } from 'react'

const CHECKLIST = ['Tenho capacete', 'Verifiquei os travões', 'Só vai uma pessoa na trotinete'] as const

/** R11: the trip only starts with the three points confirmed; `onChange` says whether they all are. */
export function SafetyChecklist({ onChange }: { onChange: (confirmed: boolean) => void }) {
  const [checked, setChecked] = useState<string[]>([])

  function toggle(item: string, on: boolean) {
    const next = on ? [...checked, item] : checked.filter((c) => c !== item)
    setChecked(next)
    onChange(next.length === CHECKLIST.length)
  }

  return (
    <fieldset className="options">
      <legend>Checklist de segurança</legend>
      {CHECKLIST.map((item) => (
        <label key={item} className="option">
          <input type="checkbox" checked={checked.includes(item)} onChange={(e) => toggle(item, e.target.checked)} />
          <span>{item}</span>
        </label>
      ))}
    </fieldset>
  )
}
