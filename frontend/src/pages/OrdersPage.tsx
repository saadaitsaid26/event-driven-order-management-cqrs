import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useFieldArray, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Link } from "react-router-dom";
import { z } from "zod";
import { ArrowRight, Plus, Trash2 } from "lucide-react";
import { toast } from "sonner";
import { listCustomers } from "@/api/customers";
import { listProducts } from "@/api/inventory";
import { createOrder, listOrders } from "@/api/orders";
import { useAuth } from "@/auth/AuthContext";
import {
  EmptyState,
  ErrorBanner,
  PageHeader,
  TableSkeleton,
} from "@/components/layout/StateViews";
import { Badge } from "@/components/ui/badge";
import { Button, buttonVariants } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogDescription,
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
import { ORDER_STATUS_META, formatCurrency, formatDate } from "@/lib/format";
import type { OrderStatus } from "@/types/api";

const orderLineSchema = z.object({
  productId: z.string().min(1, "Produit requis"),
  quantity: z.coerce.number().int().min(1, "Quantité >= 1"),
  discountPercent: z.coerce.number().min(0).max(100, "Remise 0..100%"),
});

const createOrderSchema = z.object({
  customerId: z.string().min(1, "Client obligatoire"),
  deliveryAddress: z.string().trim().min(3, "Adresse de livraison requise"),
  deliveryDate: z.string().optional(),
  lines: z.array(orderLineSchema).min(1, "Au moins une ligne requise"),
});

type CreateOrderFormValues = z.infer<typeof createOrderSchema>;

