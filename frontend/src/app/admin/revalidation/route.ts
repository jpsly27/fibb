import { revalidatePath } from "next/cache";
import { cookies } from "next/headers";
import { compteConnecte } from "@/lib/admin/serveur";

// Appelée par le back-office après une publication, un report ou une reprogrammation : tout le site public est
// marqué à recalculer (classements, statistiques, calendrier). Réservée à une session du back-office, avec le
// même double envoi du jeton CSRF que l'API.
export async function POST(requete: Request) {
  const jeton = (await cookies()).get("XSRF-TOKEN")?.value;
  if (!jeton || requete.headers.get("x-xsrf-token") !== jeton) {
    return Response.json({ code: "JETON_CSRF_INVALIDE", message: "Jeton de sécurité manquant." }, { status: 403 });
  }
  if (!(await compteConnecte())) {
    return Response.json({ code: "NON_CONNECTE", message: "Session expirée." }, { status: 401 });
  }
  revalidatePath("/", "layout");
  return new Response(null, { status: 204, headers: { "Cache-Control": "no-store" } });
}
