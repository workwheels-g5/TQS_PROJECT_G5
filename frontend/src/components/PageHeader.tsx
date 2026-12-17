type Props = { title: string; lead: string }

/** Every page starts the same way: browser title, h1 and one sentence saying what the page is for. */
export function PageHeader({ title, lead }: Props) {
  return (
    <header className="page-header">
      <title>{`${title} · WorkWheels`}</title>
      <h1>{title}</h1>
      <p className="lead">{lead}</p>
    </header>
  )
}
