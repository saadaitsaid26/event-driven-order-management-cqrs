import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { ArrowUpDown, Eye, FolderPlus, Pencil, Plus, Search, Tag } from "lucide-react";
import { toast } from "sonner";
import {
  adjustStock,
  changeProductStatus,
  createCategory,
  createProduct,
  listCategories,
  listProducts,
  updateCategory,
  updateProduct,
} from "@/api/inventory";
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
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { invalidateAfterCommand } from "@/lib/api-client";
import {
  PRODUCT_STATUS_META,
  formatCurrency,
  formatDateTime,
} from "@/lib/format";
import type { Category, Product, ProductStatus } from "@/types/api";

const categorySchema = z.object({
  name: z.string().trim().min(2, "Le nom de catégorie est requis"),
  description: z.string().trim().min(3, "La description est requise"),
});

const productSchema = z.object({
  categoryId: z.string().min(1, "La catégorie est obligatoire"),
  name: z.string().trim().min(2, "Le nom du produit est requis"),
  price: z.coerce.number().positive("Le prix doit être strictement positif"),
  stockQuantity: z.coerce.number().int().min(0, "Le stock ne peut être négatif"),
  status: z.enum(["AVAILABLE", "OUT_OF_STOCK", "IN_PRODUCTION", "DISCONTINUED"]),
});

const stockSchema = z.object({
  delta: z.coerce
    .number()
    .int()
    .refine((v) => v !== 0, "Le delta doit être non nul"),
  reason: z.string().trim().min(2, "La raison de l'ajustement est requise"),
});

type CategoryFormValues = z.infer<typeof categorySchema>;
type ProductFormValues = z.infer<typeof productSchema>;
type StockFormValues = z.infer<typeof stockSchema>;

