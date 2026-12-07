import { NextResponse, type NextRequest } from "next/server";

/**
 * Primera barrera del panel: sin cookie de sesión, redirige al login.
 * La autorización real (token válido, usuario activo, permisos) la aplica el backend en cada petición.
 */
export function proxy(request: NextRequest) {
  const { pathname } = request.nextUrl;
  if (pathname === "/admin/login") return NextResponse.next();
  if (!request.cookies.get("ss_session")?.value) {
    const url = request.nextUrl.clone();
    url.pathname = "/admin/login";
    url.search = `?next=${encodeURIComponent(pathname)}`;
    return NextResponse.redirect(url);
  }
  return NextResponse.next();
}

export const config = {
  matcher: ["/admin", "/admin/:path*"],
};
