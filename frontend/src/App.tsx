import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { ProtectedRoute } from "./components/ProtectedRoute";
import { AuthPage } from "./pages/AuthPage";
import { WorkspacePage } from "./pages/WorkspacePage";

export function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<AuthPage mode="login" />} path="/login" />
        <Route element={<AuthPage mode="register" />} path="/register" />
        <Route element={<ProtectedRoute />}>
          <Route element={<WorkspacePage />} path="/app" />
        </Route>
        <Route element={<Navigate replace to="/app" />} path="*" />
      </Routes>
    </BrowserRouter>
  );
}
