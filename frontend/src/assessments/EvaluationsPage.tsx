import { useCallback, useEffect, useMemo, useState } from 'react'
import { createAssessment, finalizeAssessment, getAssessment, getChecklist, listAssessmentOrganizations, listAssessmentStandards, listAssessments, saveAnswer } from './assessmentsApi'
import { formatFechaHora } from '../fechas'
import type { AssessmentDetail, AssessmentRecord, ChecklistItem, ChecklistSection } from './assessmentsApi'
import type { OrganizationPage } from '../organizations/organizationsApi'
import type { StandardPage } from '../library/libraryApi'

const values = [{ code: 'C', label: 'Cumple' }, { code: 'P', label: 'Parcial' }, { code: 'NC', label: 'No cumple' }, { code: 'NA', label: 'No aplica' }] as const

export function EvaluationsPage() {
  const [organizations, setOrganizations] = useState<OrganizationPage | null>(null)
  const [standards, setStandards] = useState<StandardPage | null>(null)
  const [assessments, setAssessments] = useState<AssessmentRecord[]>([])
  const [detail, setDetail] = useState<AssessmentDetail | null>(null)
  const [observations, setObservations] = useState<Record<number, string>>({})
  const [checklist, setChecklist] = useState<ChecklistSection[]>([])
  const [organizationId, setOrganizationId] = useState('')
  const [standardId, setStandardId] = useState('')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [retry, setRetry] = useState(0)

  const load = useCallback(async () => {
    setLoading(true); setError('')
    try {
      const [orgs, docs, records] = await Promise.all([listAssessmentOrganizations(), listAssessmentStandards(), listAssessments()])
      setOrganizations(orgs); setStandards(docs); setAssessments(records)
      if (orgs.content[0]) setOrganizationId(actual => actual || String(orgs.content[0].id))
      const defaultStandard = docs.content.find(s => s.code === '29110-5-1-2') ?? docs.content[0]
      if (defaultStandard) setStandardId(actual => actual || String(defaultStandard.id))
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudieron cargar las evaluaciones') }
    finally { setLoading(false) }
  }, [])
  useEffect(() => { void load() }, [load, retry])

  async function openAssessment(record: AssessmentRecord) {
    setBusy(true); setError(''); setNotice('')
    try {
      const [saved, items] = await Promise.all([getAssessment(record.id), getChecklist(record.standardId)])
      setDetail(saved); setChecklist(items); setObservations(Object.fromEntries(saved.answers.map(a => [a.itemId, a.observation ?? ''])))
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudo abrir la evaluación') }
    finally { setBusy(false) }
  }
  async function startAssessment() {
    if (!organizationId || !standardId) return
    setBusy(true); setError(''); setNotice('')
    try {
      const created = await createAssessment(Number(organizationId), Number(standardId))
      setAssessments(current => [created, ...current]); await openAssessment(created)
      setNotice('Evaluación creada y guardada.')
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudo crear la evaluación') }
    finally { setBusy(false) }
  }
  async function answer(item: ChecklistItem, value: 'C' | 'P' | 'NC' | 'NA', observation: string) {
    if (!detail) return
    setBusy(true); setError(''); setNotice('')
    try {
      const saved = await saveAnswer(detail.assessment.id, item.id, value, observation)
      setDetail(saved); setObservations(current => ({ ...current, [item.id]: observation })); setNotice('Respuesta guardada.')
    }
    catch (e) { setError(e instanceof Error ? e.message : 'No se pudo guardar la respuesta') }
    finally { setBusy(false) }
  }

  async function finalize() {
    if (!detail) return
    setBusy(true); setError(''); setNotice('')
    try {
      const record = await finalizeAssessment(detail.assessment.id)
      setDetail(current => current ? { ...current, assessment: record } : current)
      setAssessments(current => current.map(a => a.id === record.id ? record : a))
      setNotice('Evaluación finalizada. El resultado quedó congelado y la evaluación es de solo lectura.')
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudo finalizar la evaluación') }
    finally { setBusy(false) }
  }

  const items = useMemo(() => checklist.flatMap(section => section.items.map(item => ({ section, item }))), [checklist])
  const finalized = detail?.assessment.status === 'FINALIZADA'
  const answeredCount = detail ? items.filter(({ item }) => detail.answers.some(a => a.itemId === item.id)).length : 0
  if (loading) return <main className="content-band" role="status">Cargando evaluaciones…</main>
  return <div className="page">
    <section className="page-head"><div className="page-head-inner"><p className="eyebrow">M4 · RF-06 / RF-07</p><h1 className="display-lg">Listas de verificación</h1><p className="lead">Registra respuestas y observaciones por ítem. El responsable y la fecha se asignan al guardar.</p></div></section>
    <section className="content-band">
      {error && <p role="alert">{error}</p>}{notice && <p role="status">{notice}</p>}
      <div className="library-detail-card"><h2>Nueva evaluación</h2>
        <div className="field"><label className="field-label" htmlFor="assessment-organization">Organización</label><select id="assessment-organization" value={organizationId} onChange={e => setOrganizationId(e.target.value)}><option value="">Selecciona una organización</option>{organizations?.content.map(o => <option key={o.id} value={o.id}>{o.name}</option>)}</select></div>
        <div className="field"><label className="field-label" htmlFor="assessment-standard">Norma</label><select id="assessment-standard" value={standardId} onChange={e => setStandardId(e.target.value)}><option value="">Selecciona una norma</option>{standards?.content.map(s => <option key={s.id} value={s.id}>{s.code} · {s.title}</option>)}</select></div>
        <button className="button button-primary" disabled={busy || !organizationId || !standardId} onClick={() => void startAssessment()}>Iniciar evaluación</button>
      </div>
      <div className="library-detail-card"><h2>Evaluaciones guardadas</h2>{assessments.length === 0 ? <p>No hay evaluaciones registradas.</p> : <ul>{assessments.map(a => <li key={a.id}><button className="button button-outline-dark button-sm" disabled={busy} onClick={() => void openAssessment(a)}>{a.organizationName} · {a.standardCode} · {formatFechaHora(a.startedAt)}{a.status === 'FINALIZADA' ? ' · Finalizada' : ''}</button></li>)}</ul>}</div>
      {detail && <div className="library-detail-card"><p className="eyebrow">{detail.assessment.standardCode} · {detail.assessment.organizationName}</p><h2>Checklist</h2><p>Evaluador: {detail.assessment.evaluatorName} · Iniciada: {formatFechaHora(detail.assessment.startedAt)}</p>{finalized && <p role="note">Evaluación finalizada el {formatFechaHora(detail.assessment.finalizedAt)}: es de solo lectura y conserva el resultado con el que se cerró. Para corregirla, reábrela desde el módulo Historial indicando el motivo.</p>}{items.length === 0 ? <p>No hay ítems disponibles para esta norma.</p> : checklist.map(section => <section key={section.id}><h3>{section.name}</h3><ol>{section.items.map(item => {
        const saved = detail.answers.find(a => a.itemId === item.id)
        return <li key={item.id} className="library-detail-card"><h4>{item.code} · {item.statement}</h4>{item.expectedProduct && <p>Producto esperado: {item.expectedProduct}</p>}<p>{values.map(v => <label key={v.code} style={{ marginRight: '1rem' }}><input type="radio" name={`answer-${item.id}`} value={v.code} checked={saved?.value === v.code} disabled={busy || finalized} onChange={() => void answer(item,v.code,observations[item.id] ?? saved?.observation ?? '')} /> {v.label}</label>)}</p><label className="field-label" htmlFor={`observation-${item.id}`}>Observación</label><textarea id={`observation-${item.id}`} maxLength={10000} readOnly={finalized} value={observations[item.id] ?? saved?.observation ?? ''} onChange={e => setObservations(current => ({ ...current, [item.id]: e.target.value }))} onBlur={e => { if (!finalized && saved && e.currentTarget.value !== (saved.observation ?? '')) void answer(item,saved.value,e.currentTarget.value) }} /><small>{saved ? `Responsable: ${saved.responsibleName ?? '—'} · Respondido: ${formatFechaHora(saved.answeredAt)}` : 'Aún sin respuesta; seleccione un valor para guardar la respuesta y observación.'}</small></li>
      })}</ol></section>)}{!finalized && items.length > 0 && <div className="library-detail-card"><h3>Finalizar evaluación</h3><p>Respondidos {answeredCount} de {items.length} ítems. Al finalizar se congelan el porcentaje y el estado, y la evaluación pasa a solo lectura.</p><button className="button button-primary" disabled={busy || answeredCount < items.length} onClick={() => void finalize()}>Finalizar evaluación</button>{answeredCount < items.length && <small> Responde todos los ítems para poder finalizar.</small>}</div>}</div>}
      <button className="button button-outline-dark button-sm" onClick={() => setRetry(n => n + 1)}>Actualizar</button>
    </section>
  </div>
}
