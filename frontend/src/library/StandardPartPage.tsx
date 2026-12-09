import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { NoEncontradaPage } from '../pages/NoEncontradaPage'
import { publicGet, type CatalogMap, type Standard, type StandardPage } from './libraryApi'

function OfficialSource({ id, code }: { id: number; code: string }) {
  const [source, setSource] = useState<Standard | null>(null)
  const [status, setStatus] = useState<'loading' | 'ready' | 'error'>('loading')
  const [retry, setRetry] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    let current = true
    setSource(null); setStatus('loading')
    async function load() {
      let page = 0
      do {
        const params = new URLSearchParams({ q: code, size: '100', page: String(page) })
        const result = await publicGet<StandardPage>(`/standards?${params}`, controller.signal)
        if (!Array.isArray(result.content) || !Number.isInteger(result.totalPages) || result.totalPages < 0) throw new Error('Respuesta inválida')
        const found = result.content.find(item => item.id === id)
        if (found) return found
        page++
        if (page >= result.totalPages) break
      } while (true)
      return null
    }
    load().then(result => { if (current) { setSource(result); setStatus('ready') } }).catch(() => { if (current) setStatus('error') })
    return () => { current = false; controller.abort() }
  }, [id, code, retry])
  let url: URL | null = null
  try {
    if (source?.officialUrl) {
      const candidate = new URL(source.officialUrl)
      if (candidate.protocol === 'http:' || candidate.protocol === 'https:') url = candidate
    }
  } catch { /* No mostrar URLs inválidas. */ }
  return <div className="library-detail-card"><h2>Fuente oficial</h2>
    {status === 'loading' ? <p role="status">Cargando fuente...</p> : status === 'error' ? <><p role="alert">No se pudo cargar la fuente.</p><button onClick={() => setRetry(n => n + 1)}>Reintentar fuente</button></> : !source ? <p>Fuente no disponible para esta norma.</p> : <>
      <p>{source.sourceStatus === 'PENDIENTE' ? 'Fuente pendiente de verificación.' : source.sourceStatus ? `Estado de la fuente: ${source.sourceStatus}` : 'Estado de la fuente no disponible.'}</p>
      {url ? <a href={url.href} target="_blank" rel="noopener noreferrer">Abrir fuente oficial</a> : <p>Enlace de la fuente no disponible.</p>}
    </>}
  </div>
}

export function StandardPartPage() {
  const { codigo = '' } = useParams()
  const [map, setMap] = useState<CatalogMap | null>(null)
  const [error, setError] = useState(false)
  const [retry, setRetry] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    let current = true
    setMap(null); setError(false)
    publicGet<CatalogMap>('/catalog/map', controller.signal).then(data => { if (current) setMap(data) }).catch(() => { if (current) setError(true) })
    return () => { current = false; controller.abort() }
  }, [codigo, retry])
  if (error) return <div className="content-band"><p role="alert">No se pudo cargar la norma.</p><button className="button button-outline-dark button-sm" onClick={() => setRetry(n => n + 1)}>Reintentar</button></div>
  if (!map) return <div className="content-band" role="status">Cargando norma...</div>
  const group = map.families.find(g => g.standards.some(s => String(s.id) === codigo || s.code === codigo))
  const standard = group?.standards.find(s => String(s.id) === codigo || s.code === codigo)
  if (!standard || !group) return <NoEncontradaPage />
  const all = map.families.flatMap(g => g.standards)
  const relations = map.relations.filter(r => r.fromStandardId === standard.id || r.toStandardId === standard.id)
  return <div className="page"><section className="page-head library-detail-head"><div className="page-head-inner"><nav className="breadcrumb" aria-label="Ruta de navegación"><Link to="/biblioteca">Biblioteca</Link><span aria-hidden="true">/</span><span>{group.family.name}</span></nav><span className="library-code library-code-lg">{standard.code}</span><p className="eyebrow">{group.family.name}</p><h1 className="display-lg">{standard.title}</h1><div className="tag-row"><span className="badge-chip">Edición {standard.edition}</span><span className="access-pill">{standard.accessType}</span></div></div></section><section className="content-band"><div className="library-detail-layout"><article className="library-detail-main"><div className="library-detail-card"><p className="eyebrow">Ficha básica</p><h2 className="display-sm">Datos de la norma</h2><dl className="meta-list"><div><dt>Tipo de documento</dt><dd>{standard.documentType}</dd></div><div><dt>Estado de la fuente</dt><dd>{standard.sourceStatus}</dd></div></dl></div><div className="library-detail-note"><p>La ficha ampliada estará disponible en una etapa posterior.</p><Link to="/biblioteca" className="button button-outline-dark button-sm">Volver a la biblioteca</Link></div></article><aside className="library-detail-aside"><OfficialSource key={standard.id} id={standard.id} code={standard.code} /><div className="library-detail-card"><h2>Relaciones</h2>{relations.length === 0 ? <p>Sin relaciones disponibles.</p> : <ul>{relations.map((r, i) => { const otherId = r.fromStandardId === standard.id ? r.toStandardId : r.fromStandardId; const other = all.find(s => s.id === otherId); return <li key={`${otherId}-${r.relationType}-${i}`}>{r.fromStandardId === standard.id ? 'Hacia' : 'Desde'} {other ? <Link to={`/biblioteca/${other.id}`}>{other.code}</Link> : `ID ${otherId}`} · {r.relationType}</li> })}</ul>}</div></aside></div></section></div>
}
