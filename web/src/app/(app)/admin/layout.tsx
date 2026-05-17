import { AdminShell } from "@/components/admin/admin-shell";
import { AdminRoleGuard } from "@/components/admin/admin-role-guard";

export default function AdminLayout({ children }: { children: React.ReactNode }) {
  return (
    <AdminRoleGuard>
      <AdminShell>{children}</AdminShell>
    </AdminRoleGuard>
  );
}
