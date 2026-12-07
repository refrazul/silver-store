"use client";

import { useEffect, useRef } from "react";
import { STATUS_LABELS } from "@/lib/format";
import type { Page } from "@/types";

export function ErrorBox({ error }: { error?: string | null }) {
  return error ? <div className="alert alert-error" role="alert">{error}</div> : null;
}

export function Loading({ show }: { show: boolean }) {
  return show ? <p className="muted small">Cargando…</p> : null;
}

export function Pagination<T>({ page, onPage }: { page: Page<T> | null; onPage: (p: number) => void }) {
  if (!page || page.totalPages <= 1) return null;
  return (
    <div className="pagination">
      <button className="btn btn-outline btn-sm" disabled={page.page === 0} onClick={() => onPage(page.page - 1)}>←</button>
      <span className="small muted">Página {page.page + 1} de {page.totalPages}</span>
      <button className="btn btn-outline btn-sm" disabled={page.page + 1 >= page.totalPages}
        onClick={() => onPage(page.page + 1)}>→</button>
    </div>
  );
}

export function StatusBadge({ status }: { status: string }) {
  const tone = { PENDING: "badge-warn", CONFIRMED: "badge-info", PREPARING: "badge-info", READY: "badge-ok",
    COMPLETED: "badge-ok", CANCELLED: "badge-danger", EXPIRED: "" }[status] ?? "";
  return <span className={`badge ${tone}`}>{STATUS_LABELS[status] ?? status}</span>;
}

export function StockBadge({ available, threshold = 1 }: { available: number; threshold?: number }) {
  if (available <= 0) return <span className="badge badge-danger">Sin existencia</span>;
  if (available <= threshold) return <span className="badge badge-warn">{available} disp.</span>;
  return <span className="badge badge-ok">{available} disp.</span>;
}

/** Diálogo modal nativo. */
export function Modal({ open, onClose, title, children }: {
  open: boolean; onClose: () => void; title: string; children: React.ReactNode;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const d = ref.current;
    if (!d) return;
    if (open && !d.open) d.showModal();
    if (!open && d.open) d.close();
  }, [open]);
  return (
    <dialog ref={ref} onClose={onClose}>
      <div className="row between" style={{ marginBottom: "1rem" }}>
        <h3 style={{ margin: 0 }}>{title}</h3>
        <button className="btn btn-ghost btn-sm" onClick={onClose} aria-label="Cerrar">✕</button>
      </div>
      {open && children}
    </dialog>
  );
}

export function Forbidden() {
  return <div className="alert alert-info">No tienes permiso para ver esta sección.</div>;
}