export function OrdersPage() {
  const queryClient = useQueryClient();
  const { hasAnyRole } = useAuth();
  const canManage = hasAnyRole("ADMIN", "ORDER_MANAGER");

  const [customerFilter, setCustomerFilter] = useState("all");
  const [statusFilter, setStatusFilter] = useState("all");
  const [createOpen, setCreateOpen] = useState(false);

  const ordersQuery = useQuery({
    queryKey: ["orders", customerFilter, statusFilter],
    queryFn: () =>
      listOrders({
        customerId: customerFilter === "all" ? undefined : customerFilter,
        status:
          statusFilter === "all" ? undefined : (statusFilter as OrderStatus),
      }),
  });

  const customersQuery = useQuery({
    queryKey: ["customers", "active"],
    queryFn: () => listCustomers({ active: true }),
  });

  const productsQuery = useQuery({
    queryKey: ["inventory", "products", "all"],
    queryFn: () => listProducts(),
  });

  const form = useForm<CreateOrderFormValues>({
    resolver: zodResolver(createOrderSchema),
    defaultValues: {
      customerId: "",
      deliveryAddress: "",
      deliveryDate: "",
      lines: [{ productId: "", quantity: 1, discountPercent: 0 }],
    },
  });

  const { fields, append, remove } = useFieldArray({
    control: form.control,
    name: "lines",
  });

  const createMutation = useMutation({
    mutationFn: (values: CreateOrderFormValues) =>
      createOrder({
        customerId: values.customerId,
        deliveryAddress: values.deliveryAddress,
        deliveryDate: values.deliveryDate || undefined,
        lines: values.lines,
      }),
    onSuccess: async () => {
      toast.success("Commande créée et événement publié");
      setCreateOpen(false);
      await invalidateAfterCommand(queryClient, [["orders"], ["analytics"]]);
    },
    onError: (err: Error) => toast.error(err.message),
  });

  const customers = customersQuery.data ?? [];
  const products = (productsQuery.data ?? []).filter(
    (p) => p.status !== "DISCONTINUED"
  );
  const productById = new Map(products.map((p) => [p.productId, p]));

  const watchedLines = form.watch("lines");
  const estimatedTotal = watchedLines.reduce((sum, line) => {
    const prod = productById.get(line.productId);
    if (!prod) return sum;
    const qty = Number(line.quantity) || 0;
    const disc = Number(line.discountPercent) || 0;
    const lineAmount = prod.price * qty * ((100 - disc) / 100);
    return sum + Math.round(lineAmount * 100) / 100;
  }, 0);

  const openCreate = () => {
    const firstCustomer = customers[0];
    const firstProduct = products[0];
    form.reset({
      customerId: firstCustomer?.customerId || "",
      deliveryAddress: firstCustomer?.address || "",
      deliveryDate: "",
      lines: [
        {
          productId: firstProduct?.productId || "",
          quantity: 1,
          discountPercent: 0,
        },
      ],
    });
    setCreateOpen(true);
  };

  const orders = ordersQuery.data ?? [];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Commandes"
        description="Création multi-lignes, cycle de vie strict et orchestration Saga de réservation de stock."
        actions={
          canManage ? (
            <Button
              onClick={openCreate}
              disabled={customers.length === 0 || products.length === 0}
            >
              <Plus className="mr-1.5 h-4 w-4" />
              Nouvelle commande
            </Button>
          ) : null
        }
      />

      <Card>
        <CardContent className="p-4">
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
            <Select
              value={customerFilter}
              onValueChange={(value) => value && setCustomerFilter(value)}
            >
              <SelectTrigger className="w-full sm:w-64">
                <SelectValue placeholder="Filtrer par client" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="all">Tous les clients</SelectItem>
                {customers.map((c) => (
                  <SelectItem key={c.customerId} value={c.customerId}>
                    {c.name}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <Select
              value={statusFilter}
              onValueChange={(value) => value && setStatusFilter(value)}
            >
              <SelectTrigger className="w-full sm:w-52">
                <SelectValue placeholder="Filtrer par statut" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="all">Tous les statuts</SelectItem>
                {(Object.keys(ORDER_STATUS_META) as OrderStatus[]).map(
                  (status) => (
                    <SelectItem key={status} value={status}>
                      {ORDER_STATUS_META[status].label}
                    </SelectItem>
                  )
                )}
              </SelectContent>
            </Select>
          </div>
        </CardContent>
      </Card>

      {ordersQuery.error ? (
        <ErrorBanner
          message={(ordersQuery.error as Error).message}
          onRetry={() => void ordersQuery.refetch()}
        />
      ) : null}

      {ordersQuery.isLoading ? (
        <TableSkeleton />
      ) : orders.length === 0 ? (
        <EmptyState
          title="Aucune commande"
          description="Créez une commande multi-lignes pour initier le cycle de vie et la saga de stock."
        />
      ) : (
        <Card>
          <CardContent className="p-0">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>ID</TableHead>
                  <TableHead>Client</TableHead>
                  <TableHead>Commande</TableHead>
                  <TableHead>Livraison</TableHead>
                  <TableHead className="text-right">Lignes</TableHead>
                  <TableHead>Statut</TableHead>
                  <TableHead className="text-right">Total</TableHead>
                  <TableHead className="text-right">Détail</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {orders.map((order) => {
                  const statusMeta = ORDER_STATUS_META[order.status];
                  return (
                    <TableRow key={order.orderId}>
                      <TableCell className="font-mono text-xs">
                        {order.orderId.slice(0, 8)}…
                      </TableCell>
                      <TableCell className="font-medium">
                        {order.customerName}
                      </TableCell>
                      <TableCell>{formatDate(order.orderDate)}</TableCell>
                      <TableCell>{formatDate(order.deliveryDate)}</TableCell>
                      <TableCell className="text-right">
                        {order.lineCount}
                      </TableCell>
                      <TableCell>
                        <Badge variant="outline" className={statusMeta.badgeClass}>
                          {statusMeta.label}
                        </Badge>
                      </TableCell>
                      <TableCell className="text-right font-semibold">
                        {formatCurrency(order.totalAmount, order.currency)}
                      </TableCell>
                      <TableCell className="text-right">
                        <Link
                          to={`/orders/${order.orderId}`}
                          className={buttonVariants({ variant: "ghost", size: "sm" })}
                        >
                          Ouvrir
                          <ArrowRight className="ml-1 h-3.5 w-3.5" />
                        </Link>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </CardContent>
        </Card>
      )}

      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>Nouvelle commande multi-lignes</DialogTitle>
            <DialogDescription>
              Les prix unitaires sont validés auprès d&apos;Inventory-Service. La
              remise est exprimée en pourcentage (0 à 100 %).
            </DialogDescription>
          </DialogHeader>
          <form
            onSubmit={form.handleSubmit((values) =>
              createMutation.mutate(values)
            )}
            className="space-y-4"
          >
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label>Client</Label>
                <Select
                  value={form.watch("customerId")}
                  onValueChange={(value) => {
                    if (!value) return;
                    form.setValue("customerId", value);
                    const found = customers.find((c) => c.customerId === value);
                    if (found && !form.getValues("deliveryAddress")) {
                      form.setValue("deliveryAddress", found.address);
                    }
                  }}
                >
                  <SelectTrigger>
                    <SelectValue placeholder="Sélectionner un client" />
                  </SelectTrigger>
                  <SelectContent>
                    {customers.map((c) => (
                      <SelectItem key={c.customerId} value={c.customerId}>
                        {c.name}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="order-delivery-date">
                  Date de livraison (optionnelle)
                </Label>
                <Input
                  id="order-delivery-date"
                  type="date"
                  {...form.register("deliveryDate")}
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="order-address">Adresse de livraison</Label>
              <Input
                id="order-address"
                {...form.register("deliveryAddress")}
              />
            </div>

            <div className="space-y-2.5">
              <div className="flex items-center justify-between">
                <Label>Lignes de commande</Label>
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() =>
                    append({
                      productId: products[0]?.productId || "",
                      quantity: 1,
                      discountPercent: 0,
                    })
                  }
                >
                  <Plus className="mr-1 h-3.5 w-3.5" />
                  Ajouter une ligne
                </Button>
              </div>

              <div className="space-y-2 max-h-60 overflow-y-auto pr-1">
                {fields.map((field, index) => {
                  const selectedProd = productById.get(
                    watchedLines[index]?.productId || ""
                  );
                  return (
                    <div
                      key={field.id}
                      className="grid grid-cols-12 items-end gap-2 rounded-md border bg-muted/30 p-2.5"
                    >
                      <div className="col-span-12 sm:col-span-6 space-y-1">
                        <Label className="text-xs">Produit</Label>
                        <Select
                          value={watchedLines[index]?.productId || ""}
                          onValueChange={(value) => {
                            if (value) form.setValue(`lines.${index}.productId`, value);
                          }}
                        >
                          <SelectTrigger>
                            <SelectValue placeholder="Produit" />
                          </SelectTrigger>
                          <SelectContent>
                            {products.map((p) => (
                              <SelectItem key={p.productId} value={p.productId}>
                                {p.name} — {formatCurrency(p.price)} (stock{" "}
                                {p.stockQuantity})
                              </SelectItem>
                            ))}
                          </SelectContent>
                        </Select>
                      </div>
                      <div className="col-span-4 sm:col-span-2 space-y-1">
                        <Label className="text-xs">Qté</Label>
                        <Input
                          type="number"
                          min={1}
                          {...form.register(`lines.${index}.quantity`)}
                        />
                      </div>
                      <div className="col-span-5 sm:col-span-3 space-y-1">
                        <Label className="text-xs">Remise %</Label>
                        <Input
                          type="number"
                          min={0}
                          max={100}
                          step="0.5"
                          {...form.register(`lines.${index}.discountPercent`)}
                        />
                      </div>
                      <div className="col-span-3 sm:col-span-1 flex justify-end">
                        <Button
                          type="button"
                          variant="ghost"
                          size="icon"
                          disabled={fields.length <= 1}
                          onClick={() => remove(index)}
                          aria-label="Supprimer la ligne"
                        >
                          <Trash2 className="h-4 w-4 text-destructive" />
                        </Button>
                      </div>
                      {selectedProd ? (
                        <div className="col-span-12 text-xs text-muted-foreground">
                          Prix unitaire catalogue :{" "}
                          <span className="font-medium text-foreground">
                            {formatCurrency(selectedProd.price)}
                          </span>{" "}
                          · Stock : {selectedProd.stockQuantity}
                        </div>
                      ) : null}
                    </div>
                  );
                })}
              </div>
            </div>

            <div className="flex items-center justify-between rounded-md border bg-muted/40 px-4 py-2.5">
              <span className="text-sm text-muted-foreground">
                Total estimé (EUR)
              </span>
              <span className="text-lg font-semibold">
                {formatCurrency(estimatedTotal)}
              </span>
            </div>

            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setCreateOpen(false)}
              >
                Annuler
              </Button>
              <Button type="submit" disabled={createMutation.isPending}>
                {createMutation.isPending ? "Création…" : "Créer la commande"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
