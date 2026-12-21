export interface User {
  id: number;
  fullName: string;
  email: string;
  roleCode: string;
}
export interface Staff {
  id: number;
  full_name: string;
}
export interface Workspace {
  user: User;
  staff: Staff[];
  permissions: {
    page_key: string;
    can_view: boolean;
    can_create: boolean;
    can_edit: boolean;
    can_approve: boolean;
  }[];
}
export interface Category {
  id: number;
  name: string;
  gender: string;
  minAge: number;
  maxAge: number;
  fee: number;
  quota: number;
}
export interface Competition {
  id: number;
  name: string;
  eventCode: string;
  eventDate: string;
  status: string;
  registrationOpenAt: string;
  registrationCloseAt: string;
  categories: Category[];
}
export interface Entry {
  athleteId: number;
  categoryId: number;
  fullName: string;
  categoryName: string;
  gender: string;
  birthDate: string;
  fee: number;
}
export interface Registration {
  id: number;
  eventId: number;
  registrationCode: string;
  status: string;
  eventName: string;
  eventDate: string;
  picName: string;
  invoiceStatus: string;
  totalAmount: number;
  subtotalAmount: number;
  discountAmount: number;
  checkedIn: boolean;
  entries: Entry[];
}
export interface Agenda {
  id: number;
  title: string;
  phase: string;
  startsAt: string;
  endsAt: string;
  area: string;
  sequenceNo: number;
}
export interface Rundown {
  id: number;
  status: string;
  revisionNumber: number;
  items: Agenda[];
  reviews: { id: number; decision: string; notes: string }[];
}
export interface Discount {
  id: number;
  code: string;
  name: string;
  discount_type: string;
  value: number;
  starts_at: string;
  ends_at: string;
  is_active: boolean;
}
