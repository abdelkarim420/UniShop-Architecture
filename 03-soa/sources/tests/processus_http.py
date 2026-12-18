"""Test d'intégration du moteur BPMN avec une API UniShop simulée."""
import json
import os
from pathlib import Path
import socket
import subprocess
import tempfile
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
stock = 5
commandes = []
refus_simule = False


class UniShopSimule(BaseHTTPRequestHandler):
    def repondre(self, code, contenu):
        data = json.dumps(contenu).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        if self.path == "/api/produits/2":
            self.repondre(503, {})
        elif self.path == "/api/produits/1":
            self.repondre(200, {"id": 1, "stock": stock})
        else:
            self.repondre(404, {})

    def do_POST(self):
        global stock
        demande = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        if self.path != "/api/commandes" or demande["produitId"] != 1:
            self.repondre(404, {})
        elif refus_simule or demande["quantite"] > stock:
            self.repondre(409, {})
        else:
            stock -= demande["quantite"]
            commandes.append(demande)
            self.repondre(201, {"commandeId": len(commandes)})

    def log_message(self, *args):
        pass


def appel(url, contenu=None):
    data = None if contenu is None else json.dumps(contenu).encode()
    request = Request(url, data=data, headers={"Content-Type": "application/json"})
    try:
        with urlopen(request, timeout=20) as response:
            return response.status, json.load(response)
    except HTTPError as error:
        return error.code, json.load(error)


def main():
    global refus_simule
    api = ThreadingHTTPServer(("127.0.0.1", 0), UniShopSimule)
    thread = threading.Thread(target=api.serve_forever, daemon=True)
    thread.start()
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]
    env = dict(os.environ, UNISHOP_PORT=str(port),
               UNISHOP_API_BASE=f"http://127.0.0.1:{api.server_port}/api")
    base = f"http://127.0.0.1:{port}"
    classpath = os.pathsep.join([str(ROOT / "target/classes"), str(ROOT / "target/dependency/*")])
    with tempfile.TemporaryFile(mode="w+", encoding="utf-8") as log:
        processus = subprocess.Popen(["java", "-cp", classpath, "tn.unishop.soa.Main"],
                                     env=env, stdout=log, stderr=subprocess.STDOUT)
        try:
            for _ in range(120):
                if processus.poll() is not None:
                    break
                try:
                    if appel(base + "/health")[0] == 200:
                        break
                except (URLError, TimeoutError):
                    time.sleep(0.5)
            else:
                raise RuntimeError("Délai de démarrage dépassé")
            if processus.poll() is not None:
                raise RuntimeError("Le moteur s'est arrêté au démarrage")
            demande = {"nom": "Test", "email": "test@example.org", "produitId": 1, "quantite": 2}
            code, resultat = appel(base + "/processus/commandes", demande)
            assert code == 201 and resultat["statut"] == "COMMANDEE" and resultat["commandeId"] == 1, (code, resultat)
            assert stock == 3 and len(commandes) == 1
            code, resultat = appel(base + "/processus/commandes", dict(demande, quantite=4))
            assert code == 409 and resultat["statut"] == "STOCK_INSUFFISANT", (code, resultat)
            code, resultat = appel(base + "/processus/commandes", dict(demande, produitId=99))
            assert code == 404 and resultat["statut"] == "PRODUIT_INTROUVABLE", (code, resultat)
            code, resultat = appel(base + "/processus/commandes", dict(demande, quantite=0))
            assert code == 400 and resultat["statut"] == "DEMANDE_INVALIDE", (code, resultat)
            refus_simule = True
            code, resultat = appel(base + "/processus/commandes", demande)
            assert code == 409 and resultat["statut"] == "COMMANDE_REFUSEE", (code, resultat)
            code, resultat = appel(base + "/processus/commandes", dict(demande, produitId=2))
            assert code == 502 and resultat["statut"] == "SERVICE_INDISPONIBLE", (code, resultat)
            assert stock == 3 and len(commandes) == 1
            print("OK : commande 201, stock 409, produit 404, demande 400, refus 409, service 502.")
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
            api.shutdown()
            api.server_close()


if __name__ == "__main__":
    main()
