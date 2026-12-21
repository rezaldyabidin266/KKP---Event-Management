import { cloneElement, isValidElement, useId, type ReactElement, type ReactNode } from 'react';

export const money = (value: number) =>
  new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0,
  }).format(value);
export const day = (value: string) =>
  new Date(`${value.slice(0, 10)}T12:00:00`).toLocaleDateString('id-ID', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });
export const stamp = (value: string) =>
  new Date(value).toLocaleString('id-ID', { dateStyle: 'medium', timeStyle: 'short' });
export const iso = (value: FormDataEntryValue | null) => new Date(String(value)).toISOString();
const labels: Record<string, string> = {
  DRAFT: 'Draf',
  PUBLISHED: 'Pendaftaran dibuka',
  COMPLETED: 'Selesai',
  CANCELLED: 'Dibatalkan',
  PAID: 'Lunas',
  UNPAID: 'Belum lunas',
  AWAITING_PAYMENT: 'Menunggu pembayaran',
  CONFIRMED: 'Terkonfirmasi',
  SUBMITTED: 'Menunggu persetujuan',
  APPROVED: 'Disetujui',
  REJECTED: 'Perlu revisi',
  EXPIRED: 'Kedaluwarsa',
};
export function Badge({ value }: { value: string }) {
  return <span className={`badge badge-${value.toLowerCase()}`}>{labels[value] ?? value}</span>;
}
export function Field({
  label,
  children,
  hint,
}: {
  label: string;
  children: ReactNode;
  hint?: string;
}) {
  const generatedId = useId();
  const control = children as ReactElement<{ id?: string; 'aria-describedby'?: string }>;
  const id = isValidElement(control) ? control.props.id || generatedId : generatedId;
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {isValidElement(control)
        ? cloneElement(control, {
            id,
            'aria-describedby': hint ? `${id}-hint` : control.props['aria-describedby'],
          })
        : children}
      {hint && <small id={`${id}-hint`}>{hint}</small>}
    </div>
  );
}
export function Empty({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="empty">
      <span className="empty-mark">↗</span>
      <h3>{title}</h3>
      {children && <p>{children}</p>}
    </div>
  );
}
export function Panel({
  title,
  children,
  action,
}: {
  title: string;
  children: ReactNode;
  action?: ReactNode;
}) {
  return (
    <section className="panel">
      <div className="panel-heading">
        <h2>{title}</h2>
        {action}
      </div>
      {children}
    </section>
  );
}
export type RunAction = (task: () => Promise<void>, success?: string) => Promise<void>;
