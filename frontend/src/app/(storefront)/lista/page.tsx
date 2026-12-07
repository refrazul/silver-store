import type { Metadata } from "next";
import { OrderRequest } from "@/components/products/OrderRequest";

export const metadata: Metadata = { title: "Mi lista", robots: { index: false } };

export default function ListPage() {
  return (
    <div className="container section">
      <h1>Mi lista</h1>
      <OrderRequest />
    </div>
  );
}
