import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";
import {
  getDefaultHomePathFromToken,
  getPartnerTravelerRedirect,
  getRolesFromAccessToken,
} from "@/lib/auth-routing";

const authPaths = ["/login", "/register", "/forgot-password"];

const protectedPrefixes = [
  "/dashboard",
  "/profile",
  "/subscription",
  "/admin",
  "/partner",
  "/feed",
  "/explore",
  "/places",
  "/trips",
  "/bookings",
];

export function middleware(request: NextRequest) {
  const { pathname } = request.nextUrl;
  const token = request.cookies.get("accessToken")?.value;

  const isProtected = protectedPrefixes.some((p) => pathname.startsWith(p));

  if (isProtected && !token) {
    const url = request.nextUrl.clone();
    url.pathname = "/login";
    url.searchParams.set("redirect", pathname);
    return NextResponse.redirect(url);
  }

  if (token) {
    const roles = getRolesFromAccessToken(token);
    const isPartner = roles.includes("PARTNER");

    if (isPartner) {
      const partnerRedirect = getPartnerTravelerRedirect(pathname, roles);
      if (partnerRedirect) {
        return NextResponse.redirect(new URL(partnerRedirect, request.url));
      }
    }

    if (pathname === "/") {
      return NextResponse.redirect(new URL(getDefaultHomePathFromToken(token), request.url));
    }

    if (authPaths.includes(pathname)) {
      const redirect = request.nextUrl.searchParams.get("redirect");
      const dest =
        redirect && protectedPrefixes.some((p) => redirect.startsWith(p))
          ? redirect
          : getDefaultHomePathFromToken(token);
      return NextResponse.redirect(new URL(dest, request.url));
    }
  }

  return NextResponse.next();
}

export const config = {
  matcher: ["/((?!api|_next/static|_next/image|favicon.ico).*)"],
};
