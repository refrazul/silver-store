"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { ProductForm } from "@/components/admin/ProductForm";
import { ErrorBox, Forbidden, Loading } from "@/components/admin/ui";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { categoryApi, productApi } from "@/services/admin";

export default function NewProductPage() {
  const router = useRouter();
  const { can } = useSession();
  const { data: categories, error, loading } = useAsync(() => categoryApi.list(), []);
  if (!can("PRODUCT_WRITE")) return <Forbidden />;

  return (
    <>
      <div className="page-head">
        <h1>Nuevo producto</h1>
        <Link href="/admin/productos">← Productos</Link>
      </div>
      <ErrorBox error={error} />
      <Loading show={loading} />
      {categories && (
        <ProductForm categories={categories} canSetStock={can("INVENTORY_WRITE")} submitLabel="Crear producto"
          onSubmit={async (input) => {
            const p = await productApi.create(input);
            router.push(`/admin/productos/${p.id}`);
          }} />
      )}
    </>
  );
}
