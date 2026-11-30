import '@fontsource-variable/dm-sans/wght.css'
import '@fontsource/barlow-semi-condensed/latin-700.css'
import './styles.css'
import { Boxes, ClipboardList, Plus } from 'lucide-react'
import { StrictMode, useEffect, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'
import {
  BrowserRouter,
  Link,
  Navigate,
  NavLink,
  Route,
  Routes,
  useLocation,
} from 'react-router-dom'
import { isUuid } from './api'
import { DeliveryDetailRoute } from './DeliveryDetail'
import { DeliveryList } from './DeliveryList'
import { NewDelivery } from './NewDelivery'

const paginationKey = 'algadispatch.cursors'

function readCursors(): string[] {
  const saved = sessionStorage.getItem(paginationKey)
  return saved ? saved.split(',').filter(isUuid) : []
}

function App() {
  const [cursors, setCursors] = useState(readCursors)
  const [postalCode, setPostalCode] = useState('')
  const cursor = cursors.at(-1) ?? null
  const { pathname } = useLocation()
  const main = useRef<HTMLElement>(null)

  useEffect(() => {
    window.scrollTo(0, 0)
    main.current?.focus({ preventScroll: true })
  }, [pathname, cursor, postalCode])

  function changePage(nextCursors: string[]) {
    if (!postalCode) sessionStorage.setItem(paginationKey, nextCursors.join(','))
    setCursors(nextCursors)
  }

  function filterByPostalCode(value: string) {
    if (postalCode === value) return
    setPostalCode(value)
    setCursors([])
    sessionStorage.removeItem(paginationKey)
  }

  return (
    <>
      <a className="skip-link" href="#content">
        Ir para o conteúdo
      </a>
      <header className="site-header">
        <div className="shell header-inner">
          <Link className="brand" to="/entregas">
            <span className="brand-mark">
              <Boxes size={25} strokeWidth={1.7} aria-hidden="true" />
            </span>
            <span>
              <strong>AlgaDispatch Lab</strong>
              <small>Central de expedição</small>
            </span>
          </Link>
          <nav className="site-nav" aria-label="Principal">
            <NavLink
              to="/entregas"
              end
              className={
                pathname !== '/entregas/nova' && pathname.startsWith('/entregas/')
                  ? 'active'
                  : undefined
              }
            >
              <ClipboardList size={17} aria-hidden="true" /> Entregas
            </NavLink>
            <NavLink to="/entregas/nova">
              <Plus size={17} aria-hidden="true" /> Nova entrega
            </NavLink>
          </nav>
        </div>
      </header>
      <main className="shell main" id="content" ref={main} tabIndex={-1}>
        <Routes>
          <Route path="/" element={<Navigate to="/entregas" replace />} />
          <Route
            path="/entregas"
            element={
              <DeliveryList
                key={`${postalCode}:${cursor ?? 'first'}`}
                postalCode={postalCode}
                filterByPostalCode={filterByPostalCode}
                cursor={cursor}
                pageNumber={cursors.length + 1}
                previous={() => changePage(cursors.slice(0, -1))}
                next={(nextCursor) => changePage([...cursors, nextCursor])}
              />
            }
          />
          <Route path="/entregas/nova" element={<NewDelivery />} />
          <Route path="/entregas/:deliveryId" element={<DeliveryDetailRoute />} />
          <Route
            path="*"
            element={
              <>
                <h1>Página não encontrada</h1>
                <Link className="back-link" to="/entregas">
                  Voltar para entregas
                </Link>
              </>
            }
          />
        </Routes>
      </main>
    </>
  )
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </StrictMode>,
)
