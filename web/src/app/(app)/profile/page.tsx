import { redirect } from "next/navigation";
import { cookies } from "next/headers";
import { getDefaultHomePathFromToken, getRolesFromAccessToken } from "@/lib/auth-routing";

/** Profile overview merged into Home — keep route for bookmarks / old links */
export default async function ProfilePage() {
  const token = (await cookies()).get("accessToken")?.value;
  if (token && getRolesFromAccessToken(token).includes("PARTNER")) {
    redirect("/partner/dashboard");
  }
  redirect("/dashboard");
}
