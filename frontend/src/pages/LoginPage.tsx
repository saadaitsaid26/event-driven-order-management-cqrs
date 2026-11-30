import { Navigate } from "react-router-dom";
import { KeyRound, ShieldCheck } from "lucide-react";
import { useAuth } from "@/auth/AuthContext";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

export function LoginPage() {
  const { authenticated, initialized, oidcEnabled, authError, login } = useAuth();

  if (initialized && authenticated) {
    return <Navigate to="/" replace />;
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-background p-4">
      <Card className="w-full max-w-md shadow-sm">
        <CardHeader className="space-y-3">
          <div className="flex items-center justify-between">
            <div className="flex h-10 w-10 items-center justify-center rounded-md bg-primary text-primary-foreground font-semibold">
              OF
            </div>
            <Badge variant="outline">
              {oidcEnabled ? "Keycloak OIDC · PKCE" : "Développement local"}
            </Badge>
          </div>
          <div>
            <CardTitle className="text-xl">Connexion à OrderFlow</CardTitle>
            <CardDescription className="mt-1">
              Plateforme distribuée de gestion des commandes basée sur CQRS, Event
              Sourcing et Kafka Streams.
            </CardDescription>
          </div>
        </CardHeader>

        <CardContent className="space-y-5">
          {authError ? (
            <Alert variant="destructive">
              <AlertTitle>Erreur d&apos;authentification</AlertTitle>
              <AlertDescription>{authError}</AlertDescription>
            </Alert>
          ) : null}

          <div className="rounded-md border bg-muted/40 p-3.5 text-xs text-muted-foreground space-y-1.5">
            <div className="flex items-center gap-1.5 font-medium text-foreground">
              <ShieldCheck className="h-4 w-4 text-primary" />
              <span>Contrôle d&apos;accès par rôles (Keycloak)</span>
            </div>
            <p>
              Rôles gérés : <code className="font-mono">USER</code>,{" "}
              <code className="font-mono">ORDER_MANAGER</code>,{" "}
              <code className="font-mono">INVENTORY_MANAGER</code>,{" "}
              <code className="font-mono">ADMIN</code>.
            </p>
          </div>

          <Button
            type="button"
            className="w-full"
            size="lg"
            onClick={() => void login()}
            disabled={!initialized}
          >
            <KeyRound className="mr-2 h-4 w-4" />
            {oidcEnabled
              ? "Se connecter avec Keycloak (PKCE)"
              : "Accéder au tableau de bord"}
          </Button>
        </CardContent>
      </Card>
    </div>
  );
}
