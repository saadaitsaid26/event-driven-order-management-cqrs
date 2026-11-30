import { useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Activity, Clock, Euro, Pause, Play, RefreshCw } from "lucide-react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { getAnalyticsWindows, getLatestAnalyticsWindow } from "@/api/analytics";
import {
  CardsSkeleton,
  EmptyState,
  ErrorBanner,
  PageHeader,
  TableSkeleton,
} from "@/components/layout/StateViews";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import {
  formatCurrency,
  formatDateTime,
  formatWindowTime,
} from "@/lib/format";

export function AnalyticsPage() {
  const [autoRefresh, setAutoRefresh] = useState(true);

  const windowsQuery = useQuery({
    queryKey: ["analytics", "windows", 20],
    queryFn: () => getAnalyticsWindows(20),
    refetchInterval: autoRefresh ? 2000 : false,
  });

  const latestQuery = useQuery({
    queryKey: ["analytics", "latest"],
    queryFn: getLatestAnalyticsWindow,
    refetchInterval: autoRefresh ? 2000 : false,
  });

  const windows = useMemo(() => windowsQuery.data ?? [], [windowsQuery.data]);
  const latest = latestQuery.data;

  const chartData = useMemo(
    () =>
      [...windows].reverse().map((w) => ({
        time: formatWindowTime(w.windowStart),
        orderCount: w.orderCount,
        totalAmount: w.totalAmount,
      })),
    [windows]
  );

  return (
    <div className="space-y-6">
      <PageHeader
        title="Analytique temps réel — Kafka Streams"
        description="Agrégation tumbling sur des fenêtres de 5 secondes (délai de grâce 2 s, déduplication par orderId)."
        actions={
          <div className="flex items-center gap-2">
            <Button
              variant="outline"
              size="sm"
              onClick={() => setAutoRefresh((prev) => !prev)}
            >
              {autoRefresh ? (
                <>
                  <Pause className="mr-1.5 h-4 w-4" />
                  Pause flux
                </>
              ) : (
                <>
                  <Play className="mr-1.5 h-4 w-4" />
                  Reprendre flux
                </>
              )}
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                void windowsQuery.refetch();
                void latestQuery.refetch();
              }}
            >
              <RefreshCw className="mr-1.5 h-4 w-4" />
              Actualiser
            </Button>
          </div>
        }
      />

      {windowsQuery.error || latestQuery.error ? (
        <ErrorBanner
          message={
            ((windowsQuery.error || latestQuery.error) as Error).message
          }
          onRetry={() => {
            void windowsQuery.refetch();
            void latestQuery.refetch();
          }}
        />
      ) : null}

      {latestQuery.isLoading ? (
        <CardsSkeleton count={3} />
      ) : (
        <div className="grid gap-4 sm:grid-cols-3">
          <Card>
            <CardHeader className="flex flex-row items-center justify-between pb-2">
              <CardTitle className="text-sm font-medium text-muted-foreground">
                Dernière fenêtre (5 s)
              </CardTitle>
              <Clock className="h-4 w-4 text-primary" />
            </CardHeader>
            <CardContent>
              <div className="text-lg font-semibold">
                {latest?.windowStart
                  ? `${formatWindowTime(latest.windowStart)} → ${formatWindowTime(latest.windowEnd)}`
                  : "En attente d'événements"}
              </div>
              <p className="mt-1 text-xs text-muted-foreground">
                Horodatage événementiel UTC
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="flex flex-row items-center justify-between pb-2">
              <CardTitle className="text-sm font-medium text-muted-foreground">
                Nombre de commandes
              </CardTitle>
              <Activity className="h-4 w-4 text-primary" />
            </CardHeader>
            <CardContent>
              <div className="text-2xl font-semibold">
                {latest?.orderCount ?? 0}
              </div>
              <p className="mt-1 text-xs text-muted-foreground">
                Commandes distinctes créées dans la fenêtre
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="flex flex-row items-center justify-between pb-2">
              <CardTitle className="text-sm font-medium text-muted-foreground">
                Total des commandes
              </CardTitle>
              <Euro className="h-4 w-4 text-primary" />
            </CardHeader>
            <CardContent>
              <div className="text-2xl font-semibold">
                {formatCurrency(
                  latest?.totalAmount ?? 0,
                  latest?.currency || "EUR"
                )}
              </div>
              <p className="mt-1 text-xs text-muted-foreground">
                Calculé par Kafka Streams (BigDecimal)
              </p>
            </CardContent>
          </Card>
        </div>
      )}

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="text-base">
              Nombre de commandes par fenêtre de 5 s
            </CardTitle>
            <CardDescription>
              Topic <code className="font-mono text-xs">analytics.order-windows.v1</code>
            </CardDescription>
          </CardHeader>
          <CardContent className="h-72">
            {chartData.length === 0 ? (
              <div className="flex h-full items-center justify-center text-sm text-muted-foreground">
                Aucune fenêtre disponible.
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" vertical={false} />
                  <XAxis dataKey="time" tick={{ fontSize: 12 }} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                  <Tooltip />
                  <Bar
                    dataKey="orderCount"
                    name="Commandes"
                    fill="var(--color-chart-1)"
                    radius={[4, 4, 0, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">
              Montant total par fenêtre de 5 s
            </CardTitle>
            <CardDescription>
              Somme des montants <code className="font-mono text-xs">order.created.v1</code> (EUR)
            </CardDescription>
          </CardHeader>
          <CardContent className="h-72">
            {chartData.length === 0 ? (
              <div className="flex h-full items-center justify-center text-sm text-muted-foreground">
                Aucune fenêtre disponible.
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" vertical={false} />
                  <XAxis dataKey="time" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} />
                  <Tooltip />
                  <Bar
                    dataKey="totalAmount"
                    name="Montant (EUR)"
                    fill="var(--color-chart-2)"
                    radius={[4, 4, 0, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <div>
            <CardTitle className="text-base">
              Historique des fenêtres de 5 secondes
            </CardTitle>
            <CardDescription>
              Résultats persistés dans <code className="font-mono text-xs">analytics_db</code>
            </CardDescription>
          </div>
          <Badge variant="outline">
            {autoRefresh ? "Actualisation 2 s" : "En pause"}
          </Badge>
        </CardHeader>
        <CardContent>
          {windowsQuery.isLoading ? (
            <TableSkeleton rows={5} />
          ) : windows.length === 0 ? (
            <EmptyState
              title="Aucune fenêtre enregistrée"
              description="Créez des commandes pour alimenter le topic order.events.v1 et observer les fenêtres de 5 secondes."
            />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Début fenêtre</TableHead>
                  <TableHead>Fin fenêtre</TableHead>
                  <TableHead className="text-right">Commandes</TableHead>
                  <TableHead className="text-right">Montant total</TableHead>
                  <TableHead className="text-right">Mis à jour</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {windows.map((w) => (
                  <TableRow key={w.windowStart}>
                    <TableCell className="font-mono text-xs">
                      {formatDateTime(w.windowStart)}
                    </TableCell>
                    <TableCell className="font-mono text-xs">
                      {formatDateTime(w.windowEnd)}
                    </TableCell>
                    <TableCell className="text-right font-medium">
                      {w.orderCount}
                    </TableCell>
                    <TableCell className="text-right font-semibold">
                      {formatCurrency(w.totalAmount, w.currency)}
                    </TableCell>
                    <TableCell className="text-right text-xs text-muted-foreground">
                      {formatDateTime(w.updatedAt)}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
