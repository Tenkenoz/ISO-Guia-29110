import './App.css'

function App() {
  return (
    <main className="app-shell">
      <a className="skip-link" href="#contenido">Saltar al contenido</a>
      <header>
        <p className="eyebrow">ISO/IEC 29110</p>
        <h1>ISO-Guía 29110</h1>
        <p>Base técnica del Sprint 2: biblioteca, autoevaluación y tablero.</p>
      </header>
      <section id="contenido" aria-labelledby="estado-title">
        <h2 id="estado-title">Plataforma preparada</h2>
        <p>
          La estructura React + Spring Boot + PostgreSQL está en preparación. Las funciones de
          biblioteca, autenticación, organizaciones y evaluaciones se implementarán por issues.
        </p>
      </section>
    </main>
  )
}

export default App
