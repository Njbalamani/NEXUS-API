import type { ReactNode } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { Layout, Loading } from './components/Layout';
import { useAuth } from './context/AuthContext';
import { Admin } from './pages/Admin';
import { Analytics } from './pages/Analytics';
import { ApiDetail } from './pages/ApiDetail';
import { ApiKeys } from './pages/ApiKeys';
import { AuthPage } from './pages/AuthPage';
import { Catalog } from './pages/Catalog';
import { Dashboard } from './pages/Dashboard';
import { MyApis } from './pages/MyApis';
import { Subscriptions } from './pages/Subscriptions';
import { TeamsProjects } from './pages/TeamsProjects';
import { Tester } from './pages/Tester';

function Protected({ children }: { children: ReactNode }) {
  const { user, ready } = useAuth();
  if (!ready) return <Loading />;
  if (!user) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

function AdminOnly({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  if (user?.role !== 'ADMIN') return <Navigate to="/dashboard" replace />;
  return <>{children}</>;
}

export default function App() {
  const { user } = useAuth();
  return (
    <Routes>
      <Route path="/login" element={user ? <Navigate to="/dashboard" replace /> : <AuthPage mode="login" />} />
      <Route path="/register" element={user ? <Navigate to="/dashboard" replace /> : <AuthPage mode="register" />} />
      <Route element={<Protected><Layout /></Protected>}>
        <Route path="/dashboard" element={<Dashboard />} />
        <Route path="/catalog" element={<Catalog />} />
        <Route path="/catalog/:id" element={<ApiDetail />} />
        <Route path="/my-apis" element={<MyApis />} />
        <Route path="/subscriptions" element={<Subscriptions />} />
        <Route path="/analytics" element={<Analytics />} />
        <Route path="/tester" element={<Tester />} />
        <Route path="/keys" element={<ApiKeys />} />
        <Route path="/teams" element={<TeamsProjects />} />
        <Route path="/admin" element={<AdminOnly><Admin /></AdminOnly>} />
      </Route>
      <Route path="/" element={<Navigate to={user ? '/dashboard' : '/login'} replace />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
