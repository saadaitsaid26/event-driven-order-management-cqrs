import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import {
  ArrowLeft,
  CheckCircle2,
  PackageCheck,
  Play,
  Plus,
  Send,
  Truck,
  XCircle,
} from "lucide-react";
import { toast } from "sonner";
import { listProducts } from "@/api/inventory";
import {
  abandonOrder,
  activateOrder,
  addOrderLine,
  deliverOrder,
  getOrder,
  getOrderHistory,
  prepareOrder,
  shipOrder,
} from "@/api/orders";
import { useAuth } from "@/auth/AuthContext";
import {
  ErrorBanner,
  PageHeader,
  TableSkeleton,
} from "@/components/layout/StateViews";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Badge } from "@/components/ui/badge";
import { Button, buttonVariants } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { invalidateAfterCommand } from "@/lib/api-client";
import {
  ORDER_STATUS_META,
  formatCurrency,
  formatDate,
  formatDateTime,
} from "@/lib/format";
import { cn } from "@/lib/utils";
import type { OrderStatus } from "@/types/api";

const LIFECYCLE_STEPS: OrderStatus[] = [
  "CREATED",
  "ACTIVATED",
  "IN_PREPARATION",
  "SHIPPED",
  "DELIVERED",
];

export function OrderDetailPage() {
  const { orderId = "" } = useParams();
  const queryClient = useQueryClient();
  const { hasAnyRole } = useAuth();
  const canManage = hasAnyRole("ADMIN", "ORDER_MANAGER");

  const [abandonOpen, setAbandonOpen] = useState(false);
  const [abandonReason, setAbandonReason] = useState("");
  const [addLineOpen, setAddLineOpen] = useState(false);
  const [lineProductId, setLineProductId] = useState("");
  const [lineQuantity, setLineQuantity] = useState(1);
  const [lineDiscount, setLineDiscount] = useState(0);

  const orderQuery = useQuery({
    queryKey: ["orders", "detail", orderId],
    queryFn: () => getOrder(orderId),
    enabled: Boolean(orderId),
  });

  const historyQuery = useQuery({
    queryKey: ["orders", "history", orderId],
    queryFn: () => getOrderHistory(orderId),
    enabled: Boolean(orderId),
  });

  const productsQuery = useQuery({
    queryKey: ["inventory", "products", "all"],
    queryFn: () => listProducts(),
  });

  const runAction = async (
    action: () => Promise<unknown>,
    successMsg: string
  ) => {
    try {
      await action();
      toast.success(successMsg);
      await invalidateAfterCommand(queryClient, [
        ["orders"],
        ["inventory"],
        ["analytics"],
      ]);
    } catch (err) {
      toast.error((err as Error).message);
    }
  };

  const addLineMutation = useMutation({
    mutationFn: () =>
      addOrderLine(orderId, {
        productId: lineProductId,
        quantity: lineQuantity,
        discountPercent: lineDiscount,
      }),
    onSuccess: async () => {
      toast.success("Ligne ajoutée");
      setAddLineOpen(false);
      await invalidateAfterCommand(queryClient, [["orders"]]);
    },
    onError: (err: Error) => toast.error(err.message),
  });

  const order = orderQuery.data;
  const history = historyQuery.data ?? [];
  const products = (productsQuery.data ?? []).filter(
    (p) => p.status !== "DISCONTINUED"
  );

  if (orderQuery.isLoading) {
    return <TableSkeleton rows={6} />;
  }

  if (orderQuery.error || !order) {
    return (
      <div className="space-y-4">
        <Link
          to="/orders"
          className={buttonVariants({ variant: "ghost", size: "sm" })}
        >
          <ArrowLeft className="mr-1.5 h-4 w-4" />
          Retour aux commandes
        </Link>
        <ErrorBanner
          message={
            (orderQuery.error as Error)?.message || "Commande introuvable"
          }
          onRetry={() => void orderQuery.refetch()}
        />
      </div>
    );
  }

  const statusMeta = ORDER_STATUS_META[order.status];
  const currentStepIndex = LIFECYCLE_STEPS.indexOf(order.status);

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-2">
        <Link
          to="/orders"
          className={buttonVariants({ variant: "ghost", size: "sm" })}
        >
          <ArrowLeft className="mr-1.5 h-4 w-4" />
          Commandes
        </Link>
      </div>

      <PageHeader
        title={`Commande ${order.orderId.slice(0, 8)}…`}
        description={`Client : ${order.customerName} · Livraison : ${order.deliveryAddress}`}
        actions={
          canManage ? (
            <div className="flex flex-wrap gap-2">
              {order.status === "CREATED" ? (
                <>
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={() => {
                      setLineProductId(products[0]?.productId || "");
                      setLineQuantity(1);
                      setLineDiscount(0);
                      setAddLineOpen(true);
                    }}
                  >
                    <Plus className="mr-1.5 h-4 w-4" />
                    Ajouter ligne
                  </Button>
                  <Button
                    size="sm"
                    onClick={() =>
                      void runAction(
                        () => activateOrder(order.orderId),
                        "Activation demandée — Saga de réservation lancée"
                      )
                    }
                  >
                    <Play className="mr-1.5 h-4 w-4" />
                    Activer
                  </Button>
                  <Button
                    variant="destructive"
                    size="sm"
                    onClick={() => setAbandonOpen(true)}
                  >
                    <XCircle className="mr-1.5 h-4 w-4" />
                    Abandonner
                  </Button>
                </>
              ) : null}

              {order.status === "ACTIVATED" ? (
                <Button
                  size="sm"
                  onClick={() =>
                    void runAction(
                      () => prepareOrder(order.orderId),
                      "Commande passée en préparation"
                    )
                  }
                >
                  <PackageCheck className="mr-1.5 h-4 w-4" />
                  Mettre en préparation
                </Button>
              ) : null}

              {order.status === "IN_PREPARATION" ? (
                <Button
                  size="sm"
                  onClick={() =>
                    void runAction(
                      () => shipOrder(order.orderId),
                      "Commande expédiée"
                    )
                  }
                >
                  <Send className="mr-1.5 h-4 w-4" />
                  Expédier
                </Button>
              ) : null}

              {order.status === "SHIPPED" ? (
                <Button
                  size="sm"
                  onClick={() =>
                    void runAction(
                      () => deliverOrder(order.orderId),
                      "Commande livrée"
                    )
                  }
                >
                  <Truck className="mr-1.5 h-4 w-4" />
                  Marquer livrée
                </Button>
              ) : null}
            </div>
          ) : null
        }
      />

      {order.status === "ABANDONED" && order.failureReason ? (
        <Alert variant="destructive">
          <XCircle className="h-4 w-4" />
          <AlertTitle>Commande abandonnée</AlertTitle>
          <AlertDescription>{order.failureReason}</AlertDescription>
        </Alert>
      ) : null}

      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <div>
            <CardTitle className="text-base">Cycle de vie</CardTitle>
            <CardDescription>
              Transitions validées par l&apos;agrégat OrderAggregate
            </CardDescription>
          </div>
          <Badge variant="outline" className={statusMeta.badgeClass}>
            {statusMeta.label}
          </Badge>
        </CardHeader>
        <CardContent>
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-5">
            {LIFECYCLE_STEPS.map((step, index) => {
              const reached =
                order.status !== "ABANDONED" && currentStepIndex >= index;
              return (
                <div
                  key={step}
                  className={cn(
                    "flex items-center gap-2 rounded-md border px-3 py-2.5 text-xs font-medium",
                    reached
                      ? "border-primary/40 bg-primary/5 text-primary"
                      : "bg-muted/30 text-muted-foreground"
                  )}
                >
                  <CheckCircle2 className="h-4 w-4 shrink-0" />
                  <span>{ORDER_STATUS_META[step].label}</span>
                </div>
              );
            })}
          </div>

          <dl className="mt-5 grid grid-cols-2 gap-4 text-sm sm:grid-cols-4">
            <div>
              <dt className="text-muted-foreground">Date commande</dt>
              <dd className="font-medium">{formatDate(order.orderDate)}</dd>
            </div>
            <div>
              <dt className="text-muted-foreground">Livraison prévue</dt>
              <dd className="font-medium">{formatDate(order.deliveryDate)}</dd>
            </div>
            <div>
              <dt className="text-muted-foreground">Devise</dt>
              <dd className="font-medium">{order.currency}</dd>
            </div>
            <div>
              <dt className="text-muted-foreground">Montant total</dt>
              <dd className="text-lg font-semibold">
                {formatCurrency(order.totalAmount, order.currency)}
              </dd>
            </div>
          </dl>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">
            Lignes de commande ({order.lines.length})
          </CardTitle>
        </CardHeader>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Produit</TableHead>
                <TableHead className="text-right">Quantité</TableHead>
                <TableHead className="text-right">Prix unitaire</TableHead>
                <TableHead className="text-right">Remise</TableHead>
                <TableHead className="text-right">Sous-total</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {order.lines.map((line) => (
                <TableRow key={line.lineId}>
                  <TableCell className="font-medium">
                    {line.productName}
                  </TableCell>
                  <TableCell className="text-right font-mono">
                    {line.quantity}
                  </TableCell>
                  <TableCell className="text-right">
                    {formatCurrency(line.unitPrice, order.currency)}
                  </TableCell>
                  <TableCell className="text-right">
                    {line.discountPercent} %
                  </TableCell>
                  <TableCell className="text-right font-semibold">
                    {formatCurrency(line.lineTotal, order.currency)}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">
            Historique des événements (Event Sourcing)
          </CardTitle>
          <CardDescription>
            Flux chronologique projeté depuis Axon Server
          </CardDescription>
        </CardHeader>
        <CardContent>
          <ol className="space-y-3 border-l pl-4">
            {history.map((item) => (
              <li key={item.eventId} className="relative text-sm">
                <span className="absolute -left-[21px] top-1.5 h-2.5 w-2.5 rounded-full bg-primary" />
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-mono text-xs font-semibold text-primary">
                    {item.eventType}
                  </span>
                  <span className="text-xs text-muted-foreground">
                    {formatDateTime(item.occurredAt)}
                  </span>
                </div>
                <p className="mt-0.5 text-muted-foreground">
                  {item.description}
                </p>
              </li>
            ))}
          </ol>
        </CardContent>
      </Card>

      {/* Abandon Dialog */}
      <Dialog open={abandonOpen} onOpenChange={setAbandonOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Abandonner la commande</DialogTitle>
          </DialogHeader>
          <div className="space-y-2">
            <Label htmlFor="abandon-reason">Motif d&apos;abandon</Label>
            <Input
              id="abandon-reason"
              value={abandonReason}
              onChange={(e) => setAbandonReason(e.target.value)}
              placeholder="Annulation demandée par le client…"
            />
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setAbandonOpen(false)}>
              Annuler
            </Button>
            <Button
              variant="destructive"
              onClick={() => {
                setAbandonOpen(false);
                void runAction(
                  () => abandonOrder(order.orderId, abandonReason),
                  "Commande abandonnée"
                );
              }}
            >
              Confirmer l&apos;abandon
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Add Line Dialog */}
      <Dialog open={addLineOpen} onOpenChange={setAddLineOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Ajouter une ligne de commande</DialogTitle>
          </DialogHeader>
          <div className="space-y-4">
            <div className="space-y-1.5">
              <Label>Produit</Label>
              <Select
                value={lineProductId}
                onValueChange={(value) => value && setLineProductId(value)}
              >
                <SelectTrigger>
                  <SelectValue placeholder="Sélectionner un produit" />
                </SelectTrigger>
                <SelectContent>
                  {products.map((p) => (
                    <SelectItem key={p.productId} value={p.productId}>
                      {p.name} — {formatCurrency(p.price)}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Quantité</Label>
                <Input
                  type="number"
                  min={1}
                  value={lineQuantity}
                  onChange={(e) => setLineQuantity(Number(e.target.value))}
                />
              </div>
              <div className="space-y-1.5">
                <Label>Remise (%)</Label>
                <Input
                  type="number"
                  min={0}
                  max={100}
                  value={lineDiscount}
                  onChange={(e) => setLineDiscount(Number(e.target.value))}
                />
              </div>
            </div>
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setAddLineOpen(false)}>
              Annuler
            </Button>
            <Button
              onClick={() => addLineMutation.mutate()}
              disabled={!lineProductId || addLineMutation.isPending}
            >
              Ajouter
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
