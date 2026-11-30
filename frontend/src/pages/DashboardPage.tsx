import { useMemo } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import {
  Activity,
  ArrowUpRight,
  Euro,
  Package,
  ShoppingCart,
  Users,
} from "lucide-react";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { getAnalyticsWindows, getLatestAnalyticsWindow } from "@/api/analytics";
import { listCustomers } from "@/api/customers";
import { listProducts } from "@/api/inventory";
import { listOrders } from "@/api/orders";
import {
  CardsSkeleton,
  EmptyState,
  ErrorBanner,
  PageHeader,
  TableSkeleton,
} from "@/components/layout/StateViews";
import { Badge } from "@/components/ui/badge";
import { buttonVariants } from "@/components/ui/button";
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
  ORDER_STATUS_META,
  formatCurrency,
  formatDate,
  formatWindowTime,
} from "@/lib/format";
import type { OrderStatus } from "@/types/api";

const STATUS_ORDER: OrderStatus[] = [
  "CREATED",
  "ACTIVATED",
  "IN_PREPARATION",
  "SHIPPED",
  "DELIVERED",
  "ABANDONED",
];

export function DashboardPage() {
  const customersQuery = useQuery({
    queryKey: ["customers", "all"],
    queryFn: () => listCustomers(),
  });
  const productsQuery = useQuery({
    queryKey: ["products", "all"],
    queryFn: () => listProducts(),
  });
  const ordersQuery = useQuery({
    queryKey: ["orders", "all"],
    queryFn: () => listOrders(),
  });
  const windowsQuery = useQuery({
    queryKey: ["analytics", "windows", 12],
    queryFn: () => getAnalyticsWindows(12),
    refetchInterval: 4000,
  });
  const latestQuery = useQuery({
    queryKey: ["analytics", "latest"],
    queryFn: getLatestAnalyticsWindow,
    refetchInterval: 4000,
  });

  const isLoading =
    customersQuery.isLoading ||
    productsQuery.isLoading ||
    ordersQuery.isLoading;

  const firstError =
    customersQuery.error || productsQuery.error || ordersQuery.error;

  const metrics = useMemo(() => {
    const customers = customersQuery.data ?? [];
    const products = productsQuery.data ?? [];
    const orders = ordersQuery.data ?? [];

    const activeCustomers = customers.filter((c) => c.active).length;
    const totalRevenue = orders
      .filter((o) => o.status !== "ABANDONED")
      .reduce((acc, o) => acc + o.totalAmount, 0);
    const outOfStock = products.filter(
      (p) => p.status === "OUT_OF_STOCK" || p.stockQuantity === 0
    ).length;

    const statusDistribution = STATUS_ORDER.map((status) => ({
      status: ORDER_STATUS_META[status].label,
      count: orders.filter((o) => o.status === status).length,
    }));

    return {
      totalOrders: orders.length,
      totalRevenue,
      totalCustomers: customers.length,
      activeCustomers,
      totalProducts: products.length,
      outOfStock,
      statusDistribution,
      recentOrders: orders.slice(0, 6),
    };
  }, [customersQuery.data, productsQuery.data, ordersQuery.data]);

  const streamChartData = useMemo(() => {
    const items = [...(windowsQuery.data ?? [])].reverse();
    return items.map((w) => ({
      label: formatWindowTime(w.windowStart),
      orderCount: w.orderCount,
      totalAmount: w.totalAmount,
    }));
  }, [windowsQuery.data]);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Tableau de bord"
        description="Vue d'ensemble temps réel des commandes, clients, stocks et fenêtres Kafka Streams."
        actions={
          <Link to="/orders" className={buttonVariants({ size: "sm" })}>
            Nouvelle commande
            <ArrowUpRight className="ml-1.5 h-4 w-4" />
          </Link>
        }
      />

      {firstError ? (
        <ErrorBanner
          message={(firstError as Error).message}
          onRetry={() => {
            void customersQuery.refetch();
            void productsQuery.refetch();
            void ordersQuery.refetch();
          }}
        />
      ) : null}

      {isLoading ? (
        <CardsSkeleton count={4} />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Card>
            <CardHeader className="flex flex-row items-center justify-between pb-2">
              <CardTitle className="text-sm font-medium text-muted-foreground">
                Commandes totales
              </CardTitle>
              <ShoppingCart className="h-4 w-4 text-primary" />
            </CardHeader>
            <CardContent>
              <div className="text-2xl font-semibold">{metrics.totalOrders}</div>
              <p className="mt-1 text-xs text-muted-foreground">
                Dernière fenêtre 5s : {latestQuery.data?.orderCount ?? 0} cmd
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="flex flex-row items-center justify-between pb-2">
              <CardTitle className="text-sm font-medium text-muted-foreground">
                Chiffre d&apos;affaires actif
              </CardTitle>
              <Euro className="h-4 w-4 text-primary" />
            </CardHeader>
            <CardContent>
              <div className="text-2xl font-semibold">
                {formatCurrency(metrics.totalRevenue)}
              </div>
              <p className="mt-1 text-xs text-muted-foreground">
                Hors commandes abandonnées
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="flex flex-row items-center justify-between pb-2">
              <CardTitle className="text-sm font-medium text-muted-foreground">
                Clients enregistrés
              </CardTitle>
              <Users className="h-4 w-4 text-primary" />
            </CardHeader>
            <CardContent>
              <div className="text-2xl font-semibold">
                {metrics.totalCustomers}
              </div>
              <p className="mt-1 text-xs text-muted-foreground">
                {metrics.activeCustomers} actifs actuellement
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="flex flex-row items-center justify-between pb-2">
              <CardTitle className="text-sm font-medium text-muted-foreground">
                Produits catalogue
              </CardTitle>
              <Package className="h-4 w-4 text-primary" />
            </CardHeader>
            <CardContent>
              <div className="text-2xl font-semibold">
                {metrics.totalProducts}
              </div>
              <p className="mt-1 text-xs text-muted-foreground">
                {metrics.outOfStock} en rupture de stock
              </p>
            </CardContent>
          </Card>
        </div>
      )}

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="text-base">
              Répartition des statuts de commande
            </CardTitle>
            <CardDescription>
              État agrégé des projections MySQL d&apos;Order-Service
            </CardDescription>
          </CardHeader>
          <CardContent className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={metrics.statusDistribution}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis
                  dataKey="status"
                  tick={{ fontSize: 12 }}
                  interval={0}
                  angle={-15}
                  textAnchor="end"
                  height={48}
                />
                <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar
                  dataKey="count"
                  name="Commandes"
                  fill="var(--color-chart-1)"
                  radius={[4, 4, 0, 0]}
                />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <div>
              <CardTitle className="text-base">
                Flux Kafka Streams (fenêtres de 5 s)
              </CardTitle>
              <CardDescription>
                Montants agrégés en temps réel par fenêtre tumbling
              </CardDescription>
            </div>
            <Activity className="h-4 w-4 text-primary" />
          </CardHeader>
          <CardContent className="h-72">
            {streamChartData.length === 0 ? (
              <div className="flex h-full items-center justify-center text-sm text-muted-foreground">
                Aucune fenêtre analytique reçue pour le moment.
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={streamChartData}>
                  <CartesianGrid strokeDasharray="3 3" vertical={false} />
                  <XAxis dataKey="label" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} />
                  <Tooltip />
                  <Area
                    type="monotone"
                    dataKey="totalAmount"
                    name="Montant (EUR)"
                    stroke="var(--color-chart-1)"
                    fill="var(--color-chart-1)"
                    fillOpacity={0.18}
                  />
                </AreaChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <div>
            <CardTitle className="text-base">Commandes récentes</CardTitle>
            <CardDescription>
              Dernières commandes persistées via Axon Server et projetées dans MySQL
            </CardDescription>
          </div>
          <Link
            to="/orders"
            className={buttonVariants({ variant: "outline", size: "sm" })}
          >
            Tout voir
          </Link>
        </CardHeader>
        <CardContent>
          {ordersQuery.isLoading ? (
            <TableSkeleton rows={4} />
          ) : metrics.recentOrders.length === 0 ? (
            <EmptyState
              title="Aucune commande"
              description="Créez votre première commande pour déclencher le workflow événementiel et les fenêtres analytiques."
            />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Référence</TableHead>
                  <TableHead>Client</TableHead>
                  <TableHead>Date</TableHead>
                  <TableHead>Statut</TableHead>
                  <TableHead className="text-right">Total</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {metrics.recentOrders.map((order) => {
                  const statusMeta = ORDER_STATUS_META[order.status];
                  return (
                    <TableRow key={order.orderId}>
                      <TableCell className="font-mono text-xs">
                        <Link
                          to={`/orders/${order.orderId}`}
                          className="text-primary hover:underline"
                        >
                          {order.orderId.slice(0, 8)}…
                        </Link>
                      </TableCell>
                      <TableCell className="font-medium">
                        {order.customerName}
                      </TableCell>
                      <TableCell>{formatDate(order.orderDate)}</TableCell>
                      <TableCell>
                        <Badge variant="outline" className={statusMeta.badgeClass}>
                          {statusMeta.label}
                        </Badge>
                      </TableCell>
                      <TableCell className="text-right font-medium">
                        {formatCurrency(order.totalAmount, order.currency)}
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
