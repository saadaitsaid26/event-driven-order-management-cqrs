import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Eye, Pencil, Plus, Search, UserX } from "lucide-react";
import { toast } from "sonner";
import {
  createCustomer,
  deactivateCustomer,
  listCustomers,
  updateCustomer,
} from "@/api/customers";
import { useAuth } from "@/auth/AuthContext";
import {
  EmptyState,
  ErrorBanner,
  PageHeader,
  TableSkeleton,
} from "@/components/layout/StateViews";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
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
import { formatDateTime } from "@/lib/format";
import type { Customer, CustomerPayload } from "@/types/api";

const customerSchema = z.object({
  name: z.string().trim().min(2, "Le nom doit contenir au moins 2 caractères"),
  address: z.string().trim().min(4, "L'adresse est obligatoire"),
  email: z.string().trim().email("Adresse email invalide"),
  phone: z.string().trim().min(6, "Le numéro de téléphone est obligatoire"),
});

type CustomerFormValues = z.infer<typeof customerSchema>;

export function CustomersPage() {
  const queryClient = useQueryClient();
  const { hasAnyRole } = useAuth();
  const canManage = hasAnyRole("ADMIN", "ORDER_MANAGER");

  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<"all" | "active" | "inactive">("all");
  const [formOpen, setFormOpen] = useState(false);
  const [editingCustomer, setEditingCustomer] = useState<Customer | null>(null);
  const [selectedCustomer, setSelectedCustomer] = useState<Customer | null>(null);

  const activeParam =
    statusFilter === "all" ? undefined : statusFilter === "active";

  const customersQuery = useQuery({
    queryKey: ["customers", statusFilter, search],
    queryFn: () => listCustomers({ active: activeParam, search }),
  });

  const form = useForm<CustomerFormValues>({
    resolver: zodResolver(customerSchema),
    defaultValues: { name: "", address: "", email: "", phone: "" },
  });

  const saveMutation = useMutation({
    mutationFn: (values: CustomerPayload) =>
      editingCustomer
        ? updateCustomer(editingCustomer.customerId, values)
        : createCustomer(values),
    onSuccess: async () => {
      toast.success(
        editingCustomer ? "Client mis à jour" : "Client créé avec succès"
      );
      setFormOpen(false);
      setEditingCustomer(null);
      await invalidateAfterCommand(queryClient, [["customers"]]);
    },
    onError: (error: Error) => {
      toast.error(error.message);
    },
  });

  const deactivateMutation = useMutation({
    mutationFn: (customerId: string) => deactivateCustomer(customerId),
    onSuccess: async () => {
      toast.success("Client désactivé");
      await invalidateAfterCommand(queryClient, [["customers"]]);
    },
    onError: (error: Error) => {
      toast.error(error.message);
    },
  });

  const openCreate = () => {
    setEditingCustomer(null);
    form.reset({ name: "", address: "", email: "", phone: "" });
    setFormOpen(true);
  };

  const openEdit = (customer: Customer) => {
    setEditingCustomer(customer);
    form.reset({
      name: customer.name,
      address: customer.address,
      email: customer.email,
      phone: customer.phone,
    });
    setFormOpen(true);
  };

  const customers = customersQuery.data ?? [];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Gestion des clients"
        description="Agrégat CustomerAggregate (CQRS / Event Sourcing) et projection MySQL."
        actions={
          canManage ? (
            <Button onClick={openCreate}>
              <Plus className="mr-1.5 h-4 w-4" />
              Nouveau client
            </Button>
          ) : null
        }
      />

      <Card>
        <CardContent className="p-4">
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
            <div className="relative flex-1">
              <Search className="absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
              <Input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Rechercher par nom ou email…"
                className="pl-9"
              />
            </div>
            <Select
              value={statusFilter}
              onValueChange={(value) =>
                setStatusFilter(value as "all" | "active" | "inactive")
              }
            >
              <SelectTrigger className="w-full sm:w-48">
                <SelectValue placeholder="Statut" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="all">Tous les statuts</SelectItem>
                <SelectItem value="active">Actifs uniquement</SelectItem>
                <SelectItem value="inactive">Désactivés</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardContent>
      </Card>

      {customersQuery.error ? (
        <ErrorBanner
          message={(customersQuery.error as Error).message}
          onRetry={() => void customersQuery.refetch()}
        />
      ) : null}

      {customersQuery.isLoading ? (
        <TableSkeleton />
      ) : customers.length === 0 ? (
        <EmptyState
          title="Aucun client trouvé"
          description="Aucun client ne correspond aux critères sélectionnés."
          action={
            canManage ? (
              <Button variant="outline" onClick={openCreate}>
                Créer un client
              </Button>
            ) : undefined
          }
        />
      ) : (
        <Card>
          <CardContent className="p-0">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Nom</TableHead>
                  <TableHead>Email</TableHead>
                  <TableHead>Téléphone</TableHead>
                  <TableHead>Adresse</TableHead>
                  <TableHead>Statut</TableHead>
                  <TableHead className="text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {customers.map((customer) => (
                  <TableRow key={customer.customerId}>
                    <TableCell className="font-medium">{customer.name}</TableCell>
                    <TableCell>{customer.email}</TableCell>
                    <TableCell>{customer.phone}</TableCell>
                    <TableCell className="max-w-xs truncate">
                      {customer.address}
                    </TableCell>
                    <TableCell>
                      <Badge
                        variant="outline"
                        className={
                          customer.active
                            ? "border-emerald-200 bg-emerald-50 text-emerald-700"
                            : "border-slate-200 bg-slate-100 text-slate-600"
                        }
                      >
                        {customer.active ? "Actif" : "Désactivé"}
                      </Badge>
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="flex justify-end gap-1">
                        <Button
                          variant="ghost"
                          size="icon"
                          aria-label="Voir le détail"
                          onClick={() => setSelectedCustomer(customer)}
                        >
                          <Eye className="h-4 w-4" />
                        </Button>
                        {canManage && customer.active ? (
                          <>
                            <Button
                              variant="ghost"
                              size="icon"
                              aria-label="Modifier"
                              onClick={() => openEdit(customer)}
                            >
                              <Pencil className="h-4 w-4" />
                            </Button>
                            <Button
                              variant="ghost"
                              size="icon"
                              aria-label="Désactiver"
                              onClick={() =>
                                deactivateMutation.mutate(customer.customerId)
                              }
                            >
                              <UserX className="h-4 w-4 text-destructive" />
                            </Button>
                          </>
                        ) : null}
                      </div>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </CardContent>
        </Card>
      )}

      <Dialog open={formOpen} onOpenChange={setFormOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              {editingCustomer ? "Modifier le client" : "Nouveau client"}
            </DialogTitle>
            <DialogDescription>
              Une commande Axon sera émise pour enregistrer l&apos;événement métier.
            </DialogDescription>
          </DialogHeader>
          <form
            noValidate
            onSubmit={form.handleSubmit((values) => saveMutation.mutate(values))}
            className="space-y-4"
          >
            <div className="space-y-1.5">
              <Label htmlFor="customer-name">Nom complet</Label>
              <Input id="customer-name" {...form.register("name")} />
              {form.formState.errors.name ? (
                <p className="text-xs text-destructive">
                  {form.formState.errors.name.message}
                </p>
              ) : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="customer-email">Email</Label>
              <Input id="customer-email" type="email" {...form.register("email")} />
              {form.formState.errors.email ? (
                <p className="text-xs text-destructive">
                  {form.formState.errors.email.message}
                </p>
              ) : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="customer-phone">Téléphone</Label>
              <Input id="customer-phone" {...form.register("phone")} />
              {form.formState.errors.phone ? (
                <p className="text-xs text-destructive">
                  {form.formState.errors.phone.message}
                </p>
              ) : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="customer-address">Adresse</Label>
              <Input id="customer-address" {...form.register("address")} />
              {form.formState.errors.address ? (
                <p className="text-xs text-destructive">
                  {form.formState.errors.address.message}
                </p>
              ) : null}
            </div>
            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setFormOpen(false)}
              >
                Annuler
              </Button>
              <Button type="submit" disabled={saveMutation.isPending}>
                {saveMutation.isPending ? "Enregistrement…" : "Enregistrer"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(selectedCustomer)}
        onOpenChange={(open) => !open && setSelectedCustomer(null)}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{selectedCustomer?.name}</DialogTitle>
            <DialogDescription className="font-mono text-xs">
              {selectedCustomer?.customerId}
            </DialogDescription>
          </DialogHeader>
          {selectedCustomer ? (
            <dl className="grid grid-cols-1 gap-3 text-sm sm:grid-cols-2">
              <div>
                <dt className="text-muted-foreground">Email</dt>
                <dd className="font-medium">{selectedCustomer.email}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">Téléphone</dt>
                <dd className="font-medium">{selectedCustomer.phone}</dd>
              </div>
              <div className="sm:col-span-2">
                <dt className="text-muted-foreground">Adresse</dt>
                <dd className="font-medium">{selectedCustomer.address}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">Créé le</dt>
                <dd>{formatDateTime(selectedCustomer.createdAt)}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">Mis à jour le</dt>
                <dd>{formatDateTime(selectedCustomer.updatedAt)}</dd>
              </div>
            </dl>
          ) : null}
        </DialogContent>
      </Dialog>
    </div>
  );
}
