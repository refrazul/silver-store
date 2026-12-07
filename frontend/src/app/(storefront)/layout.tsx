import { StoreFooter } from "@/components/layout/StoreFooter";
import { StoreHeader } from "@/components/layout/StoreHeader";
import { catalog } from "@/lib/server-api";

export const dynamic = "force-dynamic";

export default async function StorefrontLayout({ children }: { children: React.ReactNode }) {
  const [store, categories] = await Promise.all([catalog.store(), catalog.categories()]);
  return (
    <>
      <StoreHeader storeName={store?.name ?? "Silver Store"} categories={categories} />
      <main>{children}</main>
      <StoreFooter store={store} />
    </>
  );
}
