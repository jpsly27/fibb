import { NextResponse, type NextRequest } from "next/server";

// Back-office : sans cookie de session, inutile de rendre la page, on va directement à la connexion. Le contrôle
// réel est fait par l'API à chaque appel (le cookie peut exister mais la session avoir expiré) : les pages lisent
// alors l'adresse demandée dans l'en-tête x-fibb-chemin pour y revenir après la connexion.
export function proxy(requete: NextRequest) {
  const { pathname, search } = requete.nextUrl;
  if (pathname === "/admin/connexion") {
    return NextResponse.next();
  }
  const chemin = pathname + search;
  if (!requete.cookies.has("FIBB_SESSION")) {
    const url = new URL("/admin/connexion", requete.url);
    if (pathname !== "/admin") url.searchParams.set("suite", chemin);
    return NextResponse.redirect(url);
  }
  const enTetes = new Headers(requete.headers);
  enTetes.set("x-fibb-chemin", chemin);
  return NextResponse.next({ request: { headers: enTetes } });
}

export const config = {
  matcher: ["/admin", "/admin/:path*"],
};
