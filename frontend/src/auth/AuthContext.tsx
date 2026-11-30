import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from "react";
import Keycloak from "keycloak-js";
import { registerTokenProvider } from "@/lib/api-client";
import type { AppRole } from "@/types/api";

export interface AuthUser {
  username: string;
  fullName: string;
  email?: string;
  roles: AppRole[];
}

interface AuthContextValue {
  initialized: boolean;
  authenticated: boolean;
  oidcEnabled: boolean;
  authError: string | null;
  user: AuthUser | null;
  login: () => Promise<void>;
  logout: () => Promise<void>;
  hasAnyRole: (...roles: AppRole[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

const KEYCLOAK_ENABLED = import.meta.env.VITE_KEYCLOAK_ENABLED === "true";
const KEYCLOAK_URL = import.meta.env.VITE_KEYCLOAK_URL || "http://localhost:8081";
const KEYCLOAK_REALM = import.meta.env.VITE_KEYCLOAK_REALM || "order-management";
const KEYCLOAK_CLIENT_ID =
  import.meta.env.VITE_KEYCLOAK_CLIENT_ID || "order-frontend";

const KNOWN_ROLES: AppRole[] = [
  "ADMIN",
  "ORDER_MANAGER",
  "INVENTORY_MANAGER",
  "USER",
];

function extractRoles(keycloak: Keycloak): AppRole[] {
  const realmRoles = keycloak.tokenParsed?.realm_access?.roles || [];
  const filtered = realmRoles.filter((role): role is AppRole =>
    KNOWN_ROLES.includes(role as AppRole)
  );
  return filtered.length > 0 ? filtered : ["USER"];
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const keycloakRef = useRef<Keycloak | null>(null);
  const initStartedRef = useRef(false);

  const [initialized, setInitialized] = useState(!KEYCLOAK_ENABLED);
  const [authenticated, setAuthenticated] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);
  const [user, setUser] = useState<AuthUser | null>(null);

  useEffect(() => {
    if (!KEYCLOAK_ENABLED) {
      registerTokenProvider(null);
      return;
    }
    if (initStartedRef.current) {
      return;
    }
    initStartedRef.current = true;

    const kc = new Keycloak({
      url: KEYCLOAK_URL,
      realm: KEYCLOAK_REALM,
      clientId: KEYCLOAK_CLIENT_ID,
    });
    keycloakRef.current = kc;

    kc.init({
      onLoad: "check-sso",
      pkceMethod: "S256",
      checkLoginIframe: false,
    })
      .then((isAuth) => {
        setAuthenticated(isAuth);
        if (isAuth && kc.tokenParsed) {
          setUser({
            username:
              (kc.tokenParsed.preferred_username as string) || "utilisateur",
            fullName:
              (kc.tokenParsed.name as string) ||
              (kc.tokenParsed.preferred_username as string) ||
              "Utilisateur",
            email: kc.tokenParsed.email as string | undefined,
            roles: extractRoles(kc),
          });
          registerTokenProvider(async () => {
            try {
              await kc.updateToken(30);
            } catch {
              await kc.login();
            }
            return kc.token;
          });
        } else {
          registerTokenProvider(null);
        }
        setInitialized(true);
      })
      .catch((error: unknown) => {
        setAuthError(
          error instanceof Error
            ? error.message
            : "Impossible d'initialiser Keycloak OIDC"
        );
        setInitialized(true);
      });
  }, []);

  const login = useCallback(async () => {
    if (!KEYCLOAK_ENABLED) {
      setAuthenticated(true);
      setUser({
        username: "local-operator",
        fullName: "Opérateur local (OIDC désactivé)",
        roles: ["ADMIN"],
      });
      return;
    }
    if (!keycloakRef.current) {
      return;
    }
    await keycloakRef.current.login({
      redirectUri: window.location.origin + "/",
    });
  }, []);

  const logout = useCallback(async () => {
    if (!KEYCLOAK_ENABLED) {
      setAuthenticated(false);
      setUser(null);
      return;
    }
    registerTokenProvider(null);
    setAuthenticated(false);
    setUser(null);
    await keycloakRef.current?.logout({
      redirectUri: window.location.origin + "/login",
    });
  }, []);

  const hasAnyRole = useCallback(
    (...roles: AppRole[]) => {
      if (!user) return false;
      if (user.roles.includes("ADMIN")) return true;
      return roles.some((role) => user.roles.includes(role));
    },
    [user]
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      initialized,
      authenticated,
      oidcEnabled: KEYCLOAK_ENABLED,
      authError,
      user,
      login,
      logout,
      hasAnyRole,
    }),
    [initialized, authenticated, authError, user, login, logout, hasAnyRole]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return context;
}
