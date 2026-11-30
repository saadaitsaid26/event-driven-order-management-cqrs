import { describe, expect, it, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { AppRoutes } from "@/App";
import { AuthProvider } from "@/auth/AuthContext";
import { TooltipProvider } from "@/components/ui/tooltip";

function renderApp(initialRoute = "/login") {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <TooltipProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={[initialRoute]}>
            <AppRoutes />
          </MemoryRouter>
        </AuthProvider>
      </TooltipProvider>
    </QueryClientProvider>
  );
}

describe("OrderFlow Frontend", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    window.ResizeObserver = class {
      observe() {}
      unobserve() {}
      disconnect() {}
    };
  });

  it("redirects unauthenticated user to /login and signs in", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify([]), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      })
    );

    renderApp("/");

    expect(
      await screen.findByText(/Connexion à OrderFlow/i)
    ).toBeInTheDocument();

    const user = userEvent.setup();
    await user.click(
      screen.getByRole("button", { name: /Accéder au tableau de bord/i })
    );

    await waitFor(() => {
      expect(screen.getByText(/Commandes totales/i)).toBeInTheDocument();
    });
  });

  it("validates customer form inputs before submitting", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify([]), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      })
    );

    renderApp("/login");
    const user = userEvent.setup();

    await user.click(
      screen.getByRole("button", { name: /Accéder au tableau de bord/i })
    );
    await user.click(await screen.findByRole("link", { name: /Clients/i }));
    await user.click(
      await screen.findByRole("button", { name: /Nouveau client/i })
    );

    await user.type(screen.getByLabelText(/Nom complet/i), "A");
    await user.type(screen.getByLabelText(/^Email$/i), "not-an-email");
    await user.click(screen.getByRole("button", { name: /Enregistrer/i }));

    expect(
      await screen.findByText(/Adresse email invalide/i)
    ).toBeInTheDocument();
    const postCalls = fetchSpy.mock.calls.filter(
      ([, init]) => init?.method === "POST"
    );
    expect(postCalls).toHaveLength(0);
  });

  it("renders real analytics windows returned by Analytics-Service", async () => {
    const sampleWindow = {
      windowStart: "2026-03-01T10:00:00Z",
      windowEnd: "2026-03-01T10:00:05Z",
      orderCount: 4,
      totalAmount: 1240.5,
      currency: "EUR",
      updatedAt: "2026-03-01T10:00:05Z",
    };

    vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
      const url = String(input);
      if (url.includes("/api/analytics/orders/latest")) {
        return new Response(JSON.stringify(sampleWindow), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        });
      }
      if (url.includes("/api/analytics/orders/windows")) {
        return new Response(JSON.stringify([sampleWindow]), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        });
      }
      return new Response(JSON.stringify([]), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    });

    renderApp("/login");
    const user = userEvent.setup();

    await user.click(
      screen.getByRole("button", { name: /Accéder au tableau de bord/i })
    );
    await user.click(
      await screen.findByRole("link", { name: /Analytique Kafka/i })
    );

    expect(
      await screen.findByText(/Analytique temps réel — Kafka Streams/i)
    ).toBeInTheDocument();
    expect((await screen.findAllByText("4")).length).toBeGreaterThanOrEqual(1);
  });
});
