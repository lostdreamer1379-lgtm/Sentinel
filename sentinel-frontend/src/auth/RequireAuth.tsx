import { Navigate, Outlet } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";
import type { UserRole } from "@/types/auth";

export function RequireAuth({ roles }: { roles?: UserRole[] }) {
  const { user, isLoading } = useAuth();
  if (isLoading) {
    return <div className="grid min-h-screen place-items-center text-sm text-text-secondary">Checking session...</div>;
  }
  if (!user) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to="/" replace />;
  return <Outlet />;
}