export function InventoryPage() {
  const queryClient = useQueryClient();
  const { hasAnyRole } = useAuth();
  const canManage = hasAnyRole("ADMIN", "INVENTORY_MANAGER");

  const [categoryFilter, setCategoryFilter] = useState<string>("all");
  const [statusFilter, setStatusFilter] = useState<string>("all");
  const [search, setSearch] = useState("");

  const [categoryDialogOpen, setCategoryDialogOpen] = useState(false);
  const [editingCategory, setEditingCategory] = useState<Category | null>(null);

  const [productDialogOpen, setProductDialogOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);
  const [selectedProduct, setSelectedProduct] = useState<Product | null>(null);
  const [stockProduct, setStockProduct] = useState<Product | null>(null);
  const [statusProduct, setStatusProduct] = useState<Product | null>(null);
  const [nextStatus, setNextStatus] = useState<ProductStatus>("AVAILABLE");

  const categoriesQuery = useQuery({
    queryKey: ["inventory", "categories"],
    queryFn: listCategories,
  });

  const productsQuery = useQuery({
    queryKey: ["inventory", "products", categoryFilter, statusFilter, search],
    queryFn: () =>
      listProducts({
        categoryId: categoryFilter === "all" ? undefined : categoryFilter,
        status:
          statusFilter === "all" ? undefined : (statusFilter as ProductStatus),
        search,
      }),
  });

  const categoryForm = useForm<CategoryFormValues>({
    resolver: zodResolver(categorySchema),
    defaultValues: { name: "", description: "" },
  });

  const productForm = useForm<ProductFormValues>({
    resolver: zodResolver(productSchema),
    defaultValues: {
      categoryId: "",
      name: "",
      price: 100,
      stockQuantity: 10,
      status: "AVAILABLE",
    },
  });

  const stockForm = useForm<StockFormValues>({
    resolver: zodResolver(stockSchema),
    defaultValues: { delta: 5, reason: "Réapprovisionnement" },
  });

  const saveCategoryMutation = useMutation({
    mutationFn: (values: CategoryFormValues) =>
      editingCategory
        ? updateCategory(editingCategory.categoryId, values)
        : createCategory(values),
    onSuccess: async () => {
      toast.success(editingCategory ? "Catégorie mise à jour" : "Catégorie créée");
      setCategoryDialogOpen(false);
      setEditingCategory(null);
      await invalidateAfterCommand(queryClient, [["inventory"]]);
    },
    onError: (err: Error) => toast.error(err.message),
  });

  const saveProductMutation = useMutation({
    mutationFn: (values: ProductFormValues) =>
      editingProduct
        ? updateProduct(editingProduct.productId, {
            categoryId: values.categoryId,
            name: values.name,
            price: values.price,
          })
        : createProduct({
            categoryId: values.categoryId,
            name: values.name,
            price: values.price,
            stockQuantity: values.stockQuantity,
            status: values.status,
          }),
    onSuccess: async () => {
      toast.success(editingProduct ? "Produit mis à jour" : "Produit créé");
      setProductDialogOpen(false);
      setEditingProduct(null);
      await invalidateAfterCommand(queryClient, [["inventory"]]);
    },
    onError: (err: Error) => toast.error(err.message),
  });

  const adjustStockMutation = useMutation({
    mutationFn: (values: StockFormValues) =>
      adjustStock(stockProduct!.productId, values),
    onSuccess: async () => {
      toast.success("Stock ajusté");
      setStockProduct(null);
      await invalidateAfterCommand(queryClient, [["inventory"]]);
    },
    onError: (err: Error) => toast.error(err.message),
  });

  const changeStatusMutation = useMutation({
    mutationFn: () =>
      changeProductStatus(statusProduct!.productId, { status: nextStatus }),
    onSuccess: async () => {
      toast.success("Statut du produit mis à jour");
      setStatusProduct(null);
      await invalidateAfterCommand(queryClient, [["inventory"]]);
    },
    onError: (err: Error) => toast.error(err.message),
  });

  const categories = categoriesQuery.data ?? [];
  const products = productsQuery.data ?? [];

  const openCreateCategory = () => {
    setEditingCategory(null);
    categoryForm.reset({ name: "", description: "" });
    setCategoryDialogOpen(true);
  };

  const openEditCategory = (cat: Category) => {
    setEditingCategory(cat);
    categoryForm.reset({ name: cat.name, description: cat.description });
    setCategoryDialogOpen(true);
  };

  const openCreateProduct = () => {
    setEditingProduct(null);
    productForm.reset({
      categoryId: categories[0]?.categoryId || "",
      name: "",
      price: 50,
      stockQuantity: 10,
      status: "AVAILABLE",
    });
    setProductDialogOpen(true);
  };

  const openEditProduct = (prod: Product) => {
    setEditingProduct(prod);
    productForm.reset({
      categoryId: prod.categoryId,
      name: prod.name,
      price: prod.price,
      stockQuantity: prod.stockQuantity,
      status: prod.status,
    });
    setProductDialogOpen(true);
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Catalogue & Stock"
        description="Gestion event-sourced des catégories, produits, niveaux de stock et statuts."
        actions={
          canManage ? (
            <div className="flex flex-wrap gap-2">
              <Button variant="outline" onClick={openCreateCategory}>
                <FolderPlus className="mr-1.5 h-4 w-4" />
                Nouvelle catégorie
              </Button>
              <Button onClick={openCreateProduct} disabled={categories.length === 0}>
                <Plus className="mr-1.5 h-4 w-4" />
                Nouveau produit
              </Button>
            </div>
          ) : null
        }
      />

      {categoriesQuery.error || productsQuery.error ? (
        <ErrorBanner
          message={
            ((categoriesQuery.error || productsQuery.error) as Error).message
          }
          onRetry={() => {
            void categoriesQuery.refetch();
            void productsQuery.refetch();
          }}
        />
      ) : null}

      <Tabs defaultValue="products" className="space-y-4">
        <TabsList>
          <TabsTrigger value="products">
            Produits ({products.length})
          </TabsTrigger>
          <TabsTrigger value="categories">
            Catégories ({categories.length})
          </TabsTrigger>
        </TabsList>

        <TabsContent value="products" className="space-y-4">
          <Card>
            <CardContent className="p-4">
              <div className="flex flex-col gap-3 md:flex-row md:items-center">
                <div className="relative flex-1">
                  <Search className="absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
                  <Input
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                    placeholder="Rechercher un produit ou une catégorie…"
                    className="pl-9"
                  />
                </div>
                <Select
                  value={categoryFilter}
                  onValueChange={(value) => value && setCategoryFilter(value)}
                >
                  <SelectTrigger className="w-full md:w-52">
                    <SelectValue placeholder="Toutes les catégories" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="all">Toutes les catégories</SelectItem>
                    {categories.map((cat) => (
                      <SelectItem key={cat.categoryId} value={cat.categoryId}>
                        {cat.name}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
                <Select
                  value={statusFilter}
                  onValueChange={(value) => value && setStatusFilter(value)}
                >
                  <SelectTrigger className="w-full md:w-48">
                    <SelectValue placeholder="Tous les états" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="all">Tous les états</SelectItem>
                    {(Object.keys(PRODUCT_STATUS_META) as ProductStatus[]).map(
                      (status) => (
                        <SelectItem key={status} value={status}>
                          {PRODUCT_STATUS_META[status].label}
                        </SelectItem>
                      )
                    )}
                  </SelectContent>
                </Select>
              </div>
            </CardContent>
          </Card>

          {productsQuery.isLoading ? (
            <TableSkeleton />
          ) : products.length === 0 ? (
            <EmptyState
              title="Aucun produit"
              description="Créez une catégorie puis ajoutez des produits au catalogue."
            />
          ) : (
            <Card>
              <CardContent className="p-0">
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Produit</TableHead>
                      <TableHead>Catégorie</TableHead>
                      <TableHead className="text-right">Prix unitaire</TableHead>
                      <TableHead className="text-right">Stock</TableHead>
                      <TableHead>État</TableHead>
                      <TableHead className="text-right">Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {products.map((product) => {
                      const statusMeta = PRODUCT_STATUS_META[product.status];
                      return (
                        <TableRow key={product.productId}>
                          <TableCell className="font-medium">
                            {product.name}
                          </TableCell>
                          <TableCell>{product.categoryName}</TableCell>
                          <TableCell className="text-right font-medium">
                            {formatCurrency(product.price)}
                          </TableCell>
                          <TableCell className="text-right font-mono">
                            {product.stockQuantity}
                          </TableCell>
                          <TableCell>
                            <Badge variant="outline" className={statusMeta.badgeClass}>
                              {statusMeta.label}
                            </Badge>
                          </TableCell>
                          <TableCell className="text-right">
                            <div className="flex justify-end gap-1">
                              <Button
                                variant="ghost"
                                size="icon"
                                aria-label="Détails produit"
                                onClick={() => setSelectedProduct(product)}
                              >
                                <Eye className="h-4 w-4" />
                              </Button>
                              {canManage && product.status !== "DISCONTINUED" ? (
                                <>
                                  <Button
                                    variant="ghost"
                                    size="icon"
                                    aria-label="Modifier produit"
                                    onClick={() => openEditProduct(product)}
                                  >
                                    <Pencil className="h-4 w-4" />
                                  </Button>
                                  <Button
                                    variant="ghost"
                                    size="icon"
                                    aria-label="Ajuster le stock"
                                    onClick={() => {
                                      setStockProduct(product);
                                      stockForm.reset({
                                        delta: 5,
                                        reason: "Réapprovisionnement",
                                      });
                                    }}
                                  >
                                    <ArrowUpDown className="h-4 w-4" />
                                  </Button>
                                  <Button
                                    variant="ghost"
                                    size="icon"
                                    aria-label="Changer l'état"
                                    onClick={() => {
                                      setStatusProduct(product);
                                      setNextStatus(product.status);
                                    }}
                                  >
                                    <Tag className="h-4 w-4" />
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </TableCell>
                        </TableRow>
                      );
                    })}
                  </TableBody>
                </Table>
              </CardContent>
            </Card>
          )}
        </TabsContent>

        <TabsContent value="categories">
          {categoriesQuery.isLoading ? (
            <TableSkeleton rows={4} />
          ) : categories.length === 0 ? (
            <EmptyState
              title="Aucune catégorie"
              description="Ajoutez une catégorie avant de créer des produits."
            />
          ) : (
            <Card>
              <CardContent className="p-0">
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Nom</TableHead>
                      <TableHead>Description</TableHead>
                      <TableHead>Mise à jour</TableHead>
                      <TableHead className="text-right">Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {categories.map((category) => (
                      <TableRow key={category.categoryId}>
                        <TableCell className="font-medium">
                          {category.name}
                        </TableCell>
                        <TableCell>{category.description}</TableCell>
                        <TableCell className="text-xs text-muted-foreground">
                          {formatDateTime(category.updatedAt)}
                        </TableCell>
                        <TableCell className="text-right">
                          {canManage ? (
                            <Button
                              variant="ghost"
                              size="icon"
                              aria-label="Modifier catégorie"
                              onClick={() => openEditCategory(category)}
                            >
                              <Pencil className="h-4 w-4" />
                            </Button>
                          ) : null}
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </CardContent>
            </Card>
          )}
        </TabsContent>
      </Tabs>

      {/* Category Dialog */}
      <Dialog open={categoryDialogOpen} onOpenChange={setCategoryDialogOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              {editingCategory ? "Modifier la catégorie" : "Nouvelle catégorie"}
            </DialogTitle>
          </DialogHeader>
          <form
            onSubmit={categoryForm.handleSubmit((values) =>
              saveCategoryMutation.mutate(values)
            )}
            className="space-y-4"
          >
            <div className="space-y-1.5">
              <Label htmlFor="cat-name">Nom</Label>
              <Input id="cat-name" {...categoryForm.register("name")} />
              {categoryForm.formState.errors.name ? (
                <p className="text-xs text-destructive">
                  {categoryForm.formState.errors.name.message}
                </p>
              ) : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="cat-desc">Description</Label>
              <Input id="cat-desc" {...categoryForm.register("description")} />
              {categoryForm.formState.errors.description ? (
                <p className="text-xs text-destructive">
                  {categoryForm.formState.errors.description.message}
                </p>
              ) : null}
            </div>
            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setCategoryDialogOpen(false)}
              >
                Annuler
              </Button>
              <Button type="submit" disabled={saveCategoryMutation.isPending}>
                Enregistrer
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Product Create/Edit Dialog */}
      <Dialog open={productDialogOpen} onOpenChange={setProductDialogOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              {editingProduct ? "Modifier le produit" : "Nouveau produit"}
            </DialogTitle>
          </DialogHeader>
          <form
            onSubmit={productForm.handleSubmit((values) =>
              saveProductMutation.mutate(values)
            )}
            className="space-y-4"
          >
            <div className="space-y-1.5">
              <Label>Catégorie</Label>
              <Select
                value={productForm.watch("categoryId")}
                onValueChange={(value) => {
                  if (value) productForm.setValue("categoryId", value);
                }}
              >
                <SelectTrigger>
                  <SelectValue placeholder="Sélectionner une catégorie" />
                </SelectTrigger>
                <SelectContent>
                  {categories.map((c) => (
                    <SelectItem key={c.categoryId} value={c.categoryId}>
                      {c.name}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
              {productForm.formState.errors.categoryId ? (
                <p className="text-xs text-destructive">
                  {productForm.formState.errors.categoryId.message}
                </p>
              ) : null}
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="prod-name">Nom du produit</Label>
              <Input id="prod-name" {...productForm.register("name")} />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label htmlFor="prod-price">Prix (EUR)</Label>
                <Input
                  id="prod-price"
                  type="number"
                  step="0.01"
                  {...productForm.register("price")}
                />
              </div>
              {!editingProduct ? (
                <div className="space-y-1.5">
                  <Label htmlFor="prod-stock">Stock initial</Label>
                  <Input
                    id="prod-stock"
                    type="number"
                    {...productForm.register("stockQuantity")}
                  />
                </div>
              ) : null}
            </div>
            {!editingProduct ? (
              <div className="space-y-1.5">
                <Label>État initial</Label>
                <Select
                  value={productForm.watch("status")}
                  onValueChange={(value) =>
                    productForm.setValue("status", value as ProductStatus)
                  }
                >
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {(Object.keys(PRODUCT_STATUS_META) as ProductStatus[]).map(
                      (status) => (
                        <SelectItem key={status} value={status}>
                          {PRODUCT_STATUS_META[status].label}
                        </SelectItem>
                      )
                    )}
                  </SelectContent>
                </Select>
              </div>
            ) : null}
            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setProductDialogOpen(false)}
              >
                Annuler
              </Button>
              <Button type="submit" disabled={saveProductMutation.isPending}>
                Enregistrer
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Adjust Stock Dialog */}
      <Dialog
        open={Boolean(stockProduct)}
        onOpenChange={(open) => !open && setStockProduct(null)}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Ajuster le stock — {stockProduct?.name}</DialogTitle>
            <DialogDescription>
              Stock actuel : {stockProduct?.stockQuantity} unités. Utilisez un
              delta positif ou négatif.
            </DialogDescription>
          </DialogHeader>
          <form
            onSubmit={stockForm.handleSubmit((values) =>
              adjustStockMutation.mutate(values)
            )}
            className="space-y-4"
          >
            <div className="space-y-1.5">
              <Label htmlFor="stock-delta">Variation (delta)</Label>
              <Input
                id="stock-delta"
                type="number"
                {...stockForm.register("delta")}
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="stock-reason">Motif</Label>
              <Input id="stock-reason" {...stockForm.register("reason")} />
            </div>
            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setStockProduct(null)}
              >
                Annuler
              </Button>
              <Button type="submit" disabled={adjustStockMutation.isPending}>
                Appliquer
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Change Status Dialog */}
      <Dialog
        open={Boolean(statusProduct)}
        onOpenChange={(open) => !open && setStatusProduct(null)}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Changer l&apos;état — {statusProduct?.name}</DialogTitle>
          </DialogHeader>
          <div className="space-y-3">
            <Label>Nouvel état</Label>
            <Select
              value={nextStatus}
              onValueChange={(value) => setNextStatus(value as ProductStatus)}
            >
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {(Object.keys(PRODUCT_STATUS_META) as ProductStatus[]).map(
                  (status) => (
                    <SelectItem key={status} value={status}>
                      {PRODUCT_STATUS_META[status].label}
                    </SelectItem>
                  )
                )}
              </SelectContent>
            </Select>
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setStatusProduct(null)}>
              Annuler
            </Button>
            <Button
              onClick={() => changeStatusMutation.mutate()}
              disabled={changeStatusMutation.isPending}
            >
              Confirmer
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Product Detail Dialog */}
      <Dialog
        open={Boolean(selectedProduct)}
        onOpenChange={(open) => !open && setSelectedProduct(null)}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{selectedProduct?.name}</DialogTitle>
            <DialogDescription className="font-mono text-xs">
              {selectedProduct?.productId}
            </DialogDescription>
          </DialogHeader>
          {selectedProduct ? (
            <dl className="grid grid-cols-2 gap-3 text-sm">
              <div>
                <dt className="text-muted-foreground">Catégorie</dt>
                <dd className="font-medium">{selectedProduct.categoryName}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">État</dt>
                <dd>
                  <Badge
                    variant="outline"
                    className={PRODUCT_STATUS_META[selectedProduct.status].badgeClass}
                  >
                    {PRODUCT_STATUS_META[selectedProduct.status].label}
                  </Badge>
                </dd>
              </div>
              <div>
                <dt className="text-muted-foreground">Prix unitaire</dt>
                <dd className="font-semibold">
                  {formatCurrency(selectedProduct.price)}
                </dd>
              </div>
              <div>
                <dt className="text-muted-foreground">Stock disponible</dt>
                <dd className="font-mono font-semibold">
                  {selectedProduct.stockQuantity}
                </dd>
              </div>
              <div>
                <dt className="text-muted-foreground">Créé le</dt>
                <dd>{formatDateTime(selectedProduct.createdAt)}</dd>
              </div>
              <div>
                <dt className="text-muted-foreground">Mis à jour</dt>
                <dd>{formatDateTime(selectedProduct.updatedAt)}</dd>
              </div>
            </dl>
          ) : null}
        </DialogContent>
      </Dialog>
    </div>
  );
}
