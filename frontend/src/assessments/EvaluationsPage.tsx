import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { addEvidenceLink, createAssessment, deleteEvidence, downloadEvidence, finalizeAssessment, getAssessment, getChecklist, getImprovementAction, getImprovementActionHistory, listAssessmentOrganizations, listAssessmentStandards, listAssessments, listEvidence, saveAnswer, saveImprovementAction, updateEvidence, uploadEvidence } from './assessmentsApi'
import { formatFechaHora } from '../fechas'
import type { AnswerRecord, AssessmentDetail, AssessmentRecord, ChecklistItem, ChecklistSection, EvidenceRecord, ImprovementActionHistory, ImprovementActionRecord } from './assessmentsApi'
import type { OrganizationPage } from '../organizations/organizationsApi'
import type { StandardPage } from '../library/libraryApi'

const values = [{ code: 'C', label: 'Cumple' }, { code: 'P', label: 'Parcial' }, { code: 'NC', label: 'No cumple' }, { code: 'NA', label: 'No aplica' }] as const

function errorMessage(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

// El backend responde 404 cuando una respuesta todavía no tiene acción. Cualquier
// otro fallo (403, 500, red) debe mostrarse: no es una ausencia legítima.
function isMissingAction(error: unknown) {
  const message = error instanceof Error ? error.message : ''
  return message === '404' || /Error 404\b/.test(message) || /todavía no tiene una acción/i.test(message)
}

export function EvaluationsPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const requestedStandardId = searchParams.get('standardId') ?? ''
  const autoStartFromStandard = searchParams.get('iniciar') === '1'
  const autoStartHandled = useRef(false)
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
      const requestedStandard = docs.content.find(s => String(s.id) === requestedStandardId)
      const defaultStandard = requestedStandard ?? docs.content.find(s => s.code === '29110-5-1-2') ?? docs.content[0]
      if (defaultStandard) setStandardId(actual => actual || String(defaultStandard.id))
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudieron cargar las evaluaciones') }
    finally { setLoading(false) }
  }, [requestedStandardId])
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

  useEffect(() => {
    if (!autoStartFromStandard || loading || autoStartHandled.current || error) return
    if (!organizationId || !standardId) {
      autoStartHandled.current = true
      setError('Selecciona una organización y una norma antes de iniciar la evaluación.')
      return
    }
    autoStartHandled.current = true
    setSearchParams(current => { const next = new URLSearchParams(current); next.delete('iniciar'); return next }, { replace: true })
    setBusy(true); setError(''); setNotice('')
    void (async () => {
      try {
        const existing = assessments.find(a => a.organizationId === Number(organizationId)
          && a.standardId === Number(standardId) && a.status === 'EN_PROGRESO')
        const selected = existing ?? await createAssessment(Number(organizationId), Number(standardId))
        if (!existing) setAssessments(current => [selected, ...current])
        const [saved, items] = await Promise.all([getAssessment(selected.id), getChecklist(selected.standardId)])
        setDetail(saved); setChecklist(items)
        setObservations(Object.fromEntries(saved.answers.map(a => [a.itemId, a.observation ?? ''])))
        setNotice(existing ? 'Evaluación en curso abierta desde la ficha de la norma.' : 'Evaluación iniciada desde la ficha de la norma.')
      } catch (e) { setError(e instanceof Error ? e.message : 'No se pudo iniciar la evaluación') }
      finally { setBusy(false) }
    })()
  }, [autoStartFromStandard, loading, organizationId, standardId, assessments, error, setSearchParams])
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
        return <li key={item.id} className="library-detail-card"><h4>{item.code} · {item.statement}</h4><ChecklistItemTraceability item={item} />{item.expectedProduct && <p>Producto esperado: {item.expectedProduct}</p>}<p>{values.map(v => <label key={v.code} style={{ marginRight: '1rem' }}><input type="radio" name={`answer-${item.id}`} value={v.code} checked={saved?.value === v.code} disabled={busy || finalized} onChange={() => void answer(item,v.code,observations[item.id] ?? saved?.observation ?? '')} /> {v.label}</label>)}</p><label className="field-label" htmlFor={`observation-${item.id}`}>Observación</label><textarea id={`observation-${item.id}`} maxLength={10000} readOnly={finalized} value={observations[item.id] ?? saved?.observation ?? ''} onChange={e => setObservations(current => ({ ...current, [item.id]: e.target.value }))} onBlur={e => { if (!finalized && saved && e.currentTarget.value !== (saved.observation ?? '')) void answer(item,saved.value,e.currentTarget.value) }} /><small>{saved ? `Responsable: ${saved.responsibleName ?? '—'} · Respondido: ${formatFechaHora(saved.answeredAt)}` : 'Aún sin respuesta; seleccione un valor para guardar la respuesta y observación.'}</small>{saved && <><EvidenceEditor assessmentId={detail.assessment.id} itemId={item.id} readOnly={finalized} /><ActionEditor assessmentId={detail.assessment.id} itemId={item.id} responseValue={saved.value} readOnly={finalized} /></>}</li>
      })}</ol></section>)}{!finalized && items.length > 0 && <div className="library-detail-card"><h3>Finalizar evaluación</h3><p>Respondidos {answeredCount} de {items.length} ítems. Al finalizar se congelan el porcentaje y el estado, y la evaluación pasa a solo lectura.</p><button className="button button-primary" disabled={busy || answeredCount < items.length} onClick={() => void finalize()}>Finalizar evaluación</button>{answeredCount < items.length && <small> Responde todos los ítems para poder finalizar.</small>}</div>}</div>}
      <button className="button button-outline-dark button-sm" onClick={() => setRetry(n => n + 1)}>Actualizar</button>
    </section>
  </div>
}

