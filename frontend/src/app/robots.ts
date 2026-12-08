import type { MetadataRoute } from "next";
import { estDemo, urlSite } from "@/lib/site";

export default function robots(): MetadataRoute.Robots {
  if (estDemo) {
    // Démo de refonte : rien ne doit être indexé.
    return { rules: { userAgent: "*", disallow: "/" } };
  }
  return {
    rules: { userAgent: "*", allow: "/", disallow: ["/api/", "/recherche", "/admin"] },
    sitemap: `${urlSite}/sitemap.xml`,
  };
}
