import { useState, type FormEvent } from "react";
import { Navigate, Link, useNavigate } from "react-router-dom";
import { ShieldCheck } from "lucide-react";
import { useAuth } from "@/auth/AuthContext";
import { Button } from "@/components/ui/Button";
import { FormField, inputClassName } from "@/components/ui/FormField";

export function LoginPage() {
  const { user, isLoading, login } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  if (!isLoading && user) return <Navigate to="/" replace />;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      await login(username, password);
      navigate("/", { replace: true });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Sign-in failed.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="grid min-h-screen place-items-center bg-bg-main px-4">
      <section className="sentinel-card w-full max-w-md p-7">
        <div className="mb-6 flex items-center gap-3">
          <div className="rounded-lg bg-accent-primary/15 p-2 text-accent-primary"><ShieldCheck size={22} /></div>
          <div>
            <h1 className="text-lg font-semibold text-text-primary">Sentinel</h1>
            <p className="text-xs text-text-secondary">Sign in to your operations workspace</p>
          </div>
        </div>
        <form onSubmit={handleSubmit} className="space-y-4">
          <FormField label="Username" htmlFor="login-username">
            <input id="login-username" autoComplete="username" required value={username}
              onChange={(event) => setUsername(event.target.value)} className={inputClassName} />
          </FormField>
          <FormField label="Password" htmlFor="login-password">
            <input id="login-password" type="password" autoComplete="current-password" required value={password}
              onChange={(event) => setPassword(event.target.value)} className={inputClassName} />
          </FormField>
          {error && <p role="alert" className="text-sm text-critical">{error}</p>}
          <Button type="submit" className="w-full" disabled={submitting || isLoading}>
            {submitting ? "Signing in..." : "Sign in"}
          </Button>
        </form>
        <p className="mt-5 text-center text-xs text-text-secondary">
          First run? <Link to="/bootstrap-admin" className="text-accent-primary hover:underline">Create the initial administrator</Link>
        </p>
      </section>
    </main>
  );
}