function ChecklistItemTraceability({ item }: { item: ChecklistItem }) {
  return <>
    {item.process && <p>Proceso: {item.process}</p>}
    {item.activity && <p>Actividad: {item.activity}</p>}
    {item.task && <p>Tarea: {item.task}</p>}
    {item.expectedEvidence && <p>Evidencia esperada: {item.expectedEvidence}</p>}
    {item.validationStatus === 'DEMO_NO_NORMATIVO' && <p role="note">DEMO / NO NORMATIVO</p>}
    {item.validationStatus === 'PENDIENTE_VALIDACION' && <p role="note">Contenido pendiente de validación de fuente.</p>}
    {item.sourceDocument && <p>Fuente: {item.sourceDocument} {item.sourceReference} {item.sourceUrl && <a href={item.sourceUrl} target="_blank" rel="noreferrer">Consultar referencia</a>}</p>}
  </>
}

function EvidenceEditor({ assessmentId, itemId, readOnly }: { assessmentId: number; itemId: number; readOnly: boolean }) {
  const [items, setItems] = useState<EvidenceRecord[]>([])
  const [description, setDescription] = useState('')
  const [observation, setObservation] = useState('')
  const [url, setUrl] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const load = useCallback(async () => {
    try { setItems(await listEvidence(assessmentId, itemId)) }
    catch (e) { setError(e instanceof Error ? e.message : 'No se pudieron cargar las evidencias') }
  }, [assessmentId, itemId])
  useEffect(() => { void load() }, [load])

  async function add(kind: 'file' | 'link') {
    setBusy(true); setError('')
    try {
      if (!description.trim()) throw new Error('La descripción es obligatoria.')
      const saved = kind === 'file'
        ? file ? await uploadEvidence(assessmentId, itemId, file, description, observation) : (() => { throw new Error('Selecciona un archivo.') })()
        : await addEvidenceLink(assessmentId, itemId, url, description, observation)
      setItems(current => [...current, saved]); setDescription(''); setObservation(''); setUrl(''); setFile(null)
      const input = document.getElementById(`evidence-file-${itemId}`) as HTMLInputElement | null
      if (input) input.value = ''
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudo guardar la evidencia') }
    finally { setBusy(false) }
  }

  async function saveMetadata(item: EvidenceRecord, nextDescription: string, nextObservation: string) {
    try {
      const updated = await updateEvidence(item.id, nextDescription, nextObservation)
      setItems(current => current.map(existing => existing.id === item.id ? updated : existing))
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudieron guardar los metadatos') }
  }

  async function remove(id: number) {
    if (!window.confirm('¿Eliminar esta evidencia? Esta acción no se puede deshacer.')) return
    try { await deleteEvidence(id); setItems(current => current.filter(item => item.id !== id)) }
    catch (e) { setError(e instanceof Error ? e.message : 'No se pudo eliminar la evidencia') }
  }

  async function download(item: EvidenceRecord) {
    try {
      const blob = await downloadEvidence(item.id); const href = URL.createObjectURL(blob)
      const anchor = document.createElement('a'); anchor.href = href; anchor.download = item.originalFilename ?? `evidencia-${item.id}`; anchor.click()
      URL.revokeObjectURL(href)
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudo descargar el archivo') }
  }

  return <section aria-label={`Evidencias ${itemId}`}><h5>Evidencias</h5>{error && <p role="alert">{error}</p>}
    {items.length === 0 ? <p>No hay evidencias adjuntas.</p> : <ul>{items.map(item => <li key={item.id}>
      <label>Descripción<input aria-label={`Descripción evidencia ${item.id}`} maxLength={1000} defaultValue={item.description} readOnly={readOnly} /></label>
      <label>Observación<input aria-label={`Observación evidencia ${item.id}`} maxLength={10000} defaultValue={item.observation ?? ''} readOnly={readOnly} /></label>
      {!readOnly && <button type="button" className="button button-outline-dark button-sm" onClick={e => {
        const li = e.currentTarget.closest('li'); const fields = li?.querySelectorAll('input')
        if (fields) void saveMetadata(item, fields[0].value, fields[1].value)
      }}>Guardar metadatos</button>}
      {item.type === 'ENLACE' && item.link ? <a href={item.link} target="_blank" rel="noreferrer">Abrir enlace de evidencia</a> : <button type="button" className="button button-outline-dark button-sm" onClick={() => void download(item)}>Descargar {item.originalFilename}</button>}
      {!readOnly && <button type="button" className="button button-outline-dark button-sm" onClick={() => void remove(item.id)}>Eliminar evidencia</button>}
      <small>Responsable: {item.responsibleName ?? '—'} · Fecha: {formatFechaHora(item.createdAt)}</small>
    </li>)}</ul>}
    {!readOnly && <div className="library-detail-card"><h6>Adjuntar evidencia</h6>
      <label>Descripción<input aria-label={`Nueva descripción evidencia ${itemId}`} maxLength={1000} value={description} onChange={e => setDescription(e.target.value)} /></label>
      <label>Observación<input aria-label={`Nueva observación evidencia ${itemId}`} maxLength={10000} value={observation} onChange={e => setObservation(e.target.value)} /></label>
      <label>Enlace HTTPS<input aria-label={`Enlace evidencia ${itemId}`} type="url" value={url} onChange={e => setUrl(e.target.value)} /></label>
      <button type="button" className="button button-outline-dark button-sm" disabled={busy || !description.trim() || !url.trim()} onClick={() => void add('link')}>Registrar enlace</button>
      <label>Archivo (PDF, PNG, JPEG, TXT o CSV; hasta 10 MiB)<input id={`evidence-file-${itemId}`} type="file" accept=".pdf,.png,.jpg,.jpeg,.txt,.csv,application/pdf,image/png,image/jpeg,text/plain,text/csv" onChange={e => {
        const selected = e.target.files?.[0] ?? null
        if (selected && selected.size > 10 * 1024 * 1024) { setFile(null); setError('El archivo supera 10 MiB.'); e.target.value = ''; return }
        setFile(selected); setError('')
      }} /></label>
      <button type="button" className="button button-outline-dark button-sm" disabled={busy || !description.trim() || !file} onClick={() => void add('file')}>Cargar archivo</button>
    </div>}
  </section>
}

function ActionEditor({ assessmentId, itemId, responseValue, readOnly }: { assessmentId: number; itemId: number; responseValue: AnswerRecord['value']; readOnly: boolean }) {
  const [action, setAction] = useState<ImprovementActionRecord | null>(null)
  const [history, setHistory] = useState<ImprovementActionHistory[]>([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const isGap = responseValue === 'P' || responseValue === 'NC'
  const canWrite = isGap && !readOnly
  useEffect(() => {
    let active = true
    setAction(null); setHistory([]); setError('')
    void (async () => {
      try {
        const stored = await getImprovementAction(assessmentId, itemId)
        if (active) setAction(stored)
      } catch (e) {
        if (active && !isMissingAction(e)) {
          setError(`No se pudo cargar la acción de mejora: ${errorMessage(e, 'error desconocido')}`)
        }
      }
    })()
    void (async () => {
      try {
        const events = await getImprovementActionHistory(assessmentId, itemId)
        if (active) setHistory(events)
      } catch (e) {
        if (active) {
          const detail = `No se pudo cargar el historial de la acción: ${errorMessage(e, 'error desconocido')}`
          setError(current => current ? `${current} ${detail}` : detail)
        }
      }
    })()
    return () => { active = false }
  }, [assessmentId, itemId])
  // Sin acción existente y sin brecha vigente no hay nada que mostrar.
  if (!action && !isGap && !error) return null

  async function save(form: FormData) {
    if (!canWrite) return
    setBusy(true); setError(''); setNotice('')
    try {
      const stored = await saveImprovementAction(assessmentId, itemId, {
        description: String(form.get('description') ?? ''), finding: String(form.get('finding') ?? ''),
        priority: String(form.get('priority') ?? 'MEDIA') as ImprovementActionRecord['priority'],
        status: String(form.get('status') ?? 'ABIERTA') as ImprovementActionRecord['status'],
        responsibleId: Number(String(form.get('responsibleId') ?? '')) || null, dueDate: String(form.get('dueDate') ?? '') || null,
        observation: String(form.get('observation') ?? '') || null,
      })
      setAction(stored); setHistory(await getImprovementActionHistory(assessmentId, itemId)); setNotice('Acción de mejora guardada.')
    } catch (e) { setError(e instanceof Error ? e.message : 'No se pudo guardar la acción') }
    finally { setBusy(false) }
  }

  return <section aria-label={`Acción de mejora ${itemId}`}><h5>Brecha y acción de mejora</h5>
    {!isGap && <p role="note">La respuesta actual no origina brecha; la acción existente se conserva en solo lectura.</p>}
    {error && <p role="alert">{error}</p>}{notice && <p role="status">{notice}</p>}
    <form key={action?.updatedAt ?? 'new'} onSubmit={e => { e.preventDefault(); if (canWrite) void save(new FormData(e.currentTarget)) }}>
      <label>Hallazgo<input name="finding" required maxLength={4000} defaultValue={action?.finding ?? ''} readOnly={!canWrite} /></label>
      <label>Acción de mejora<input name="description" required maxLength={4000} defaultValue={action?.description ?? ''} readOnly={!canWrite} /></label>
      <label>Prioridad<select name="priority" defaultValue={action?.priority ?? 'MEDIA'} disabled={!canWrite}><option value="BAJA">Baja</option><option value="MEDIA">Media</option><option value="ALTA">Alta</option><option value="CRITICA">Crítica</option></select></label>
      <label>Estado<select name="status" defaultValue={action?.status ?? 'ABIERTA'} disabled={!canWrite}><option value="ABIERTA">Abierta</option><option value="EN_CURSO">En curso</option><option value="CERRADA">Cerrada</option><option value="CANCELADA">Cancelada</option></select></label>
      <label>Responsable (ID de usuario)<input name="responsibleId" type="number" min="1" defaultValue={action?.responsibleId ?? ''} readOnly={!canWrite} /></label>
      <label>Fecha objetivo<input type="date" name="dueDate" defaultValue={action?.dueDate ?? ''} readOnly={!canWrite} /></label>
      <label>Observaciones<input name="observation" maxLength={10000} defaultValue={action?.observation ?? ''} readOnly={!canWrite} /></label>
      <small>Responsable: {action?.responsibleName ?? 'Usuario autenticado'} · Identificada: {action?.identifiedAt ?? 'al guardar'}</small>
      {canWrite && <button type="submit" className="button button-outline-dark button-sm" disabled={busy}>Guardar acción de mejora</button>}
    </form>
    {history.length > 0 && <details><summary>Historial de cambios ({history.length})</summary><ol>{history.map(event => <li key={event.id}>{event.event}: {event.detail} · {event.userName} · {formatFechaHora(event.createdAt)}</li>)}</ol></details>}
  </section>
}
