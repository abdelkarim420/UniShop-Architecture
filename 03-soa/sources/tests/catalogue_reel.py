"""Vérifie le catalogue réel sans créer de commande ni modifier le stock."""
import json
import os
from pathlib import Path
import socket
import subprocess
import tempfile
import time
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]


def appel(url, contenu=None):
    data = None if contenu is None else json.dumps(contenu).encode()
    request = Request(url, data=data, headers={"Content-Type": "application/json"})
    try:
        with urlopen(request, timeout=20) as response:
            return response.status, json.load(response)
    except HTTPError as error:
        return error.code, json.load(error)


def main():
    api = os.environ.get("UNISHOP_API_BASE", "http://localhost:8080/UniShop-rest/api").rstrip("/")
    code, produits = appel(api + "/produits")
    if code != 200 or not produits:
        raise SystemExit(f"Catalogue UniShop indisponible ou vide (HTTP {code}). Vérifiez l’API REST et sa base.")
    produit = produits[0]
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]
    env = dict(os.environ, UNISHOP_PORT=str(port), UNISHOP_API_BASE=api)
    jar = ROOT / "target/unishop-orchestration-1.0.0.jar"
    base = f"http://127.0.0.1:{port}"
    with tempfile.TemporaryFile(mode="w+", encoding="utf-8") as log:
        processus = subprocess.Popen(["java", "-jar", str(jar)],
                                     env=env, stdout=log, stderr=subprocess.STDOUT)
        try:
            for _ in range(120):
                if processus.poll() is not None:
                    raise RuntimeError("Arrêt du moteur")
                try:
                    if appel(base + "/health")[0] == 200:
                        break
                except (URLError, TimeoutError):
                    time.sleep(0.5)
            else:
                raise RuntimeError("Délai de démarrage dépassé")
            demande = {"nom": "Test lecture", "email": "test@example.org", "produitId": produit["id"],
                       "quantite": max(1, produit["stock"] + 1)}
            code, resultat = appel(base + "/processus/commandes", demande)
            assert code == 409 and resultat["statut"] == "STOCK_INSUFFISANT", (code, resultat)
            absent = max(p["id"] for p in produits) + 1
            code, resultat = appel(base + "/processus/commandes", dict(demande, produitId=absent))
            assert code == 404 and resultat["statut"] == "PRODUIT_INTROUVABLE", (code, resultat)
            print("OK : catalogue réel consulté, stock insuffisant et produit absent, aucune commande créée.")
        except Exception:
            log.seek(0)
            print(log.read()[-8000:])
            raise
        finally:
            processus.terminate()
            try:
                processus.wait(timeout=10)
            except subprocess.TimeoutExpired:
                processus.kill()


if __name__ == "__main__":
    main()
