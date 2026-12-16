import { HashRouter } from 'react-router-dom';
import { Shell } from './layout/Shell';
import { Login } from './pages/Login';
import { useStore } from './store';
import { ListaAvisos } from './ui/ListaAvisos';

export default function App() {
  const { sesion } = useStore();
  return (
    <HashRouter>
      {sesion ? <Shell /> : <Login />}
      <ListaAvisos />
    </HashRouter>
  );
}
