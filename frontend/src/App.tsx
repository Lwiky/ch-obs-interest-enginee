import { useState } from 'react'
import { createTheme, CssBaseline, ThemeProvider } from '@mui/material'
import Header, { type PageKey } from './components/Header'
import SimulatorPage from './pages/SimulatorPage'
import AdminPage from './pages/AdminPage'
import LedgerPage from './pages/LedgerPage'
import TestRunnerPage from './pages/TestRunnerPage'

const theme = createTheme({
  palette: {
    primary: { main: '#DB0011', dark: '#A5000C' },
    secondary: { main: '#0A1E3C' },
    background: { default: '#F5F6F7', paper: '#FFFFFF' },
    text: { primary: '#1A1A1A', secondary: '#5C5C5C' },
  },
  typography: { fontFamily: 'Roboto, Inter, system-ui, sans-serif', button: { textTransform: 'none' } },
  shape: { borderRadius: 10 },
})

export default function App() {
  const [page, setPage] = useState<PageKey>('simulator')

  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <Header page={page} onNavigate={setPage} />
      {page === 'simulator' && <SimulatorPage />}
      {page === 'admin' && <AdminPage />}
      {page === 'ledger' && <LedgerPage />}
      {page === 'tests' && <TestRunnerPage />}
    </ThemeProvider>
  )
}
