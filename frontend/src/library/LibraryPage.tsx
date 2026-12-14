import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import isoLogo from '../assets/iso-logo.svg'
import { SearchIcon } from '../components/FieldIcons'
import { Speechmark } from '../components/Speechmark'
import { etiqueta, relationTypeLabels } from './catalogLabels'
import { publicGet, type CatalogMap, type Family, type MapStandard, type StandardPage } from './libraryApi'

const typeLabels: Record<string, string> = { VISION_GENERAL: 'Visión general', PERFIL: 'Perfiles', EVALUACION_CERTIFICACION: 'Evaluación y certificación', GUIA: 'Guías' }

type Load<T> = { state: 'loading' } | { state: 'error' } | { state: 'ready'; data: T }

type MapRelation = CatalogMap['relations'][number]

const inverseRelationTypes: Record<string, string> = {
  COMPLEMENTA: 'COMPLEMENTADA_POR',
  SE_BASA_EN: 'BASE_DE',
  GUIA_DE: 'GUIADA_POR',
  AMPLIA: 'AMPLIADA_POR',
  EVALUA: 'EVALUADA_POR',
  CERTIFICA: 'CERTIFICADA_POR',
}

function RelacionesMapa({ relations, standards }: { relations: MapRelation[]; standards: MapStandard[] }) {
  const [selectedId, setSelectedId] = useState('')
  if (relations.length === 0) return null
  const byId = new Map(standards.map((standard) => [standard.id, standard]))
  const selectedKey = byId.has(Number(selectedId)) ? selectedId : ''
  const selected = byId.get(Number(selectedKey))
  const relacionadas = selected
    ? relations.flatMap((relation) => {
        if (relation.fromStandardId === selected.id) {
          const other = byId.get(relation.toStandardId)
          return other
            ? [{
                key: `${relation.fromStandardId}-${relation.toStandardId}-${relation.relationType}-out`,
                label: etiqueta(relationTypeLabels, relation.relationType),
                typeClass: relation.relationType.toLowerCase(),
                other,
              }]
            : []
        }
        if (relation.toStandardId === selected.id) {
          const other = byId.get(relation.fromStandardId)
          return other
            ? [{
                key: `${relation.fromStandardId}-${relation.toStandardId}-${relation.relationType}-in`,
                label: etiqueta(
                  relationTypeLabels,
                  inverseRelationTypes[relation.relationType] ?? relation.relationType,
                ),
                typeClass: relation.relationType.toLowerCase(),
                other,
              }]
            : []
        }
        return []
      })
    : []

  return (
    <section className="library-relations" aria-labelledby="relations-title">
      <div className="library-relations-head">
        <div>
          <p className="eyebrow">Trazabilidad del catálogo</p>
          <h3 id="relations-title">Relaciones entre normas</h3>
        </div>
        <span className="badge-chip">{relations.length === 1 ? '1 relación' : `${relations.length} relaciones`}</span>
      </div>
      <div className="relation-selector">
        <label htmlFor="relation-standard">Norma</label>
        <div className="relation-select-control">
          <select
            id="relation-standard"
            value={selectedKey}
            onChange={(event) => setSelectedId(event.target.value)}
          >
            <option value="">Selecciona una norma...</option>
            {standards.map((standard) => (
              <option key={standard.id} value={standard.id}>
                {standard.code} · {standard.title}
              </option>
            ))}
          </select>
        </div>
      </div>
      {selected && (
        <div className="relation-results" aria-live="polite">
          <div className="relation-results-head">
            <h4>Relaciones de {selected.code}</h4>
            <span>{relacionadas.length === 1 ? '1 norma relacionada' : `${relacionadas.length} normas relacionadas`}</span>
          </div>
          {relacionadas.length === 0 ? (
            <p className="relation-empty">Esta norma no tiene relaciones visibles en el mapa.</p>
          ) : (
            <ul className="relation-list">
              {relacionadas.map((relacion) => (
                <li className="relation-item" key={relacion.key}>
                  <span className={`relation-badge relation-badge--${relacion.typeClass}`}>
                    {relacion.label}
                  </span>
                  <Link
                    className="relation-target"
                    to={`/biblioteca/${relacion.other.id}`}
                    aria-label={`${relacion.other.code}: ${relacion.other.title}`}
                  >
                    <span className="relation-target-copy">
                      <span className="relation-code">{relacion.other.code}</span>
                      <span className="relation-title">{relacion.other.title}</span>
                    </span>
                    <span className="relation-open" aria-hidden="true">Ver ficha →</span>
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </section>
  )
}

export function LibraryPage() {
  const [query, setQuery] = useState('')
  const [familyId, setFamilyId] = useState('')
  const [page, setPage] = useState(0)
  const [retry, setRetry] = useState(0)
  const [families, setFamilies] = useState<Load<Family[]>>({ state: 'loading' })
  const [map, setMap] = useState<Load<CatalogMap>>({ state: 'loading' })
  const [mapFilter, setMapFilter] = useState<Load<{ key: string; ids: number[] }>>({ state: 'loading' })
  const [lastPage, setLastPage] = useState<StandardPage | null>(null)
  const [results, setResults] = useState<Load<StandardPage>>({ state: 'loading' })

  useEffect(() => {
    const controller = new AbortController()
    let current = true
    setFamilies({ state: 'loading' }); setMap({ state: 'loading' })
    publicGet<Family[]>('/families', controller.signal).then(data => { if (current) setFamilies({ state: 'ready', data }) }).catch(() => { if (current) setFamilies({ state: 'error' }) })
    publicGet<CatalogMap>('/catalog/map', controller.signal).then(data => { if (current) setMap({ state: 'ready', data }) }).catch(() => { if (current) setMap({ state: 'error' }) })
    return () => { current = false; controller.abort() }
  }, [retry])
  useEffect(() => {
    const controller = new AbortController()
    let current = true
    setResults({ state: 'loading' })
    const params = new URLSearchParams({ page: String(page), size: '12' })
    if (query.trim()) params.set('q', query.trim())
    if (familyId) params.set('familyId', familyId)
    publicGet<StandardPage>(`/standards?${params}`, controller.signal).then(data => { if (current) { setLastPage(data); setResults({ state: 'ready', data }) } }).catch(() => { if (current) setResults({ state: 'error' }) })
    return () => { current = false; controller.abort() }
  }, [query, familyId, page, retry])

  const filterKey = JSON.stringify([query.trim(), familyId])
  useEffect(() => {
    const controller = new AbortController()
    let current = true
    if (!query.trim() && !familyId) return () => { current = false; controller.abort() }
    setMapFilter({ state: 'loading' })
    const load = async () => {
      const ids: number[] = []
      let pageNumber = 0
      let totalPages: number
      do {
        const params = new URLSearchParams({ page: String(pageNumber), size: '100' })
        if (query.trim()) params.set('q', query.trim())
        if (familyId) params.set('familyId', familyId)
        const result = await publicGet<StandardPage>(`/standards?${params}`, controller.signal)
        ids.push(...result.content.map(standard => standard.id))
        totalPages = result.totalPages
        pageNumber++
      } while (pageNumber < totalPages)
      if (current) setMapFilter({ state: 'ready', data: { key: filterKey, ids } })
    }
    load().catch(() => { if (current) setMapFilter({ state: 'error' }) })
    return () => { current = false; controller.abort() }
  }, [query, familyId, filterKey, retry])

  const filtered = Boolean(query.trim() || familyId)
  const filtering = filtered && (mapFilter.state === 'loading' || (mapFilter.state === 'ready' && mapFilter.data.key !== filterKey))
  const ids = new Set(mapFilter.state === 'ready' && mapFilter.data.key === filterKey ? mapFilter.data.ids : [])
  const visibleMap = map.state === 'ready' && !filtering && (!filtered || mapFilter.state === 'ready')
    ? { families: map.data.families.map(group => ({ ...group, standards: group.standards.filter(s => !filtered || ids.has(s.id)) })).filter(group => group.standards.length > 0), relations: map.data.relations }
    : null

  const all = visibleMap ? visibleMap.families.flatMap(group => group.standards) : []
  const visibleIds = new Set(all.map(s => s.id))
  const relations = visibleMap?.relations.filter(r => visibleIds.has(r.fromStandardId) && visibleIds.has(r.toStandardId)) ?? []
  return <div className="page">
    <section className="page-head library-head"><div className="page-head-inner library-head-inner"><div className="library-head-copy"><p className="eyebrow">M1 · Biblioteca y guía</p><h1 className="display-lg">Biblioteca</h1><p className="lead">Explora las familias de normas, sus partes y relaciones.</p><div className="tag-row"><span className="badge-chip">Buscador por palabra clave</span><span className="badge-chip">Mapa de la familia</span></div></div><div className="library-head-logo"><img src={isoLogo} alt="Logo ISO" /></div></div></section>
    <section className="content-band library-toolbar-band" aria-label="Buscador de la biblioteca"><div className="library-toolbar"><div className="library-search" role="search"><div className="field"><label className="field-label" htmlFor="library-search">Buscar en la biblioteca</label><span className="field-control"><SearchIcon className="field-icon" /><input id="library-search" type="search" maxLength={120} placeholder="Código, título o palabra clave" value={query} onChange={e => { setQuery(e.target.value); setPage(0) }} /></span></div>{query && <button className="button button-outline-dark button-sm" onClick={() => { setQuery(''); setPage(0) }}>Limpiar</button>}</div>
    {families.state === 'ready' && <div className="field"><label htmlFor="family-filter" className="field-label">Familia</label><select id="family-filter" value={familyId} onChange={e => { setFamilyId(e.target.value); setPage(0) }}><option value="">Todas las familias</option>{families.data.map(f => <option key={f.id} value={f.id}>{f.name}</option>)}</select></div>}
    {families.state === 'error' && <p role="alert">No se pudieron cargar las familias.</p>}</div></section>
    <section id="mapa-familia" className="content-band library-map-band" aria-labelledby="map-title"><div className="section-head"><div><p className="eyebrow">Mapa de la familia</p><h2 id="map-title" className="display-lg">Mapa del catálogo</h2></div></div>
    {map.state === 'loading' && <p role="status">Cargando mapa...</p>}{map.state === 'error' && <p role="alert">No se pudo cargar el mapa.</p>}
    <div aria-live="polite" aria-atomic="true">{filtering && <p>Actualizando mapa...</p>}{visibleMap && <p>{visibleMap.families.length === 0 ? (filtered ? 'No hay resultados en el mapa.' : 'No hay familias disponibles.') : `${all.length} documentos en el mapa.`}</p>}</div>{filtered && mapFilter.state === 'error' && <p role="alert">No se pudo filtrar el mapa.</p>}
    {visibleMap && (visibleMap.families.length === 0 ? null : <div className="family-map"><div className="family-map-hub"><strong>Catálogo</strong><Speechmark size="md" /></div><div className="family-map-groups">{visibleMap.families.map(group => <div className="family-map-group" key={group.family.id}><div className="family-map-group-head"><h3>{group.family.name}</h3></div>{group.family.description && <p>{group.family.description}</p>}<div className="family-map-nodes">{group.standards.map(s => <Link className="family-map-node" key={s.id} to={`/biblioteca/${s.id}`} aria-label={`Abrir ${s.code}: ${s.title}`}>{s.code}</Link>)}</div></div>)}</div></div>)}
    <RelacionesMapa relations={relations} standards={all} /></section>
    <section id="catalogo" className="content-band library-catalog" aria-labelledby="catalog-title"><div className="section-head"><div><p className="eyebrow">Índice general</p><h2 className="display-lg" id="catalog-title">Catálogo</h2></div></div>
    <div aria-live="polite" aria-atomic="true">{results.state === 'loading' && <p>Cargando normas...</p>}{results.state === 'ready' && <p className="library-count">{results.data.totalElements} normas · Página {results.data.totalPages ? results.data.page + 1 : 0} de {results.data.totalPages}</p>}</div>{results.state === 'error' && <p role="alert">No se pudieron cargar las normas.</p>}
    {results.state === 'ready' && <>{results.data.content.length === 0 ? <div className="empty-state library-empty"><Speechmark size="md" /><p>Sin resultados.</p></div> : Object.entries(results.data.content.reduce<Record<string, typeof results.data.content>>((groups, s) => { (groups[s.documentType] ??= []).push(s); return groups }, {})).map(([type, standards], index) => <section className="library-group" key={type}><div className="library-group-head"><div className="library-group-title"><span className="library-group-number">{String(index + 1).padStart(2, '0')}</span><div><h3>{typeLabels[type] ?? type}</h3></div></div><span className="badge-chip">{standards?.length} documentos</span></div><div className="library-grid">{standards?.map(s => <Link key={s.id} className="library-card" to={`/biblioteca/${s.id}`}><div className="library-card-top"><span className="library-code">{s.code}</span><span className="access-pill">{s.accessType}</span></div><h4>{s.title}</h4><p>{s.family.name} · {s.edition}</p><span className="library-card-link">Abrir ficha →</span></Link>)}</div></section>)}</>}
    {lastPage && <nav aria-label="Paginación"><button className="button button-outline-dark button-sm" aria-disabled={results.state !== 'ready' || page === 0} onClick={() => { if (results.state === 'ready' && page > 0) setPage(p => p - 1) }}>Anterior</button> <button className="button button-outline-dark button-sm" aria-disabled={results.state !== 'ready' || page + 1 >= lastPage.totalPages} onClick={() => { if (results.state === 'ready' && page + 1 < lastPage.totalPages) setPage(p => p + 1) }}>Siguiente</button></nav>}
    {(results.state === 'error' || map.state === 'error' || families.state === 'error' || (filtered && mapFilter.state === 'error')) && <button className="button button-outline-dark button-sm" onClick={() => setRetry(n => n + 1)}>Reintentar</button>}</section>
  </div>
}
