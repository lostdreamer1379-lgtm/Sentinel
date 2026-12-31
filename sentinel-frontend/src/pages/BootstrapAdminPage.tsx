import { useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";
import * as authApi from "@/lib/auth";
import { Button } from "@/components/ui/Button";
import { FormField, inputClassName } from "@/components/ui/FormField";

export function BootstrapAdminPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  useEffect(() => {
    if (user) navigate("/", { replace: true });
  }, [user, navigate]);
  if (user) {
    return null;
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      await authApi.bootstrapAdmin(username, password);
      await login(username, password);
      navigate("/", { replace: true });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Administrator setup failed.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="grid min-h-screen place-items-center bg-bg-main px-4">
      <section className="sentinel-card w-full max-w-md p-7">
        <h1 className="text-lg font-semibold text-text-primary">Initial administrator</h1>
        <p className="mb-5 mt-1 text-xs text-text-secondary">This one-time setup is available only before the first account exists.</p>
        <form onSubmit={handleSubmit} className="space-y-4">
          <FormField label="Username" htmlFor="bootstrap-username">
            <input id="bootstrap-username" required minLength={3} autoComplete="username" value={username}
              onChange={(event) => setUsername(event.target.value)} className={inputClassName} />
          </FormField>
          <FormField label="Password (at least 12 characters)" htmlFor="bootstrap-password">
            <input id="bootstrap-password" type="password" required minLength={12}
              autoComplete="new-password" value={password}
              onChange={(event) => setPassword(event.target.value)} className={inputClassName} />
          </FormField>
          {error && <p role="alert" className="text-sm text-critical">{error}</p>}
          <Button type="submit" className="w-full" disabled={submitting}>
            {submitting ? "Creating account..." : "Create administrator"}
          </Button>
        </form>
        <p className="mt-4 text-center text-xs text-text-secondary"><Link to="/login" className="text-accent-primary hover:underline">Back to sign in</Link></p>
      </section>
    </main>
  );
}
